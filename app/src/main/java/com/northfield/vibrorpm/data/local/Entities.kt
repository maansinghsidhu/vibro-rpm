package com.northfield.vibrorpm.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "machines")
data class MachineProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val assetTag: String,
    val isoClassCode: String,
    val nominalRpm: Double,
    val bladeCount: Int,
    val bearingCode: String,
    val notes: String,
    val updatedAtMillis: Long,
)

@Entity(
    tableName = "fft_inspections",
    foreignKeys = [
        ForeignKey(
            entity = MachineProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["machineId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("machineId"), Index("capturedAtMillis")],
)
data class FftInspectionEntity(
    @PrimaryKey val id: String,
    val machineId: String,
    val machineName: String,
    val rmsVelocityMmS: Double,
    val peakAccelG: Float,
    val envelopeRmsG: Float,
    val shaftRpm: Double,
    val isoZoneCode: String,
    val dominantPeakHz: Double,
    val dominantFaultLabel: String,
    val waterfallSummaryCsv: String,
    val aiTriageSummary: String?,
    val capturedAtMillis: Long,
)

@Entity(tableName = "bearing_presets")
data class BearingPresetEntity(
    @PrimaryKey val code: String,
    val manufacturer: String,
    val ballCount: Int,
    val ballDiameterMm: Double,
    val pitchDiameterMm: Double,
    val contactAngleDeg: Double,
    val isCustom: Boolean,
    val updatedAtMillis: Long,
)
