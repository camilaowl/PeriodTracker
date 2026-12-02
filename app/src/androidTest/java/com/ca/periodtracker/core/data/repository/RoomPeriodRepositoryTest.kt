package com.ca.periodtracker.core.data.repository

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.ca.periodtracker.core.database.DatabaseProvider
import com.ca.periodtracker.core.database.PeriodTrackerDatabase
import com.ca.periodtracker.core.model.PeriodRecord
import com.ca.periodtracker.core.domain.InvalidPeriodRecordException
import com.ca.periodtracker.core.domain.PeriodRecordValidator
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class RoomPeriodRepositoryTest {
    private lateinit var context: Context
    private lateinit var database: PeriodTrackerDatabase
    private lateinit var repository: RoomPeriodRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(
            context,
            PeriodTrackerDatabase::class.java,
        ).setDriver(BundledSQLiteDriver()).build()
        repository = RoomPeriodRepository(
            database = database,
            validator = PeriodRecordValidator { LocalDate.of(2026, 12, 1) },
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertAndObserve_returnsRecordsNewestFirst() = runTest {
        val older = repository.save(record(start = "2026-10-01", end = "2026-10-05"))
        val newer = repository.save(record(start = "2026-11-01", end = "2026-11-05"))

        val records = repository.observePeriods().first()

        assertEquals(listOf(newer, older), records)
        assertTrue(older.id > 0)
        assertTrue(newer.id > older.id)
    }

    @Test
    fun updateAndDelete_refreshPersistedHistory() = runTest {
        val saved = repository.save(record(start = "2026-11-01"))
        val completed = saved.copy(endDate = LocalDate.parse("2026-11-05"))

        assertEquals(completed, repository.save(completed))
        assertEquals(listOf(completed), repository.getPeriods())

        repository.delete(saved.id)
        assertTrue(repository.getPeriods().isEmpty())
    }

    @Test
    fun invalidMutation_isRejectedWithoutChangingHistory() = runTest {
        val saved = repository.save(record(start = "2026-11-01", end = "2026-11-05"))

        val failure = runCatching {
            repository.save(record(start = "2026-11-04", end = "2026-11-08"))
        }.exceptionOrNull()

        assertTrue(failure is InvalidPeriodRecordException)
        assertEquals(listOf(saved), repository.getPeriods())
    }

    @Test
    fun fileDatabase_reopensWithTheSameEpochDayMappedData() = runTest {
        val databaseName = "period-test-${UUID.randomUUID()}.db"
        context.deleteDatabase(databaseName)
        var fileDatabase = DatabaseProvider.build(context, databaseName)
        try {
            val saved = RoomPeriodRepository(
                database = fileDatabase,
                validator = PeriodRecordValidator { LocalDate.of(2026, 12, 1) },
            ).save(record(start = "2026-11-01", end = "2026-11-05"))
            fileDatabase.close()

            fileDatabase = DatabaseProvider.build(context, databaseName)
            assertEquals(
                listOf(saved),
                RoomPeriodRepository(fileDatabase).getPeriods(),
            )
        } finally {
            fileDatabase.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test fun concurrentDuplicateSavesCommitOnlyOneValidRecord() = runTest {
        val first = async { runCatching { repository.save(record(start = "2026-11-01")) } }
        val second = async { runCatching { repository.save(record(start = "2026-11-01")) } }
        val outcomes = listOf(first.await(), second.await())
        assertEquals(1, outcomes.count { it.isSuccess })
        assertEquals(1, repository.getPeriods().size)
        assertTrue(outcomes.first { it.isFailure }.exceptionOrNull() is InvalidPeriodRecordException)
    }

    private fun record(
        start: String,
        end: String? = null,
    ) = PeriodRecord(
        startDate = LocalDate.parse(start),
        endDate = end?.let(LocalDate::parse),
    )
}
