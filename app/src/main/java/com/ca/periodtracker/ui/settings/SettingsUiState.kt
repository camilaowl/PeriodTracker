package com.ca.periodtracker.ui.settings

import com.ca.domain.model.AppPreferencies
import com.ca.domain.model.settings.UserPreferencies

data class SettingsUiState(
    val appPreferencies: AppPreferencies = AppPreferencies(darkTheme = false),
    val userPreferencies: UserPreferencies = UserPreferencies()
)
