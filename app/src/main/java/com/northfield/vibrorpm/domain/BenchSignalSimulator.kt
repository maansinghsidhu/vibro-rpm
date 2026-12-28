package com.northfield.vibrorpm.domain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Deterministic synthetic tri-axis MEMS + acoustic signal generator for instant offline
 * bench testing, zero-mic fallback, and deterministic UI/E2E verification.
 */
object BenchSignalSimulator {

    const val ACCEL_SAMPLE_RATE_HZ = 800.0
    const val ACCEL_WINDOW_SIZE = 512
    const val ACOUSTIC_SAMPLE_RATE_HZ = 4000.0
    const val ACOUSTIC_WINDOW_SIZE = 1024

    fun generateSnapshot(
        scenario: BenchFaultScenario,
        rpm: Double,
        bearing: BearingGeometry,
        bladeCount: Int,
        machineClass: IsoMachineClass,
        axisMode: AxisMode,
        phaseOffsetSec: Double = 0.0,
        timestampMillis: Long = System.currentTimeMillis(),
    ): DualSpectrumSnapshot {
        val cursors = BearingKinematics.calculateFaultFrequencies(rpm, bearing, bladeCount)
        val f1x = cursors.shaftHz
        val f2x = f1x * 2.0
        val f3x = f1x * 3.0

        val axisGain = when (axisMode) {
            AxisMode.VECTOR_SUM -> 1.0
            AxisMode.X_AXIS -> 0.92
            AxisMode.Y_AXIS -> 0.78
            AxisMode.Z_AXIS -> 0.65
        }

        val amp1x = when (scenario) {
            BenchFaultScenario.HEALTHY_BALANCED -> 0.030
            BenchFaultScenario.ROTOR_IMBALANCE_1X -> 0.190
            BenchFaultScenario.SHAFT_MISALIGNMENT_2X -> 0.075
            BenchFaultScenario.OUTER_RACE_BPFO -> 0.055
            BenchFaultScenario.INNER_RACE_BPFI -> 0.060
            BenchFaultScenario.HVAC_FAN_BLADE_PASS -> 0.055
        } * axisGain

        val amp2x = when (scenario) {
            BenchFaultScenario.SHAFT_MISALIGNMENT_2X -> 0.240
            BenchFaultScenario.HEALTHY_BALANCED -> 0.015
            else -> 0.045
        } * axisGain

        val amp3x = when (scenario) {
            BenchFaultScenario.SHAFT_MISALIGNMENT_2X -> 0.110
            else -> 0.020
        } * axisGain

        val ampBpfo = if (scenario == BenchFaultScenario.OUTER_RACE_BPFO) 0.48 * axisGain else 0.012
        val ampBpfi = if (scenario == BenchFaultScenario.INNER_RACE_BPFI) 0.58 * axisGain else 0.010
        val ampBpf = if (scenario == BenchFaultScenario.HVAC_FAN_BLADE_PASS) 0.26 * axisGain else 0.015

        val accelSamples = FloatArray(ACCEL_WINDOW_SIZE) { i ->
            val t = (i / ACCEL_SAMPLE_RATE_HZ) + phaseOffsetSec
            val base = amp1x * sin(2.0 * PI * f1x * t) +
                amp2x * sin(2.0 * PI * f2x * t + 0.4) +
                amp3x * sin(2.0 * PI * f3x * t + 0.9) +
                ampBpfo * sin(2.0 * PI * cursors.bpfoHz * t) +
                ampBpfi * sin(2.0 * PI * cursors.bpfiHz * t) +
                ampBpf * sin(2.0 * PI * cursors.bpfHz * t)
            // Deterministic subtle pseudo-noise floor
            val floor = 0.004 * sin(2.0 * PI * 317.0 * t + i * 0.13)
            (base + floor).toFloat()
        }

        val acousticSamples = FloatArray(ACOUSTIC_WINDOW_SIZE) { i ->
            val t = (i / ACOUSTIC_SAMPLE_RATE_HZ) + phaseOffsetSec
            val sig = (amp1x * 0.9) * sin(2.0 * PI * f1x * t) +
                (amp2x * 1.1) * sin(2.0 * PI * f2x * t) +
                (ampBpfo * 0.7) * sin(2.0 * PI * cursors.bpfoHz * t) +
                (ampBpfi * 0.75) * sin(2.0 * PI * cursors.bpfiHz * t) +
                (ampBpf * 1.45) * sin(2.0 * PI * cursors.bpfHz * t) +
                0.002 * sin(2.0 * PI * 1120.0 * t)
            sig.coerceIn(-0.99, 0.99).toFloat()
        }

        val (velBins, velDf) = FftEngine.welchVelocitySpectrum(
            samplesG = accelSamples,
            sampleRateHz = ACCEL_SAMPLE_RATE_HZ,
            fftSize = 256,
        )
        val (acBins, acDf) = FftEngine.welchAcousticDbSpectrum(
            samplesNormalized = acousticSamples,
            sampleRateHz = ACOUSTIC_SAMPLE_RATE_HZ,
            fftSize = 512,
        )
        val (estRpm, confidence) = FftEngine.estimateCepstrumRpm(velBins, velDf)
        val rmsMmS = Iso10816Evaluator.computeBroadbandVelocityRms(velBins, velDf)
        val zone = Iso10816Evaluator.evaluateZone(rmsMmS, machineClass)
        val peaks = Iso10816Evaluator.extractTopPeaks(velBins, velDf, acBins, acDf, cursors)

        var peakG = 0f
        for (s in accelSamples) {
            peakG = maxOf(peakG, abs(s))
        }
        val envG = FftEngine.envelopeModulationEnergy(accelSamples)
        val waterfall = downsampleSpectrum(velBins, 64)

        return DualSpectrumSnapshot(
            accelBinsMmS = velBins,
            accelFreqResolutionHz = velDf,
            acousticBinsDb = acBins,
            acousticFreqResolutionHz = acDf,
            rmsVelocityMmS = rmsMmS,
            peakAccelG = peakG,
            envelopeRmsG = envG,
            detectedRpm = estRpm,
            cepstrumConfidence = confidence,
            isoZone = zone,
            topPeaks = peaks,
            waterfallRowMmS = waterfall,
            timestampMillis = timestampMillis,
        )
    }

    fun analyzeRawBuffers(
        accelSamplesG: FloatArray,
        accelSampleRateHz: Double,
        acousticSamples: FloatArray,
        acousticSampleRateHz: Double,
        rpmForCursors: Double?,
        bearing: BearingGeometry,
        bladeCount: Int,
        machineClass: IsoMachineClass,
        timestampMillis: Long = System.currentTimeMillis(),
    ): DualSpectrumSnapshot {
        val (velBins, velDf) = FftEngine.welchVelocitySpectrum(
            samplesG = accelSamplesG,
            sampleRateHz = accelSampleRateHz,
            fftSize = 256,
        )
        val (acBins, acDf) = FftEngine.welchAcousticDbSpectrum(
            samplesNormalized = acousticSamples,
            sampleRateHz = acousticSampleRateHz,
            fftSize = 512,
        )
        val (estRpm, confidence) = FftEngine.estimateCepstrumRpm(velBins, velDf)
        val effectiveRpm = rpmForCursors ?: estRpm
        val cursors = BearingKinematics.calculateFaultFrequencies(effectiveRpm, bearing, bladeCount)
        val rmsMmS = Iso10816Evaluator.computeBroadbandVelocityRms(velBins, velDf)
        val zone = Iso10816Evaluator.evaluateZone(rmsMmS, machineClass)
        val peaks = Iso10816Evaluator.extractTopPeaks(velBins, velDf, acBins, acDf, cursors)

        var sumSq = 0.0
        var peakG = 0f
        for (s in accelSamplesG) {
            sumSq += s * s
            peakG = maxOf(peakG, abs(s))
        }
        val _rmsG = if (accelSamplesG.isNotEmpty()) sqrt(sumSq / accelSamplesG.size) else 0.0
        val envG = FftEngine.envelopeModulationEnergy(accelSamplesG)
        val waterfall = downsampleSpectrum(velBins, 64)

        return DualSpectrumSnapshot(
            accelBinsMmS = velBins,
            accelFreqResolutionHz = velDf,
            acousticBinsDb = acBins,
            acousticFreqResolutionHz = acDf,
            rmsVelocityMmS = rmsMmS,
            peakAccelG = maxOf(peakG, _rmsG.toFloat()),
            envelopeRmsG = envG,
            detectedRpm = estRpm,
            cepstrumConfidence = confidence,
            isoZone = zone,
            topPeaks = peaks,
            waterfallRowMmS = waterfall,
            timestampMillis = timestampMillis,
        )
    }

    private fun downsampleSpectrum(bins: FloatArray, targetCount: Int): FloatArray {
        if (bins.isEmpty()) return FloatArray(targetCount)
        return FloatArray(targetCount) { outIdx ->
            val start = (outIdx * bins.size) / targetCount
            val end = (((outIdx + 1) * bins.size) / targetCount).coerceAtLeast(start + 1).coerceAtMost(bins.size)
            var maxVal = 0f
            for (k in start until end) {
                maxVal = maxOf(maxVal, bins[k])
            }
            maxVal
        }
    }
}
