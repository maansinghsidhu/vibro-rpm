package com.northfield.vibrorpm.domain

import kotlinx.serialization.Serializable

enum class AxisMode(val labelKey: String) {
    VECTOR_SUM("XYZ"),
    X_AXIS("X"),
    Y_AXIS("Y"),
    Z_AXIS("Z"),
}

enum class SignalSource {
    BENCH_SIMULATOR,
    LIVE_DUAL_FUSION,
}

enum class BenchFaultScenario(val defaultRpm: Double, val peakAccelG: Float) {
    HEALTHY_BALANCED(1780.0, 0.08f),
    ROTOR_IMBALANCE_1X(1780.0, 0.42f),
    SHAFT_MISALIGNMENT_2X(1480.0, 0.36f),
    OUTER_RACE_BPFO(1780.0, 0.54f),
    INNER_RACE_BPFI(1780.0, 0.62f),
    HVAC_FAN_BLADE_PASS(1180.0, 0.31f),
}

enum class IsoMachineClass(
    val code: String,
    val abThresholdMmS: Double,
    val bcThresholdMmS: Double,
    val cdThresholdMmS: Double,
) {
    CLASS_I_SMALL("I", 0.71, 1.80, 4.50),
    CLASS_II_MEDIUM("II", 1.12, 2.80, 7.10),
    CLASS_III_LARGE_RIGID("III", 1.80, 4.50, 11.20),
    CLASS_IV_LARGE_SOFT("IV", 2.80, 7.10, 18.00),
}

enum class IsoSeverityZone(val code: String) {
    ZONE_A_GOOD("A"),
    ZONE_B_SATISFACTORY("B"),
    ZONE_C_UNSATISFACTORY("C"),
    ZONE_D_UNACCEPTABLE("D"),
}

@Serializable
data class BearingGeometry(
    val code: String,
    val manufacturer: String,
    val ballCount: Int,
    val ballDiameterMm: Double,
    val pitchDiameterMm: Double,
    val contactAngleDeg: Double = 0.0,
    val isCustom: Boolean = false,
)

data class FaultCursorFrequencies(
    val shaftHz: Double,
    val rpm: Double,
    val bpfoHz: Double,
    val bpfiHz: Double,
    val bsfHz: Double,
    val ftfHz: Double,
    val bpfHz: Double,
    val harmonicsHz: List<Double>,
)

data class SpectrumPeak(
    val frequencyHz: Double,
    val velocityMmS: Double,
    val acousticDb: Float,
    val matchedLabel: String? = null,
)

data class DualSpectrumSnapshot(
    val accelBinsMmS: FloatArray,
    val accelFreqResolutionHz: Double,
    val acousticBinsDb: FloatArray,
    val acousticFreqResolutionHz: Double,
    val rmsVelocityMmS: Double,
    val peakAccelG: Float,
    val envelopeRmsG: Float,
    val detectedRpm: Double,
    val cepstrumConfidence: Float,
    val isoZone: IsoSeverityZone,
    val topPeaks: List<SpectrumPeak>,
    val waterfallRowMmS: FloatArray,
    val timestampMillis: Long,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DualSpectrumSnapshot) return false
        return timestampMillis == other.timestampMillis &&
            rmsVelocityMmS == other.rmsVelocityMmS &&
            detectedRpm == other.detectedRpm
    }

    override fun hashCode(): Int {
        var result = timestampMillis.hashCode()
        result = 31 * result + rmsVelocityMmS.hashCode()
        result = 31 * result + detectedRpm.hashCode()
        return result
    }
}

@Serializable
data class NameplateAiResult(
    val motorModel: String,
    val poles: Int,
    val ratedRpm: Double,
    val lineFrequencyHz: Double,
    val powerKw: Double,
    val bearingCode: String,
    val bearingGeometry: BearingGeometry,
    val triageSummary: String,
    val priorityAction: String,
    val isPreviewFallback: Boolean = false,
)

@Serializable
data class MachineBackupBundle(
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long,
    val machines: List<MachineBackupItem>,
    val customBearings: List<BearingGeometry> = emptyList(),
)

data class FaultCursorVisibility(
    val showBpfo: Boolean = true,
    val showBpfi: Boolean = true,
    val showBsf: Boolean = false,
    val showFtf: Boolean = false,
    val showBpf: Boolean = true,
)

@Serializable
data class MachineBackupItem(
    val id: String,
    val name: String,
    val assetTag: String,
    val isoClassCode: String,
    val nominalRpm: Double,
    val bladeCount: Int,
    val bearingCode: String,
    val notes: String = "",
)
