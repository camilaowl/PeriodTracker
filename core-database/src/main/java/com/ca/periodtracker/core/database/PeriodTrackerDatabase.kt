package com.ca.periodtracker.core.database

import androidx.room3.Database
import androidx.room3.RoomDatabase
import com.ca.periodtracker.core.database.entities.PeriodRecordEntity
import com.ca.periodtracker.core.database.entities.UserSettingsEntity

@Database(
    entities = [PeriodRecordEntity::class, UserSettingsEntity::class],
    version = 2,
    exportSchema = true,
)
abstract class PeriodTrackerDatabase : RoomDatabase() {
    abstract fun periodRecordDao(): PeriodRecordDao
    abstract fun userSettingsDao(): UserSettingsDao
}
