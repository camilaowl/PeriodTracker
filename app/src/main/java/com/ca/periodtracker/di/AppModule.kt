package com.ca.periodtracker.app

import com.ca.periodtracker.core.domain.CurrentDateSource
import com.ca.periodtracker.ui.calendar.CalendarViewModel
import com.ca.periodtracker.ui.home.HomeViewModel
import com.ca.periodtracker.feature.settings.presentation.SettingsViewModel
import com.ca.periodtracker.feature.stats.presentation.StatsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single { CurrentDateSource() }
    viewModel { SettingsViewModel(get()) }
    viewModel { HomeViewModel(get(), get(), get(), get()) }
    viewModel { CalendarViewModel(get(), get(), get(), get()) }
    viewModel { StatsViewModel(get(), get()) }
}
