package com.northfield.vibrorpm.data.sync

import android.app.Activity
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.northfield.vibrorpm.BuildConfig
import com.northfield.vibrorpm.data.local.BearingPresetEntity
import com.northfield.vibrorpm.data.local.FftInspectionEntity
import com.northfield.vibrorpm.data.local.MachineProfileEntity
import com.northfield.vibrorpm.data.local.UserPreferencesRepository
import com.northfield.vibrorpm.data.local.VibroDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class CloudSyncState(
    val isSignedIn: Boolean = false,
    val userEmail: String? = null,
    val userUid: String? = null,
    val isSyncing: Boolean = false,
    val lastSyncedAtMillis: Long = 0L,
    val statusMessage: String? = null,
    val isFirebaseConfigured: Boolean = false,
)

/**
 * Optional Google Credential Manager + Multi-Tenant Identity Platform Auth + Named Cloud Firestore
 * repository syncing owner-scoped machine profiles, FFT inspections, and bearing specs.
 */
class CloudSyncRepository(
    context: Context,
    private val vibroDao: VibroDao,
    private val preferencesRepository: UserPreferencesRepository,
) {
    private val appContext = context.applicationContext

    private val _state = MutableStateFlow(CloudSyncState())
    val state: StateFlow<CloudSyncState> = _state.asStateFlow()

    init {
        refreshAuthState()
    }

    private fun getTenantAuth(): FirebaseAuth? {
        if (FirebaseApp.getApps(appContext).isEmpty()) return null
        return runCatching {
            FirebaseAuth.getInstance().apply {
                setTenantId(BuildConfig.FIREBASE_TENANT_ID)
            }
        }.getOrNull()
    }

    private fun getNamedFirestore(): FirebaseFirestore? {
        if (FirebaseApp.getApps(appContext).isEmpty()) return null
        return runCatching {
            FirebaseFirestore.getInstance(
                FirebaseApp.getInstance(),
                BuildConfig.FIRESTORE_DATABASE_ID,
            )
        }.getOrNull()
    }

    fun refreshAuthState() {
        val configured = runCatching { FirebaseApp.getApps(appContext).isNotEmpty() }.getOrDefault(false)
        val auth = getTenantAuth()
        val user = auth?.currentUser
        _state.update {
            it.copy(
                isFirebaseConfigured = configured,
                isSignedIn = user != null,
                userEmail = user?.email,
                userUid = user?.uid,
            )
        }
    }

    suspend fun signInWithGoogle(activity: Activity): Result<String> = withContext(Dispatchers.Main) {
        val auth = getTenantAuth()
            ?: return@withContext Result.failure(IllegalStateException("Firebase not configured in offline build."))
        val webClientIdRes = appContext.resources.getIdentifier(
            "default_web_client_id",
            "string",
            appContext.packageName,
        )
        if (webClientIdRes == 0) {
            return@withContext Result.failure(
                IllegalStateException("Google OAuth web client ID not provisioned in google-services.json."),
            )
        }
        val webClientId = appContext.getString(webClientIdRes)
        return@withContext runCatching {
            val credentialManager = CredentialManager.create(activity)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(false)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val result = credentialManager.getCredential(activity, request)
            val cred = result.credential
            if (cred is CustomCredential &&
                cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                val authResult = auth.signInWithCredential(firebaseCred).await()
                val uid = authResult.user?.uid ?: error("Missing authenticated UID")
                refreshAuthState()
                uid
            } else {
                error("Unexpected credential type")
            }
        }.onFailure { err ->
            _state.update { it.copy(statusMessage = err.message ?: "Sign-in cancelled") }
        }
    }

    fun signOut() {
        getTenantAuth()?.signOut()
        refreshAuthState()
        _state.update { it.copy(statusMessage = "Signed out of cloud sync.") }
    }

    suspend fun syncNow(): Result<Int> = withContext(Dispatchers.IO) {
        val auth = getTenantAuth()
        val db = getNamedFirestore()
        val uid = auth?.currentUser?.uid
        if (auth == null || db == null || uid == null) {
            return@withContext Result.failure(IllegalStateException("Sign in with Pro Sync to push fleet data."))
        }

        _state.update { it.copy(isSyncing = true, statusMessage = null) }
        return@withContext runCatching {
            val machines = vibroDao.getAllMachines()
            val inspections = vibroDao.getRecentInspections()
            val bearings = vibroDao.getAllBearingPresets().filter { it.isCustom }

            val userRoot = db.collection("users").document(uid)
            val recordsRoot = userRoot.collection("records")

            var syncedCount = 0
            for (m in machines) {
                recordsRoot.document("machines").collection("items").document(m.id)
                    .set(m.toFirestoreMap(), SetOptions.merge()).await()
                syncedCount++
            }
            for (ins in inspections) {
                recordsRoot.document("fft_inspections").collection("items").document(ins.id)
                    .set(ins.toFirestoreMap(), SetOptions.merge()).await()
                syncedCount++
            }
            for (b in bearings) {
                recordsRoot.document("bearing_specs").collection("items").document(b.code)
                    .set(b.toFirestoreMap(), SetOptions.merge()).await()
                syncedCount++
            }

            val prefs = preferencesRepository.getSnapshot()
            userRoot.collection("preferences").document("workbench")
                .set(
                    mapOf(
                        "selectedMachineId" to prefs.selectedMachineId,
                        "dynamicColorEnabled" to prefs.dynamicColorEnabled,
                        "lockedRpm" to prefs.lockedRpm,
                        "updatedAtMillis" to System.currentTimeMillis(),
                    ),
                    SetOptions.merge(),
                ).await()

            val now = System.currentTimeMillis()
            preferencesRepository.setLastSyncedAt(now)
            _state.update {
                it.copy(
                    isSyncing = false,
                    lastSyncedAtMillis = now,
                    statusMessage = "Synced $syncedCount telemetry records to tenant DB.",
                )
            }
            syncedCount
        }.onFailure { err ->
            _state.update {
                it.copy(
                    isSyncing = false,
                    statusMessage = err.message ?: "Cloud sync failed.",
                )
            }
        }
    }

    private fun MachineProfileEntity.toFirestoreMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "name" to name,
        "assetTag" to assetTag,
        "isoClassCode" to isoClassCode,
        "nominalRpm" to nominalRpm,
        "bladeCount" to bladeCount,
        "bearingCode" to bearingCode,
        "notes" to notes,
        "updatedAtMillis" to updatedAtMillis,
    )

    private fun FftInspectionEntity.toFirestoreMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "machineId" to machineId,
        "machineName" to machineName,
        "rmsVelocityMmS" to rmsVelocityMmS,
        "peakAccelG" to peakAccelG,
        "envelopeRmsG" to envelopeRmsG,
        "shaftRpm" to shaftRpm,
        "isoZoneCode" to isoZoneCode,
        "dominantPeakHz" to dominantPeakHz,
        "dominantFaultLabel" to dominantFaultLabel,
        "waterfallSummaryCsv" to waterfallSummaryCsv,
        "aiTriageSummary" to aiTriageSummary,
        "capturedAtMillis" to capturedAtMillis,
    )

    private fun BearingPresetEntity.toFirestoreMap(): Map<String, Any?> = mapOf(
        "code" to code,
        "manufacturer" to manufacturer,
        "ballCount" to ballCount,
        "ballDiameterMm" to ballDiameterMm,
        "pitchDiameterMm" to pitchDiameterMm,
        "contactAngleDeg" to contactAngleDeg,
        "isCustom" to isCustom,
        "updatedAtMillis" to updatedAtMillis,
    )
}
