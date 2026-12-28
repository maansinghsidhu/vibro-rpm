package com.northfield.vibrorpm.domain

import kotlin.math.sqrt

/**
 * ISO 10816-3 / ISO 20816-1 broadband velocity-RMS (10–1000 Hz) severity evaluator.
 */
object Iso10816Evaluator {

    fun computeBroadbandVelocityRms(
        velocityBinsMmS: FloatArray,
        dfHz: Double,
        lowHz: Double = 10.0,
        highHz: Double = 1000.0,
    ): Double {
        if (velocityBinsMmS.isEmpty() || dfHz <= 0.0) return 0.0
        var sumSq = 0.0
        for (i in 1 until velocityBinsMmS.size) {
            val freq = i * dfHz
            if (freq in lowHz..highHz) {
                val v = velocityBinsMmS[i].toDouble()
                sumSq += v * v
            }
        }
        return sqrt(sumSq)
    }

    fun evaluateZone(
        velocityRmsMmS: Double,
        machineClass: IsoMachineClass,
    ): IsoSeverityZone {
        return when {
            velocityRmsMmS < machineClass.abThresholdMmS -> IsoSeverityZone.ZONE_A_GOOD
            velocityRmsMmS < machineClass.bcThresholdMmS -> IsoSeverityZone.ZONE_B_SATISFACTORY
            velocityRmsMmS < machineClass.cdThresholdMmS -> IsoSeverityZone.ZONE_C_UNSATISFACTORY
            else -> IsoSeverityZone.ZONE_D_UNACCEPTABLE
        }
    }

    fun extractTopPeaks(
        velocityBinsMmS: FloatArray,
        dfHz: Double,
        acousticBinsDb: FloatArray,
        acousticDfHz: Double,
        cursors: FaultCursorFrequencies,
        count: Int = 6,
    ): List<SpectrumPeak> {
        if (velocityBinsMmS.size < 3 || dfHz <= 0.0) return emptyList()
        val peaks = mutableListOf<SpectrumPeak>()
        for (k in 1 until velocityBinsMmS.size - 1) {
            val curr = velocityBinsMmS[k]
            if (curr > 0.05f && curr >= velocityBinsMmS[k - 1] && curr >= velocityBinsMmS[k + 1]) {
                val freq = k * dfHz
                val aIdx = if (acousticDfHz > 0.0) {
                    (freq / acousticDfHz).toInt().coerceIn(0, acousticBinsDb.lastIndex.coerceAtLeast(0))
                } else {
                    0
                }
                val acousticDb = acousticBinsDb.getOrElse(aIdx) { -90f }
                peaks += SpectrumPeak(
                    frequencyHz = freq,
                    velocityMmS = curr.toDouble(),
                    acousticDb = acousticDb,
                    matchedLabel = BearingKinematics.matchFrequencyLabel(freq, cursors),
                )
            }
        }
        return peaks.sortedByDescending { it.velocityMmS }.take(count)
    }
}
