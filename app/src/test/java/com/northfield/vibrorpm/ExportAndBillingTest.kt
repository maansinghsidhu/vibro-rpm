package com.northfield.vibrorpm

import com.northfield.vibrorpm.data.billing.BillingState
import com.northfield.vibrorpm.data.billing.BillingTier
import com.northfield.vibrorpm.domain.BearingKinematics
import com.northfield.vibrorpm.domain.BenchFaultScenario
import com.northfield.vibrorpm.domain.BenchSignalSimulator
import com.northfield.vibrorpm.domain.ExportFormatter
import com.northfield.vibrorpm.domain.IsoMachineClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportAndBillingTest {

    @Test
    fun `billing state defaults to free tier with three canonical SKUs`() {
        val state = BillingState()
        assertEquals(BillingTier.FREE, state.tier)
        assertFalse(state.isPro)
        assertEquals(3, state.offers.size)
        assertEquals(BillingState.SKU_MONTHLY, state.offers[0].productId)
        assertEquals(BillingState.SKU_YEARLY, state.offers[1].productId)
        assertTrue(state.offers[1].isHighlightedBestValue)
        assertEquals(BillingState.SKU_LIFETIME, state.offers[2].productId)
    }

    @Test
    fun `csv and plain text exports sanitize machine names and include peak rows`() {
        val bearing = BearingKinematics.builtInPresets.first()
        val cursors = BearingKinematics.calculateFaultFrequencies(1780.0, bearing, 5)
        val snap = BenchSignalSimulator.generateSnapshot(
            scenario = BenchFaultScenario.ROTOR_IMBALANCE_1X,
            rpm = 1780.0,
            bearing = bearing,
            bladeCount = 5,
            machineClass = IsoMachineClass.CLASS_II_MEDIUM,
            axisMode = com.northfield.vibrorpm.domain.AxisMode.VECTOR_SUM,
        )
        val csv = ExportFormatter.buildSpectrumCsv("=MaliciousMotor", "TAG-1", IsoMachineClass.CLASS_II_MEDIUM, snap, cursors)
        assertTrue(csv.contains("\"'=MaliciousMotor\""))
        assertTrue(csv.contains("PeakRank,FrequencyHz,VelocityMmS,AcousticDb,MatchedFaultMarker"))

        val txt = ExportFormatter.buildPlainTextSummary("AHU-01", "AHU-01", bearing.code, IsoMachineClass.CLASS_II_MEDIUM, snap, cursors)
        assertTrue(txt.contains("VibroRpm Inspection Readout"))
        assertTrue(txt.contains("BPFO"))
    }
}
