package com.northfield.vibrorpm.domain

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin DSP engine providing Hann-windowed Welch-averaged FFTs, frequency-domain
 * integration from acceleration (g) to RMS velocity (mm/s), acoustic dBFS spectra,
 * high-frequency envelope demodulation, and real-cepstrum shaft RPM estimation.
 */
object FftEngine {

    private const val GRAVITY_MM_S2 = 9806.65
    private const val HANN_COHERENT_GAIN = 0.5
    private const val MIN_LOG_MAG = 1e-9

    fun hannWindow(size: Int): FloatArray {
        if (size <= 1) return FloatArray(size) { 1f }
        return FloatArray(size) { i ->
            (0.5 * (1.0 - cos(2.0 * PI * i / (size - 1)))).toFloat()
        }
    }

    /**
     * Computes single-sided magnitude spectrum (0..N/2) for a real input buffer of power-of-2 length.
     */
    fun fftMagnitude(input: FloatArray): FloatArray {
        val n = input.size
        require(n >= 2 && (n and (n - 1)) == 0) { "FFT size must be a power of 2, got $n" }

        val real = DoubleArray(n) { input[it].toDouble() }
        val imag = DoubleArray(n)

        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = real[i]
                real[i] = real[j]
                real[j] = tr
                val ti = imag[i]
                imag[i] = imag[j]
                imag[j] = ti
            }
        }

        var len = 2
        while (len <= n) {
            val angle = -2.0 * PI / len
            val wLenReal = cos(angle)
            val wLenImag = sin(angle)
            val halfLen = len shr 1
            var i = 0
            while (i < n) {
                var wReal = 1.0
                var wImag = 0.0
                for (k in 0 until halfLen) {
                    val evenIdx = i + k
                    val oddIdx = evenIdx + halfLen
                    val uReal = real[evenIdx]
                    val uImag = imag[evenIdx]
                    val vReal = real[oddIdx] * wReal - imag[oddIdx] * wImag
                    val vImag = real[oddIdx] * wImag + imag[oddIdx] * wReal
                    real[evenIdx] = uReal + vReal
                    imag[evenIdx] = uImag + vImag
                    real[oddIdx] = uReal - vReal
                    imag[oddIdx] = uImag - vImag
                    val nextWReal = wReal * wLenReal - wImag * wLenImag
                    wImag = wReal * wLenImag + wImag * wLenReal
                    wReal = nextWReal
                }
                i += len
            }
            len = len shl 1
        }

        val bins = (n / 2) + 1
        return FloatArray(bins) { k ->
            val mag = sqrt(real[k] * real[k] + imag[k] * imag[k])
            val scale = if (k == 0 || k == n / 2) 1.0 / n else 2.0 / n
            (mag * scale).toFloat()
        }
    }

    /**
     * Welch-averaged 50%-overlap Hann FFT integrating acceleration (g) into velocity (mm/s RMS).
     */
    fun welchVelocitySpectrum(
        samplesG: FloatArray,
        sampleRateHz: Double,
        fftSize: Int = 256,
        highPassHz: Double = 10.0,
    ): Pair<FloatArray, Double> {
        if (samplesG.isEmpty() || sampleRateHz <= 0.0) {
            return FloatArray((fftSize / 2) + 1) to 1.0
        }
        val window = hannWindow(fftSize)
        val hop = max(1, fftSize / 2)
        val binsCount = (fftSize / 2) + 1
        val accumPower = DoubleArray(binsCount)
        var segments = 0

        val padded = if (samplesG.size < fftSize) {
            FloatArray(fftSize).also { samplesG.copyInto(it) }
        } else {
            samplesG
        }

        var start = 0
        while (start + fftSize <= padded.size) {
            var mean = 0.0
            for (i in 0 until fftSize) {
                mean += padded[start + i]
            }
            mean /= fftSize

            val windowed = FloatArray(fftSize) { i ->
                ((padded[start + i] - mean) * window[i]).toFloat()
            }
            val magG = fftMagnitude(windowed)
            for (k in 0 until binsCount) {
                val correctedPeakG = magG[k] / HANN_COHERENT_GAIN
                accumPower[k] += correctedPeakG * correctedPeakG
            }
            segments++
            start += hop
        }

        val dfHz = sampleRateHz / fftSize
        val velocityRms = FloatArray(binsCount)
        val invSegments = if (segments > 0) 1.0 / segments else 1.0
        for (k in 1 until binsCount) {
            val freqHz = k * dfHz
            if (freqHz < highPassHz) {
                velocityRms[k] = 0f
                continue
            }
            val peakG = sqrt(accumPower[k] * invSegments)
            val accelMmS2Peak = peakG * GRAVITY_MM_S2
            val velocityPeakMmS = accelMmS2Peak / (2.0 * PI * freqHz)
            velocityRms[k] = (velocityPeakMmS / sqrt(2.0)).toFloat()
        }
        return velocityRms to dfHz
    }

    /**
     * Welch-averaged 50%-overlap acoustic dBFS spectrum normalized to [-96, 0] dBFS.
     */
    fun welchAcousticDbSpectrum(
        samplesNormalized: FloatArray,
        sampleRateHz: Double,
        fftSize: Int = 512,
    ): Pair<FloatArray, Double> {
        if (samplesNormalized.isEmpty() || sampleRateHz <= 0.0) {
            return FloatArray((fftSize / 2) + 1) { -96f } to 1.0
        }
        val window = hannWindow(fftSize)
        val hop = max(1, fftSize / 2)
        val binsCount = (fftSize / 2) + 1
        val accumPower = DoubleArray(binsCount)
        var segments = 0

        val padded = if (samplesNormalized.size < fftSize) {
            FloatArray(fftSize).also { samplesNormalized.copyInto(it) }
        } else {
            samplesNormalized
        }

        var start = 0
        while (start + fftSize <= padded.size) {
            var mean = 0.0
            for (i in 0 until fftSize) {
                mean += padded[start + i]
            }
            mean /= fftSize

            val windowed = FloatArray(fftSize) { i ->
                ((padded[start + i] - mean) * window[i]).toFloat()
            }
            val mag = fftMagnitude(windowed)
            for (k in 0 until binsCount) {
                val amp = mag[k] / HANN_COHERENT_GAIN
                accumPower[k] += amp * amp
            }
            segments++
            start += hop
        }

        val invSegments = if (segments > 0) 1.0 / segments else 1.0
        val dbBins = FloatArray(binsCount) { k ->
            val rms = sqrt(accumPower[k] * invSegments * 0.5)
            val db = 20.0 * kotlin.math.log10(max(rms, 1e-5))
            db.coerceIn(-96.0, 0.0).toFloat()
        }
        return dbBins to (sampleRateHz / fftSize)
    }

    /**
     * Real-cepstrum + harmonic-comb 1X shaft RPM estimator in the [minRpm, maxRpm] window.
     * Returns Pair(estimatedRpm, confidence in 0f..1f).
     */
    fun estimateCepstrumRpm(
        velocityBinsMmS: FloatArray,
        dfHz: Double,
        minRpm: Double = 600.0,
        maxRpm: Double = 4500.0,
    ): Pair<Double, Float> {
        if (velocityBinsMmS.size < 16 || dfHz <= 0.0) {
            return 1780.0 to 0f
        }

        val nLog = 256
        val logSpectrum = FloatArray(nLog)
        val limit = min(nLog, velocityBinsMmS.size)
        for (i in 1 until limit) {
            logSpectrum[i] = ln(max(velocityBinsMmS[i].toDouble(), MIN_LOG_MAG)).toFloat()
        }
        val cepstrum = fftMagnitude(logSpectrum)

        val minFreqHz = minRpm / 60.0
        val maxFreqHz = maxRpm / 60.0
        var bestFreqHz = 1780.0 / 60.0
        var bestScore = -1.0
        var totalEnergy = 0.0
        var candidateCount = 0

        val minBin = max(1, (minFreqHz / dfHz).toInt())
        val maxBin = min(velocityBinsMmS.size - 1, (maxFreqHz / dfHz).toInt())

        for (k in minBin..maxBin) {
            val f = k * dfHz
            val fundamental = velocityBinsMmS[k].toDouble()
            val h2Idx = min(velocityBinsMmS.size - 1, k * 2)
            val h3Idx = min(velocityBinsMmS.size - 1, k * 3)
            val combScore = fundamental + 0.55 * velocityBinsMmS[h2Idx] + 0.30 * velocityBinsMmS[h3Idx]

            val quefrencyIdx = ((1.0 / f) * (nLog * dfHz)).toInt().coerceIn(1, cepstrum.size - 1)
            val cepBoost = 1.0 + cepstrum[quefrencyIdx].toDouble() * 0.35
            val score = combScore * cepBoost
            totalEnergy += combScore
            candidateCount++

            if (score > bestScore) {
                bestScore = score
                bestFreqHz = f
            }
        }

        val meanScore = if (candidateCount > 0) totalEnergy / candidateCount else 0.0
        val confidence = if (meanScore > 1e-6) {
            ((bestScore / meanScore - 1.0) / 4.5).coerceIn(0.0, 1.0).toFloat()
        } else {
            0f
        }
        return (bestFreqHz * 60.0) to confidence
    }

    /**
     * Computes high-frequency impact envelope RMS (g) via rectified difference modulation proxy.
     */
    fun envelopeModulationEnergy(samplesG: FloatArray): Float {
        if (samplesG.size < 4) return 0f
        var sumSq = 0.0
        for (i in 2 until samplesG.size) {
            // Second-difference acts as high-pass impact accentuator prior to RMS envelope.
            val hp = samplesG[i] - 2f * samplesG[i - 1] + samplesG[i - 2]
            val rect = kotlin.math.abs(hp)
            sumSq += rect * rect
        }
        return sqrt(sumSq / (samplesG.size - 2)).toFloat()
    }
}
