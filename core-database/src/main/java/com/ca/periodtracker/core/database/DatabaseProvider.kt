package com.ca.periodtracker.core.database

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver

object DatabaseProvider {
    fun build(
        context: Context,
        name: String = "period-tracker.db",
    ): PeriodTrackerDatabase = Room.databaseBuilder(
        context,
        PeriodTrackerDatabase::class.java,
        name,
    ).setDriver(BundledSQLiteDriver())
        .addMigrations(DatabaseMigrations.From1To2, DatabaseMigrations.From2To3)
        .addCallback(DatabaseMigrations.InitializeSettings)
        .build()
}
