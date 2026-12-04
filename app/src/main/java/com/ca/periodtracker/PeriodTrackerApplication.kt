package com.ca.periodtracker

import android.app.Application
import com.ca.di.dataModule
import com.ca.periodtracker.app.appModule
import com.ca.periodtracker.core.database.di.databaseModule
import com.ca.periodtracker.core.datastore.di.dataStoreModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class PeriodTrackerApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@PeriodTrackerApplication)
            modules(databaseModule, dataStoreModule, dataModule, appModule)
        }
    }
}
