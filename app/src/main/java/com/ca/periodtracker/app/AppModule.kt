package com.ca.periodtracker.app

import com.ca.periodtracker.core.domain.CurrentDateSource
import com.ca.periodtracker.feature.settings.presentation.SettingsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single { CurrentDateSource() }
    viewModel { SettingsViewModel(get()) }
}
