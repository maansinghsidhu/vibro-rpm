package com.northfield.vibrorpm

import com.northfield.vibrorpm.domain.AxisMode
import com.northfield.vibrorpm.domain.BearingKinematics
import com.northfield.vibrorpm.domain.BenchFaultScenario
import com.northfield.vibrorpm.domain.BenchSignalSimulator
import com.northfield.vibrorpm.domain.ExportFormatter
import com.northfield.vibrorpm.domain.FftEngine
import com.northfield.vibrorpm.domain.Iso10816Evaluator
import com.northfield.vibrorpm.domain.IsoMachineClass
import com.northfield.vibrorpm.domain.IsoSeverityZone
import com.northfield.vibrorpm.domain.MachineBackupBundle
import com.northfield.vibrorpm.domain.MachineBackupItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class VibroDomainTest {

    @Test
    fun `bearing kinematics computes SKF 6205-2RS fault frequencies accurately`() {
        val skf6205 = BearingKinematics.builtInPresets.first { it.code == "SKF 6205-2RS" }
        val cursors = BearingKinematics.calculateFaultFrequencies(
            rpm = 1800.0,
            bearing = skf6205,
            bladeCount = 5,
        )
        // Shaft = 30.0 Hz, d/D = 7.938/38.5 = 0.20618
        // BPFO = 4.5 * 30 * (1 - 0.20618) = 107.17 Hz
        // BPFI = 4.5 * 30 * (1 + 0.20618) = 162.83 Hz
        assertEquals(30.0, cursors.shaftHz, 0.01)
        assertEquals(107.17, cursors.bpfoHz, 0.2)
        assertEquals(162.83, cursors.bpfiHz, 0.2)
        assertEquals(150.0, cursors.bpfHz, 0.01)
        assertTrue(cursors.ftfHz in 11.5..12.2)
        assertTrue(cursors.bsfHz in 69.0..71.5)
    }

    @Test
    fun `welch velocity FFT isolates 1X frequency and cepstrum locks RPM`() {
        val sampleRate = 800.0
        val rpmTarget = 1800.0 // 30 Hz
        val f1 = rpmTarget / 60.0
        val samples = FloatArray(512) { i ->
            val t = i / sampleRate
            (0.22 * sin(2.0 * PI * f1 * t) + 0.08 * sin(2.0 * PI * (2.0 * f1) * t)).toFloat()
        }
        val (velBins, dfHz) = FftEngine.welchVelocitySpectrum(samples, sampleRate, fftSize = 256)
        val (estRpm, conf) = FftEngine.estimateCepstrumRpm(velBins, dfHz)
        assertTrue("Expected estimated RPM near 1800, got $estRpm", estRpm in 1650.0..1950.0)
        assertTrue("Expected positive cepstrum confidence, got $conf", conf > 0.1f)
    }

    @Test
    fun `iso 10816 evaluator classifies zones across machine classes`() {
        assertEquals(IsoSeverityZone.ZONE_A_GOOD, Iso10816Evaluator.evaluateZone(0.6, IsoMachineClass.CLASS_II_MEDIUM))
        assertEquals(IsoSeverityZone.ZONE_B_SATISFACTORY, Iso10816Evaluator.evaluateZone(1.9, IsoMachineClass.CLASS_II_MEDIUM))
        assertEquals(IsoSeverityZone.ZONE_C_UNSATISFACTORY, Iso10816Evaluator.evaluateZone(4.5, IsoMachineClass.CLASS_II_MEDIUM))
        assertEquals(IsoSeverityZone.ZONE_D_UNACCEPTABLE, Iso10816Evaluator.evaluateZone(8.2, IsoMachineClass.CLASS_II_MEDIUM))
    }

    @Test
    fun `bench simulator outer race scenario triggers BPFO peak match`() {
        val bearing = BearingKinematics.builtInPresets.first()
        val snap = BenchSignalSimulator.generateSnapshot(
            scenario = BenchFaultScenario.OUTER_RACE_BPFO,
            rpm = 1780.0,
            bearing = bearing,
            bladeCount = 5,
            machineClass = IsoMachineClass.CLASS_II_MEDIUM,
            axisMode = AxisMode.VECTOR_SUM,
        )
        assertTrue(snap.rmsVelocityMmS > 1.0)
        assertTrue(snap.topPeaks.any { it.matchedLabel == "BPFO" })
    }

    @Test
    fun `csv formula injection cells are escaped with leading single quote`() {
        assertEquals("\"'=CMD('calc')\"", ExportFormatter.sanitizeCsvCell("=CMD('calc')"))
        assertEquals("\"'+1+1\"", ExportFormatter.sanitizeCsvCell("+1+1"))
        assertEquals("\"'-2*3\"", ExportFormatter.sanitizeCsvCell("-2*3"))
        assertEquals("\"'@SUM(A1:A2)\"", ExportFormatter.sanitizeCsvCell("@SUM(A1:A2)"))
        assertEquals("\"AHU-01\"", ExportFormatter.sanitizeCsvCell("AHU-01"))
    }

    @Test
    fun `json backup round-trip and import size bounds work`() {
        val bundle = MachineBackupBundle(
            exportedAtMillis = 123456L,
            machines = listOf(
                MachineBackupItem(
                    id = "m1",
                    name = "Pump P-101",
                    assetTag = "P-101",
                    isoClassCode = "II",
                    nominalRpm = 1780.0,
                    bladeCount = 5,
                    bearingCode = "SKF 6205-2RS",
                ),
            ),
        )
        val json = ExportFormatter.encodeBackupBundle(bundle)
        val decoded = ExportFormatter.decodeBackupBundle(json.encodeToByteArray()).getOrThrow()
        assertEquals(1, decoded.machines.size)
        assertEquals("P-101", decoded.machines.first().assetTag)

        val oversized = ByteArray(ExportFormatter.MAX_IMPORT_BYTES + 16)
        assertTrue(ExportFormatter.decodeBackupBundle(oversized).isFailure)
    }
}
