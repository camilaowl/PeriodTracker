package com.ca.periodtracker.core.database

import androidx.room3.RoomDatabase
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import com.ca.domain.model.Period
import java.time.LocalDate

object DatabaseMigrations {
    private const val CreateSettings = "CREATE TABLE IF NOT EXISTS user_settings (id INTEGER NOT NULL, periodDurationDays INTEGER NOT NULL, cycleLengthDays INTEGER NOT NULL, lutealPhaseDurationDays INTEGER NOT NULL, PRIMARY KEY(id))"
    private const val DefaultSettings = "INSERT OR IGNORE INTO user_settings VALUES (1, 5, 28, 14)"

    val InitializeSettings = object : RoomDatabase.Callback() {
        override suspend fun onCreate(connection: SQLiteConnection) {
            val hasSettingsTable = connection.prepare(
                "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = 'user_settings'"
            ).use { it.step() }
            if (hasSettingsTable) connection.execute(DefaultSettings)
        }
    }

    val From1To2 = object : Migration(1, 2) {
        override suspend fun migrate(connection: SQLiteConnection) {
            val records = connection.prepare("SELECT id, start_epoch_day, end_epoch_day FROM period_records ORDER BY start_epoch_day").use { query ->
                buildList {
                    while (query.step()) add(Period(
                        id = query.getLong(0),
                        startDate = LocalDate.ofEpochDay(query.getLong(1)),
                        endDate = if (query.isNull(2)) null else LocalDate.ofEpochDay(query.getLong(2)),
                    ))
                }
            }
            check(records.all { it.endDate?.isBefore(it.startDate) != true }) { "Invalid saved period dates" }
            check(records.zipWithNext().all { (previous, next) ->
                previous.endDate?.isBefore(next.startDate) == true
            }) { "Conflicting saved period dates" }

            connection.execute("CREATE TABLE period_records_v2 (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, start_date TEXT NOT NULL, end_date TEXT)")
            connection.prepare("INSERT INTO period_records_v2 (id, start_date, end_date) VALUES (?, ?, ?)").use { insert ->
                records.forEach { record ->
                    insert.bindLong(1, record.id)
                    insert.bindText(2, record.startDate.toString())
                    record.endDate?.let { insert.bindText(3, it.toString()) } ?: insert.bindNull(3)
                    insert.step()
                    insert.reset()
                    insert.clearBindings()
                }
            }
            connection.execute("DROP TABLE period_records")
            connection.execute("ALTER TABLE period_records_v2 RENAME TO period_records")
            connection.execute("CREATE UNIQUE INDEX index_period_records_start_date ON period_records (start_date)")
            connection.execute(CreateSettings)
            connection.execute(DefaultSettings)
        }
    }

    val From2To3 = object : Migration(2, 3) {
        override suspend fun migrate(connection: SQLiteConnection) {
            // Both version 2 schemas have the same period_records table. Room validates it and
            // updates the identity hash. Keep any legacy user_settings rows for data preservation.
        }
    }
}

private fun SQLiteConnection.execute(sql: String) = prepare(sql).use { it.step(); Unit }
