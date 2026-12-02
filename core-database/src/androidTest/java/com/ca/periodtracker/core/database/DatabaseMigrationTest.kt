package com.ca.periodtracker.core.database

import android.content.Context
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ca.periodtracker.core.database.entities.UserSettingsEntity
import com.ca.periodtracker.core.database.entities.toDomain
import com.ca.periodtracker.core.model.PeriodRecord
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseMigrationTest {
    @Test fun upgradePreservesDatesIdsAndMissingEndAcrossReopening() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "migration-${UUID.randomUUID()}.db"
        val records = listOf(
            PeriodRecord(7, LocalDate.parse("2024-02-28"), LocalDate.parse("2024-03-02")),
            PeriodRecord(19, LocalDate.parse("2025-12-30"), LocalDate.parse("2026-01-03")),
            PeriodRecord(42, LocalDate.parse("2026-11-01")),
        )
        try {
            context.getDatabasePath(name).parentFile!!.mkdirs()
            BundledSQLiteDriver().open(context.getDatabasePath(name).absolutePath).use { connection ->
                connection.prepare("CREATE TABLE period_records (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, start_epoch_day INTEGER NOT NULL, end_epoch_day INTEGER)").use { it.step() }
                records.forEach { r ->
                    connection.prepare("INSERT INTO period_records VALUES (?, ?, ?)").use {
                        it.bindLong(1, r.id); it.bindLong(2, r.startDate.toEpochDay())
                        r.endDate?.let { end -> it.bindLong(3, end.toEpochDay()) } ?: it.bindNull(3)
                        it.step()
                    }
                }
                connection.prepare("PRAGMA user_version = 1").use { it.step() }
            }
            repeat(2) {
                val database = DatabaseProvider.build(context, name)
                try {
                    assertEquals(records.reversed(), database.periodRecordDao().getAll().map { it.toDomain() })
                    assertEquals(UserSettingsEntity(), database.userSettingsDao().get())
                    val stored = database.periodRecordDao().getAll().last()
                    assertEquals("2024-02-28", stored.startDate)
                    assertEquals("2024-03-02", stored.endDate)
                } finally { database.close() }
            }
        } finally { context.deleteDatabase(name) }
    }

    @Test fun freshDatabaseHasOnlyActualRecordsAndOneDefaultSettingsRow() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "fresh-${UUID.randomUUID()}.db"
        try {
            val database = DatabaseProvider.build(context, name)
            try {
                assertTrue(database.periodRecordDao().getAll().isEmpty())
                assertEquals(UserSettingsEntity(), database.userSettingsDao().get())
            } finally { database.close() }
        } finally { context.deleteDatabase(name) }
    }
}
