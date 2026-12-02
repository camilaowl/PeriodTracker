package com.ca.di

import com.ca.repository.CalendarRepositoryImpl
import com.ca.repository.SettingsRepositoryImpl
import com.ca.periodtracker.core.domain.CurrentDateSource
import com.ca.periodtracker.core.domain.PeriodRecordValidator
import com.ca.periodtracker.feature.calendar.domain.CalendarRepository
import com.ca.periodtracker.feature.settings.domain.SettingsRepository
import org.koin.dsl.module

val dataModule = module {
    single {
        val dateSource: CurrentDateSource = get()
        PeriodRecordValidator { dateSource.today.value }
    }
    single<CalendarRepository> { CalendarRepositoryImpl(get(), get(), get()) }
    single<SettingsRepository> { SettingsRepositoryImpl(get(), get()) }
}
