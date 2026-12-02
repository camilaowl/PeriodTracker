package com.ca.periodtracker.app

import android.app.Application
import com.ca.di.dataModule
import com.ca.periodtracker.core.database.di.databaseModule
import com.ca.periodtracker.core.datastore.di.dataStoreModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.Koin
import org.koin.core.context.startKoin

/** One set of local repositories and the date source for every activity incarnation. */
class PeriodTrackerApplication : Application() {
    private lateinit var koin: Koin
    val container by lazy { AppContainer(koin) }

    override fun onCreate() {
        super.onCreate()
        koin = startKoin {
            androidContext(this@PeriodTrackerApplication)
            modules(databaseModule, dataStoreModule, dataModule, appModule)
        }.koin
    }
}
