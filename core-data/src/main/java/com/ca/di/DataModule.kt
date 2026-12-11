package com.ca.di

import com.ca.domain.repository.CalendarRepository
import com.ca.domain.repository.SettingsRepository
import com.ca.periodtracker.core.datastore.Preferencies
import com.ca.periodtracker.core.domain.CurrentDateSource
import com.ca.periodtracker.core.domain.PeriodRecordValidator
import com.ca.repository.CalendarRepositoryImpl
import com.ca.repository.SettingsRepositoryImpl
import org.koin.core.module.dsl.new
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val dataModule = module {
    singleOf(constructor = { dateSource: CurrentDateSource ->
        PeriodRecordValidator { dateSource.today.value }
    })
    single<CalendarRepository> { new(::CalendarRepositoryImpl) }
    singleOf<SettingsRepository, Preferencies>(::SettingsRepositoryImpl)
}
