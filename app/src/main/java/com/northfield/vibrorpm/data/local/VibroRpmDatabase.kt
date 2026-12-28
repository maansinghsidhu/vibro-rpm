package com.northfield.vibrorpm.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        MachineProfileEntity::class,
        FftInspectionEntity::class,
        BearingPresetEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class VibroRpmDatabase : RoomDatabase() {
    abstract fun vibroDao(): VibroDao

    companion object {
        @Volatile
        private var instance: VibroRpmDatabase? = null

        fun getInstance(context: Context): VibroRpmDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    VibroRpmDatabase::class.java,
                    "vibrorpm.db",
                ).build().also { instance = it }
            }
        }
    }
}
