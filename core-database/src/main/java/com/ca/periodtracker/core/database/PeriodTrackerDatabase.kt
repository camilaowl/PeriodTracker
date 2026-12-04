package com.ca.periodtracker.core.database

import androidx.room3.Database
import androidx.room3.RoomDatabase
import com.ca.periodtracker.core.database.entities.PeriodEntity

@Database(
    entities = [PeriodEntity::class],
    version = 2,
    exportSchema = true,
)
abstract class PeriodTrackerDatabase : RoomDatabase() {
    abstract fun periodRecordDao(): PeriodDao
}
