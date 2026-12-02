package com.ca.periodtracker.core.database.di

import com.ca.periodtracker.core.database.DatabaseProvider
import com.ca.periodtracker.core.database.PeriodTrackerDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val databaseModule = module {
    single { DatabaseProvider.build(androidContext()) }
    single { get<PeriodTrackerDatabase>().periodRecordDao() }
    single { get<PeriodTrackerDatabase>().userSettingsDao() }
}
