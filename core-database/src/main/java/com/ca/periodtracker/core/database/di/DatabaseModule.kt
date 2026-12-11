package com.ca.periodtracker.core.database.di

import com.ca.periodtracker.core.database.DatabaseProvider
import com.ca.periodtracker.core.database.PeriodTrackerDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val databaseModule = module {
    single { DatabaseProvider.build(androidContext()) }
    singleOf(PeriodTrackerDatabase::periodRecordDao)
}
