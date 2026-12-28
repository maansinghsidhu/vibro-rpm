package com.northfield.vibrorpm.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface VibroDao {

    @Query("SELECT * FROM machines ORDER BY updatedAtMillis DESC")
    fun observeMachines(): Flow<List<MachineProfileEntity>>

    @Query("SELECT * FROM machines ORDER BY updatedAtMillis DESC")
    suspend fun getAllMachines(): List<MachineProfileEntity>

    @Upsert
    suspend fun upsertMachine(machine: MachineProfileEntity)

    @Upsert
    suspend fun upsertMachines(machines: List<MachineProfileEntity>)

    @Query("DELETE FROM machines WHERE id = :id")
    suspend fun deleteMachineById(id: String)

    @Query("SELECT * FROM fft_inspections ORDER BY capturedAtMillis DESC LIMIT 100")
    fun observeInspections(): Flow<List<FftInspectionEntity>>

    @Query("SELECT * FROM fft_inspections WHERE machineId = :machineId ORDER BY capturedAtMillis DESC LIMIT 25")
    fun observeInspectionsForMachine(machineId: String): Flow<List<FftInspectionEntity>>

    @Query("SELECT * FROM fft_inspections ORDER BY capturedAtMillis DESC LIMIT 100")
    suspend fun getRecentInspections(): List<FftInspectionEntity>

    @Upsert
    suspend fun upsertInspection(inspection: FftInspectionEntity)

    @Query("DELETE FROM fft_inspections WHERE id = :id")
    suspend fun deleteInspectionById(id: String)

    @Query("SELECT * FROM bearing_presets ORDER BY isCustom ASC, code ASC")
    fun observeBearingPresets(): Flow<List<BearingPresetEntity>>

    @Query("SELECT * FROM bearing_presets ORDER BY isCustom ASC, code ASC")
    suspend fun getAllBearingPresets(): List<BearingPresetEntity>

    @Upsert
    suspend fun upsertBearingPreset(preset: BearingPresetEntity)

    @Upsert
    suspend fun upsertBearingPresets(presets: List<BearingPresetEntity>)
}
