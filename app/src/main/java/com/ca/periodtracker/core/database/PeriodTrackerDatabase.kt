package com.ca.periodtracker.core.database

import androidx.room3.Database
import androidx.room3.RoomDatabase
import com.ca.periodtracker.core.data.dao.PeriodRecordDao
import com.ca.periodtracker.core.data.entity.PeriodRecordEntity

@Database(
    entities = [PeriodRecordEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class PeriodTrackerDatabase : RoomDatabase() {
    abstract fun periodRecordDao(): PeriodRecordDao
}
