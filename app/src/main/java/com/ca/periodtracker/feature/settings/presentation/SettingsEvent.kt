package com.ca.periodtracker.feature.settings.presentation

import com.ca.periodtracker.core.model.SettingParameter

sealed interface SettingsEvent {
    data class Edit(val parameter: SettingParameter) : SettingsEvent
    data class ChangeText(val text: String) : SettingsEvent
    data object Apply : SettingsEvent
    data object Dismiss : SettingsEvent
    data object Retry : SettingsEvent
}
