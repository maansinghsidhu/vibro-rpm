package com.northfield.vibrorpm.domain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

/**
 * Bearing kinematic fault frequency calculator (BPFO, BPFI, BSF, FTF) and HVAC fan
 * blade-pass frequency (BPF) overlay matcher.
 */
object BearingKinematics {

    val builtInPresets: List<BearingGeometry> = listOf(
        BearingGeometry(
            code = "SKF 6205-2RS",
            manufacturer = "SKF",
            ballCount = 9,
            ballDiameterMm = 7.938,
            pitchDiameterMm = 38.5,
            contactAngleDeg = 0.0,
        ),
        BearingGeometry(
            code = "SKF 6308-2Z",
            manufacturer = "SKF",
            ballCount = 8,
            ballDiameterMm = 15.081,
            pitchDiameterMm = 65.0,
            contactAngleDeg = 0.0,
        ),
        BearingGeometry(
            code = "NSK 6204",
            manufacturer = "NSK",
            ballCount = 8,
            ballDiameterMm = 7.938,
            pitchDiameterMm = 33.5,
            contactAngleDeg = 0.0,
        ),
        BearingGeometry(
            code = "FAG 22210-E1",
            manufacturer = "FAG",
            ballCount = 16,
            ballDiameterMm = 11.0,
            pitchDiameterMm = 70.0,
            contactAngleDeg = 9.0,
        ),
        BearingGeometry(
            code = "TIMKEN 30206",
            manufacturer = "Timken",
            ballCount = 17,
            ballDiameterMm = 7.2,
            pitchDiameterMm = 46.5,
            contactAngleDeg = 13.5,
        ),
        BearingGeometry(
            code = "SKF 6006-2RS",
            manufacturer = "SKF",
            ballCount = 11,
            ballDiameterMm = 7.144,
            pitchDiameterMm = 42.5,
            contactAngleDeg = 0.0,
        ),
    )

    fun calculateFaultFrequencies(
        rpm: Double,
        bearing: BearingGeometry,
        bladeCount: Int = 5,
    ): FaultCursorFrequencies {
        val safeRpm = rpm.coerceAtLeast(1.0)
        val shaftHz = safeRpm / 60.0
        val safePitch = bearing.pitchDiameterMm.coerceAtLeast(1.0)
        val ratio = (bearing.ballDiameterMm / safePitch).coerceIn(0.01, 0.9)
        val cosAlpha = cos(bearing.contactAngleDeg * PI / 180.0)
        val dCos = ratio * cosAlpha
        val balls = bearing.ballCount.coerceAtLeast(3).toDouble()

        val ftfHz = 0.5 * shaftHz * (1.0 - dCos)
        val bsfHz = (safePitch / (2.0 * bearing.ballDiameterMm.coerceAtLeast(0.5))) *
            shaftHz * (1.0 - dCos * dCos)
        val bpfoHz = (balls / 2.0) * shaftHz * (1.0 - dCos)
        val bpfiHz = (balls / 2.0) * shaftHz * (1.0 + dCos)
        val bpfHz = bladeCount.coerceAtLeast(1) * shaftHz
        val harmonics = (1..5).map { it * shaftHz }

        return FaultCursorFrequencies(
            shaftHz = shaftHz,
            rpm = safeRpm,
            bpfoHz = bpfoHz,
            bpfiHz = bpfiHz,
            bsfHz = bsfHz,
            ftfHz = ftfHz,
            bpfHz = bpfHz,
            harmonicsHz = harmonics,
        )
    }

    fun matchFrequencyLabel(
        frequencyHz: Double,
        cursors: FaultCursorFrequencies,
    ): String? {
        if (frequencyHz <= 0.5) return null
        val candidates = listOf(
            "1X" to cursors.shaftHz,
            "2X" to cursors.harmonicsHz.getOrElse(1) { cursors.shaftHz * 2.0 },
            "3X" to cursors.harmonicsHz.getOrElse(2) { cursors.shaftHz * 3.0 },
            "BPFO" to cursors.bpfoHz,
            "BPFI" to cursors.bpfiHz,
            "BSF" to cursors.bsfHz,
            "FTF" to cursors.ftfHz,
            "BPF" to cursors.bpfHz,
        )
        var bestLabel: String? = null
        var bestError = Double.MAX_VALUE
        for ((label, target) in candidates) {
            if (target <= 0.0) continue
            val tolerance = maxOf(2.2, target * 0.04)
            val diff = abs(frequencyHz - target)
            if (diff <= tolerance && diff < bestError) {
                bestError = diff
                bestLabel = label
            }
        }
        return bestLabel
    }
}
