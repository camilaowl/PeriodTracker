package com.ca.periodtracker.feature.settings.presentation

import com.ca.domain.model.AppPreferencies
import com.ca.domain.model.UserPreferencies


data class SettingsUiState(
    val appPreferencies: AppPreferencies = AppPreferencies(darkTheme = false),
    val userPreferencies: UserPreferencies = UserPreferencies(5, 28, 14)
)
