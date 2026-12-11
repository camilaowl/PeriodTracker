package com.ca.periodtracker.core.datastore.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.ca.periodtracker.core.datastore.Preferencies
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

val dataStoreModule = module {
    single<DataStore<Preferences>> { androidContext().settingsDataStore }
    singleOf(::Preferencies)
}
