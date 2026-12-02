package com.ca.periodtracker.core.database

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver

object DatabaseProvider {
    private const val DatabaseName = "period-tracker.db"

    @Volatile
    private var instance: PeriodTrackerDatabase? = null

    fun get(context: Context): PeriodTrackerDatabase = instance ?: synchronized(this) {
        instance ?: build(context.applicationContext, DatabaseName).also { instance = it }
    }

    fun build(
        context: Context,
        name: String,
    ): PeriodTrackerDatabase = Room.databaseBuilder(
        context,
        PeriodTrackerDatabase::class.java,
        name,
    ).setDriver(BundledSQLiteDriver())
        .addMigrations(DatabaseMigrations.From1To2)
        .addCallback(DatabaseMigrations.InitializeSettings)
        .build()
}
