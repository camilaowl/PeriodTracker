package com.ca.periodtracker.feature.settings.presentation

sealed interface SettingsEvent {
    data class UpdateMenstruationDuration(val days: Int) : SettingsEvent
    data class UpdateCycleDuration(val days: Int) : SettingsEvent
    data class UpdateLutealPhaseDuration(val days: Int) : SettingsEvent
}
