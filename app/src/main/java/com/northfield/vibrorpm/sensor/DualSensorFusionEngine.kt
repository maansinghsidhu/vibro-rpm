package com.northfield.vibrorpm.sensor

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import com.northfield.vibrorpm.domain.AxisMode
import com.northfield.vibrorpm.domain.BearingGeometry
import com.northfield.vibrorpm.domain.BenchFaultScenario
import com.northfield.vibrorpm.domain.BenchSignalSimulator
import com.northfield.vibrorpm.domain.DualSpectrumSnapshot
import com.northfield.vibrorpm.domain.IsoMachineClass
import com.northfield.vibrorpm.domain.SignalSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sqrt

/**
 * Simultaneous SensorManager accelerometer + AudioRecord DSP fusion engine with
 * automatic deterministic Bench Simulator mode when live sensors are paused or unavailable.
 */
class DualSensorFusionEngine(
    private val context: Context,
) {
    fun hasMicrophonePermission(): Boolean = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO,
    ) == PackageManager.PERMISSION_GRANTED

    fun hasAccelerometer(): Boolean {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        return manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null
    }

    fun observeSpectrum(
        source: SignalSource,
        scenario: BenchFaultScenario,
        targetRpm: Double,
        lockedRpm: Double?,
        bearing: BearingGeometry,
        bladeCount: Int,
        isoClass: IsoMachineClass,
        axisMode: AxisMode,
    ): Flow<DualSpectrumSnapshot> {
        return when (source) {
            SignalSource.BENCH_SIMULATOR -> flow {
                var phase = 0.0
                while (currentCoroutineContext().isActive) {
                    emit(
                        BenchSignalSimulator.generateSnapshot(
                            scenario = scenario,
                            rpm = lockedRpm ?: targetRpm,
                            bearing = bearing,
                            bladeCount = bladeCount,
                            machineClass = isoClass,
                            axisMode = axisMode,
                            phaseOffsetSec = phase,
                        ),
                    )
                    phase += 0.14
                    delay(320L)
                }
            }.flowOn(Dispatchers.Default)

            SignalSource.LIVE_DUAL_FUSION -> observeLiveSensors(
                lockedRpm = lockedRpm,
                bearing = bearing,
                bladeCount = bladeCount,
                isoClass = isoClass,
                axisMode = axisMode,
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun observeLiveSensors(
        lockedRpm: Double?,
        bearing: BearingGeometry,
        bladeCount: Int,
        isoClass: IsoMachineClass,
        axisMode: AxisMode,
    ): Flow<DualSpectrumSnapshot> = callbackFlow {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        val accelRing = FloatArray(512)
        var accelWriteIdx = 0
        var lastTimestampNs = 0L
        var estimatedAccelRateHz = 200.0
        val accelLock = Any()

        val acousticRing = FloatArray(1024)
        val acousticLock = Any()

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
                val xG = event.values.getOrElse(0) { 0f } / 9.80665f
                val yG = event.values.getOrElse(1) { 0f } / 9.80665f
                val zG = event.values.getOrElse(2) { 0f } / 9.80665f
                val sampleG = when (axisMode) {
                    AxisMode.VECTOR_SUM -> sqrt(xG * xG + yG * yG + zG * zG)
                    AxisMode.X_AXIS -> xG
                    AxisMode.Y_AXIS -> yG
                    AxisMode.Z_AXIS -> zG
                }
                synchronized(accelLock) {
                    if (lastTimestampNs > 0L && event.timestamp > lastTimestampNs) {
                        val dtSec = (event.timestamp - lastTimestampNs) / 1_000_000_000.0
                        if (dtSec in 0.0005..0.05) {
                            estimatedAccelRateHz = estimatedAccelRateHz * 0.9 + (1.0 / dtSec) * 0.1
                        }
                    }
                    lastTimestampNs = event.timestamp
                    accelRing[accelWriteIdx % accelRing.size] = sampleG
                    accelWriteIdx++
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        if (sensorManager != null && accelSensor != null) {
            sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_FASTEST)
        }

        val audioJob = launch(Dispatchers.IO) {
            if (!hasMicrophonePermission()) return@launch
            val sampleRate = 16000
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(2048)
            var recorder: AudioRecord? = null
            try {
                recorder = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf,
                )
                if (recorder.state == AudioRecord.STATE_INITIALIZED) {
                    recorder.startRecording()
                    val pcm = ShortArray(1024)
                    while (isActive) {
                        val read = recorder.read(pcm, 0, pcm.size)
                        if (read > 0) {
                            synchronized(acousticLock) {
                                // 4:1 decimation to 4000 Hz effective bandwidth for 0..2000 Hz match
                                for (i in 0 until acousticRing.size) {
                                    val srcIdx = (i * 4).coerceAtMost(read - 1)
                                    acousticRing[i] = pcm[srcIdx] / 32768f
                                }
                            }
                        }
                    }
                }
            } catch (_: SecurityException) {
                // Permission revoked mid-stream; continue accelerometer-only
            } catch (_: IllegalStateException) {
                // Audio hardware busy
            } finally {
                runCatching {
                    if (recorder?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                        recorder.stop()
                    }
                    recorder?.release()
                }
            }
        }

        val emitterJob = launch(Dispatchers.Default) {
            while (isActive) {
                val accelSnapshot = FloatArray(accelRing.size)
                val rateHz: Double
                synchronized(accelLock) {
                    val start = accelWriteIdx % accelRing.size
                    for (i in accelRing.indices) {
                        accelSnapshot[i] = accelRing[(start + i) % accelRing.size]
                    }
                    rateHz = estimatedAccelRateHz.coerceIn(50.0, 1000.0)
                }
                val acousticSnapshot = FloatArray(acousticRing.size)
                synchronized(acousticLock) {
                    acousticRing.copyInto(acousticSnapshot)
                }

                val snapshot = BenchSignalSimulator.analyzeRawBuffers(
                    accelSamplesG = accelSnapshot,
                    accelSampleRateHz = rateHz,
                    acousticSamples = acousticSnapshot,
                    acousticSampleRateHz = 4000.0,
                    rpmForCursors = lockedRpm,
                    bearing = bearing,
                    bladeCount = bladeCount,
                    machineClass = isoClass,
                )
                trySend(snapshot)
                delay(280L)
            }
        }

        awaitClose {
            emitterJob.cancel()
            audioJob.cancel()
            sensorManager?.unregisterListener(listener)
        }
    }
}
