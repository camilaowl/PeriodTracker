package com.ca.periodtracker.core.database

import androidx.room3.Database
import androidx.room3.RoomDatabase
import com.ca.periodtracker.core.data.dao.PeriodRecordDao
import com.ca.periodtracker.core.data.entity.PeriodRecordEntity
import com.ca.periodtracker.core.data.entity.UserSettingsEntity
import com.ca.periodtracker.core.data.dao.UserSettingsDao

@Database(
    entities = [PeriodRecordEntity::class, UserSettingsEntity::class],
    version = 2,
    exportSchema = true,
)
abstract class PeriodTrackerDatabase : RoomDatabase() {
    abstract fun periodRecordDao(): PeriodRecordDao
    abstract fun userSettingsDao(): UserSettingsDao
}
