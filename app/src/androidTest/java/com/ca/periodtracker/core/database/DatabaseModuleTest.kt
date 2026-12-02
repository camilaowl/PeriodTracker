package com.ca.periodtracker.core.database

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ca.periodtracker.app.PeriodTrackerApplication
import com.ca.periodtracker.feature.calendar.domain.CalendarRepository
import com.ca.periodtracker.feature.settings.domain.SettingsRepository
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

@RunWith(AndroidJUnit4::class)
class DatabaseModuleTest {
    @Test fun koinProvidesOneDatabaseAndItsDaosToTheApp() {
        val app = ApplicationProvider.getApplicationContext<PeriodTrackerApplication>()
        val koin = GlobalContext.get()

        assertSame(koin.get<PeriodTrackerDatabase>(), koin.get<PeriodTrackerDatabase>())
        assertSame(koin.get<PeriodRecordDao>(), koin.get<PeriodRecordDao>())
        assertSame(koin.get<UserSettingsDao>(), koin.get<UserSettingsDao>())
        assertSame(koin.get<CalendarRepository>(), app.container.calendarRepository)
        assertSame(koin.get<SettingsRepository>(), app.container.settingsRepository)
    }
}
