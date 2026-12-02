package com.ca.periodtracker.app

import com.ca.periodtracker.core.domain.CurrentDateSource
import com.ca.periodtracker.feature.calendar.domain.CalendarRepository
import com.ca.periodtracker.feature.settings.domain.SettingsRepository
import org.koin.core.Koin

class AppContainer(private val koin: Koin) {
    val dateSource: CurrentDateSource get() = koin.get()
    val calendarRepository: CalendarRepository get() = koin.get()
    val settingsRepository: SettingsRepository get() = koin.get()
}
