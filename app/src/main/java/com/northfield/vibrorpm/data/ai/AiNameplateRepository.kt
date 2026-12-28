package com.northfield.vibrorpm.data.ai

import android.content.Context
import android.graphics.Bitmap
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.northfield.vibrorpm.domain.BearingGeometry
import com.northfield.vibrorpm.domain.BearingKinematics
import com.northfield.vibrorpm.domain.DualSpectrumSnapshot
import com.northfield.vibrorpm.domain.FaultCursorFrequencies
import com.northfield.vibrorpm.domain.NameplateAiResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Locale

@Serializable
private data class RawNameplatePayload(
    val motorModel: String = "TEFC 15 kW 4-Pole",
    val poles: Int = 4,
    val ratedRpm: Double = 1780.0,
    val lineFrequencyHz: Double = 60.0,
    val powerKw: Double = 15.0,
    val bearingCode: String = "SKF 6308-2Z",
    val ballCount: Int = 8,
    val ballDiameterMm: Double = 15.081,
    val pitchDiameterMm: Double = 65.0,
    val contactAngleDeg: Double = 0.0,
    val triageSummary: String = "",
    val priorityAction: String = "",
)

/**
 * Firebase AI Logic (gemini-2.5-flash) multimodal motor nameplate OCR + FFT fault triage service.
 * Gracefully degrades to deterministic offline analysis when unprovisioned in CI or offline.
 */
class AiNameplateRepository(context: Context) {

    private val appContext = context.applicationContext
    private val jsonCodec = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun analyzeNameplateAndSpectrum(
        bitmap: Bitmap?,
        snapshot: DualSpectrumSnapshot,
        cursors: FaultCursorFrequencies,
        currentBearing: BearingGeometry,
    ): NameplateAiResult = withContext(Dispatchers.IO) {
        val firebaseReady = runCatching { FirebaseApp.getApps(appContext).isNotEmpty() }.getOrDefault(false)
        if (!firebaseReady || bitmap == null) {
            return@withContext buildDeterministicFallback(snapshot, cursors, currentBearing)
        }

        val promptText = buildString {
            appendLine("You are a senior ISO 18436 vibration analyst. Inspect this motor/pump nameplate photo and the live FFT telemetry.")
            appendLine(
                String.format(
                    Locale.US,
                    "Live Telemetry: RMS=%.2f mm/s, ISO Zone=%s, 1X=%.0f RPM, BPFO=%.1f Hz, BPFI=%.1f Hz, Top peaks=%s.",
                    snapshot.rmsVelocityMmS,
                    snapshot.isoZone.code,
                    cursors.rpm,
                    cursors.bpfoHz,
                    cursors.bpfiHz,
                    snapshot.topPeaks.take(3).joinToString {
                        String.format(Locale.US, "%.1fHz(%.2fmm/s,%s)", it.frequencyHz, it.velocityMmS, it.matchedLabel ?: "-")
                    },
                ),
            )
            appendLine(
                "Return ONLY valid JSON with keys: motorModel, poles, ratedRpm, lineFrequencyHz, powerKw, " +
                    "bearingCode, ballCount, ballDiameterMm, pitchDiameterMm, contactAngleDeg, triageSummary, priorityAction.",
            )
        }

        val aiResponse = runCatching {
            withTimeout(20_000L) {
                val model = Firebase.ai(backend = GenerativeBackend.googleAI())
                    .generativeModel("gemini-2.5-flash")
                val input = content {
                    image(bitmap)
                    text(promptText)
                }
                model.generateContent(input).text.orEmpty()
            }
        }.getOrNull()

        val parsed = aiResponse?.let(::extractJsonPayload)
        if (parsed != null) {
            val geom = BearingGeometry(
                code = parsed.bearingCode,
                manufacturer = parsed.bearingCode.substringBefore(" ").ifBlank { "SKF" },
                ballCount = parsed.ballCount.coerceIn(4, 32),
                ballDiameterMm = parsed.ballDiameterMm.coerceIn(2.0, 40.0),
                pitchDiameterMm = parsed.pitchDiameterMm.coerceIn(10.0, 300.0),
                contactAngleDeg = parsed.contactAngleDeg.coerceIn(0.0, 45.0),
                isCustom = true,
            )
            NameplateAiResult(
                motorModel = parsed.motorModel,
                poles = parsed.poles.coerceIn(2, 16),
                ratedRpm = parsed.ratedRpm.coerceIn(300.0, 12000.0),
                lineFrequencyHz = parsed.lineFrequencyHz,
                powerKw = parsed.powerKw,
                bearingCode = parsed.bearingCode,
                bearingGeometry = geom,
                triageSummary = parsed.triageSummary,
                priorityAction = parsed.priorityAction,
                isPreviewFallback = false,
            )
        } else {
            buildDeterministicFallback(snapshot, cursors, currentBearing)
        }
    }

    private fun extractJsonPayload(rawText: String): RawNameplatePayload? {
        val cleaned = rawText
            .substringAfter("```json", rawText)
            .substringAfter("```", rawText)
            .substringBeforeLast("```")
            .trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return runCatching {
            jsonCodec.decodeFromString(RawNameplatePayload.serializer(), cleaned.substring(start, end + 1))
        }.getOrNull()
    }

    fun buildDeterministicFallback(
        snapshot: DualSpectrumSnapshot,
        cursors: FaultCursorFrequencies,
        currentBearing: BearingGeometry,
    ): NameplateAiResult {
        val topMatch = snapshot.topPeaks.firstOrNull()?.matchedLabel ?: "1X"
        val suggestedBearing = BearingKinematics.builtInPresets.getOrElse(1) { currentBearing }
        val summary = when (topMatch) {
            "BPFO" -> "Elevated outer-race impact energy near ${cursors.bpfoHz.toInt()} Hz (${snapshot.rmsVelocityMmS.format2()} mm/s RMS)."
            "BPFI" -> "High inner-race modulation peak near ${cursors.bpfiHz.toInt()} Hz with sideband activity."
            "2X" -> "Strong 2X shaft harmonic (${(cursors.shaftHz * 2).toInt()} Hz) indicating parallel or angular coupling misalignment."
            "BPF" -> "Aerodynamic blade-pass peak at ${cursors.bpfHz.toInt()} Hz; inspect fan wheel buildup and damper clearance."
            else -> "Dominant 1X synchronous energy at ${cursors.rpm.toInt()} RPM (${snapshot.rmsVelocityMmS.format2()} mm/s RMS)."
        }
        val action = when (topMatch) {
            "BPFO", "BPFI" -> "Schedule ultrasonic lubrication check and bearing replacement inspection (${suggestedBearing.code})."
            "2X" -> "Verify laser shaft alignment and soft-foot bolt torque within 48 hours."
            "BPF" -> "Clean fan blades and check housing clearance tolerances."
            else -> "Verify rotor trim balance and re-baseline after run-in."
        }
        return NameplateAiResult(
            motorModel = "NEMA 254T / 15 kW 4-Pole",
            poles = 4,
            ratedRpm = cursors.rpm,
            lineFrequencyHz = 60.0,
            powerKw = 15.0,
            bearingCode = suggestedBearing.code,
            bearingGeometry = suggestedBearing,
            triageSummary = summary,
            priorityAction = action,
            isPreviewFallback = true,
        )
    }

    private fun Double.format2(): String = String.format(Locale.US, "%.2f", this)
}
