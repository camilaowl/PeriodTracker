package com.ca.periodtracker.di

import com.ca.domain.usecase.GetTwoWeeksDayInfo
import com.ca.domain.utils.CycleCalculator
import com.ca.utils.CurrentDateSource
import com.ca.periodtracker.ui.settings.SettingsViewModel
import com.ca.periodtracker.ui.calendar.CalendarViewModel
import com.ca.periodtracker.ui.calendar.periodeditbottomdialog.BottomDialogViewModel
import com.ca.periodtracker.ui.home.HomeViewModel
import com.ca.periodtracker.ui.statistics.StatsViewModel
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val appModule = module {
    singleOf<CurrentDateSource>(::CurrentDateSource)
    singleOf(::CycleCalculator)
    singleOf(::GetTwoWeeksDayInfo)
    viewModelOf(::SettingsViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::CalendarViewModel)
    viewModelOf(::BottomDialogViewModel)
    viewModelOf(::StatsViewModel)
}
