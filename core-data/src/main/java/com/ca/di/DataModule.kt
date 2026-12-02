package com.ca.di

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences
import com.ca.periodtracker.core.database.UserSettingsDao
import com.ca.periodtracker.core.database.entities.toDomain
import com.ca.periodtracker.core.datastore.SettingsMigration
import com.ca.periodtracker.core.domain.PeriodRecordValidator
import com.ca.periodtracker.feature.calendar.domain.CalendarRepository
import com.ca.domain.repository.SettingsRepository
import com.ca.repository.CalendarRepositoryImpl
import com.ca.repository.SettingsRepositoryImpl
import org.koin.dsl.module

val dataModule = module {
    single {
        val dateSource: CurrentDateSource = get()
        PeriodRecordValidator { dateSource.today.value }
    }
    single<CalendarRepository> { CalendarRepositoryImpl(get(), get(), get()) }
    single<SettingsRepository> { SettingsRepositoryImpl(get()) }
}
