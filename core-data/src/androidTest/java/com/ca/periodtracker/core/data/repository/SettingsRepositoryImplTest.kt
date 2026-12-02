package com.ca.periodtracker.core.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ca.periodtracker.core.database.DatabaseProvider
import com.ca.periodtracker.core.database.PeriodTrackerDatabase
import com.ca.periodtracker.core.domain.InvalidSettingsException
import com.ca.periodtracker.core.model.SettingParameter
import com.ca.periodtracker.core.model.UserSettings
import com.ca.repository.SettingsRepositoryImpl
import java.util.UUID
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsRepositoryImplTest {
    @Test fun defaultsUpdatesAndRejectedChangesPersistAcrossReopen() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "settings-${UUID.randomUUID()}.db"
        var database = DatabaseProvider.build(context, name)
        try {
            val repository = repositoryFor(database)
            assertEquals(UserSettings(), repository.observeSettings().first())
            repository.update(SettingParameter.CycleLength, 30)
            repository.update(SettingParameter.PeriodDuration, 6)
            val expected = UserSettings(6, 30, 14)
            assertEquals(expected, repository.observeSettings().first())
            for (invalid in listOf(0, -1, 14)) {
                assertTrue(runCatching { repository.update(SettingParameter.CycleLength, invalid) }.exceptionOrNull() is InvalidSettingsException)
                assertEquals(expected, repository.getSettings())
            }
            database.close()
            database = DatabaseProvider.build(context, name)
            assertEquals(expected, repositoryFor(database).getSettings())
        } finally { database.close(); context.deleteDatabase(name) }
    }

    @Test fun concurrentSettingEditsKeepBothAcceptedValues() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "settings-concurrent-${UUID.randomUUID()}.db"
        val database = DatabaseProvider.build(context, name)
        try {
            val repository = repositoryFor(database)
            val cycle = async { repository.update(SettingParameter.CycleLength, 30) }
            val duration = async { repository.update(SettingParameter.PeriodDuration, 6) }
            cycle.await(); duration.await()
            assertEquals(UserSettings(6, 30, 14), repository.getSettings())
        } finally { database.close(); context.deleteDatabase(name) }
    }

    private fun repositoryFor(database: PeriodTrackerDatabase) =
        SettingsRepositoryImpl(database, database.userSettingsDao())
}
