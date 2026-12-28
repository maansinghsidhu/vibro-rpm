package com.northfield.vibrorpm.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.vibroDataStore: DataStore<Preferences> by preferencesDataStore(name = "vibrorpm_prefs")

data class UserPrefsSnapshot(
    val selectedMachineId: String = "default-hvac-fan",
    val dynamicColorEnabled: Boolean = false,
    val debugProPreview: Boolean = false,
    val lockedRpm: Double = 1780.0,
    val isRpmLocked: Boolean = false,
    val showBpfo: Boolean = true,
    val showBpfi: Boolean = true,
    val showBsf: Boolean = false,
    val showFtf: Boolean = false,
    val showBpf: Boolean = true,
    val lastSyncedAtMillis: Long = 0L,
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val selectedMachineId = stringPreferencesKey("selected_machine_id")
        val dynamicColor = booleanPreferencesKey("dynamic_color_enabled")
        val debugProPreview = booleanPreferencesKey("debug_pro_preview")
        val lockedRpm = doublePreferencesKey("locked_rpm")
        val isRpmLocked = booleanPreferencesKey("is_rpm_locked")
        val showBpfo = booleanPreferencesKey("show_bpfo")
        val showBpfi = booleanPreferencesKey("show_bpfi")
        val showBsf = booleanPreferencesKey("show_bsf")
        val showFtf = booleanPreferencesKey("show_ftf")
        val showBpf = booleanPreferencesKey("show_bpf")
        val lastSyncedAt = longPreferencesKey("last_synced_at")
    }

    val preferencesFlow: Flow<UserPrefsSnapshot> = context.vibroDataStore.data
        .map { prefs ->
            UserPrefsSnapshot(
                selectedMachineId = prefs[Keys.selectedMachineId] ?: "default-hvac-fan",
                dynamicColorEnabled = prefs[Keys.dynamicColor] ?: false,
                debugProPreview = prefs[Keys.debugProPreview] ?: false,
                lockedRpm = prefs[Keys.lockedRpm] ?: 1780.0,
                isRpmLocked = prefs[Keys.isRpmLocked] ?: false,
                showBpfo = prefs[Keys.showBpfo] ?: true,
                showBpfi = prefs[Keys.showBpfi] ?: true,
                showBsf = prefs[Keys.showBsf] ?: false,
                showFtf = prefs[Keys.showFtf] ?: false,
                showBpf = prefs[Keys.showBpf] ?: true,
                lastSyncedAtMillis = prefs[Keys.lastSyncedAt] ?: 0L,
            )
        }
        .flowOn(Dispatchers.IO)

    suspend fun getSnapshot(): UserPrefsSnapshot = withContext(Dispatchers.IO) {
        preferencesFlow.first()
    }

    suspend fun setSelectedMachineId(id: String) = withContext(Dispatchers.IO) {
        context.vibroDataStore.edit { it[Keys.selectedMachineId] = id }
    }

    suspend fun setDynamicColor(enabled: Boolean) = withContext(Dispatchers.IO) {
        context.vibroDataStore.edit { it[Keys.dynamicColor] = enabled }
    }

    suspend fun setDebugProPreview(enabled: Boolean) = withContext(Dispatchers.IO) {
        context.vibroDataStore.edit { it[Keys.debugProPreview] = enabled }
    }

    suspend fun setRpmLock(locked: Boolean, rpm: Double) = withContext(Dispatchers.IO) {
        context.vibroDataStore.edit {
            it[Keys.isRpmLocked] = locked
            it[Keys.lockedRpm] = rpm
        }
    }

    suspend fun setCursorVisibility(
        showBpfo: Boolean,
        showBpfi: Boolean,
        showBsf: Boolean,
        showFtf: Boolean,
        showBpf: Boolean,
    ) = withContext(Dispatchers.IO) {
        context.vibroDataStore.edit {
            it[Keys.showBpfo] = showBpfo
            it[Keys.showBpfi] = showBpfi
            it[Keys.showBsf] = showBsf
            it[Keys.showFtf] = showFtf
            it[Keys.showBpf] = showBpf
        }
    }

    suspend fun setLastSyncedAt(timestampMillis: Long) = withContext(Dispatchers.IO) {
        context.vibroDataStore.edit { it[Keys.lastSyncedAt] = timestampMillis }
    }
}
