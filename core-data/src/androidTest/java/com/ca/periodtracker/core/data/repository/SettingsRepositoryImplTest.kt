package com.ca.periodtracker.core.data.repository

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ca.domain.model.UserPreferencies
import com.ca.periodtracker.core.datastore.Preferencies
import com.ca.repository.SettingsRepositoryImpl
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsRepositoryImplTest {
    @get:Rule val files = TemporaryFolder(ApplicationProvider.getApplicationContext<Context>().cacheDir)

    @Test fun durationUpdatesPersistAcrossReopen() = runTest {
        val file = File(files.root, "settings.preferences_pb")
        val expected = UserPreferencies(0, -1, 14)
        withRepository(file) { repository ->
            assertEquals(UserPreferencies(), repository.userPreferencies().first())
            repository.updateCycleDuration(-1)
            repository.updateMenstruationDuration(0)
            assertEquals(expected, repository.userPreferencies().first())
        }
        withRepository(file) { repository ->
            assertEquals(expected, repository.userPreferencies().first())
        }
    }

    @Test fun concurrentSettingEditsKeepBothValues() = runTest {
        val file = File(files.root, "settings.preferences_pb")
        withRepository(file) { repository ->
            val cycle = async { repository.updateCycleDuration(30) }
            val duration = async { repository.updateMenstruationDuration(6) }
            cycle.await()
            duration.await()
            assertEquals(UserPreferencies(6, 30, 14), repository.userPreferencies().first())
        }
    }

    private suspend fun withRepository(file: File, block: suspend (SettingsRepositoryImpl) -> Unit) {
        val job = Job()
        val store = PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + job)) { file }
        try {
            block(SettingsRepositoryImpl(Preferencies(store)))
        } finally {
            job.cancelAndJoin()
        }
    }
}
