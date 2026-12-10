package com.ca.periodtracker.di

import com.ca.periodtracker.core.domain.CurrentDateSource
import com.ca.domain.usecase.GetTwoWeeksDayInfo
import com.ca.domain.utils.CycleCalculator
import com.ca.periodtracker.ui.calendar.CalendarViewModel
import com.ca.periodtracker.ui.home.HomeViewModel
import com.ca.periodtracker.feature.settings.presentation.SettingsViewModel
import com.ca.periodtracker.ui.statistics.StatsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single { CurrentDateSource() }
    single { CycleCalculator() }
    single { GetTwoWeeksDayInfo(get(), get(), get()) }
    viewModel { SettingsViewModel(get()) }
    viewModel { HomeViewModel(get(), get(), get(), get(), get()) }
    viewModel { CalendarViewModel(get(), get(), get(), get(), get()) }
    viewModel { StatsViewModel(get(), get(), get()) }
}
