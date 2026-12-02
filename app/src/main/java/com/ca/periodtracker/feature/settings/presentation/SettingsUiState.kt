package com.ca.periodtracker.feature.settings.presentation

import com.ca.periodtracker.core.domain.SettingsValidationError
import com.ca.periodtracker.core.model.SettingParameter
import com.ca.periodtracker.core.model.UserSettings

data class SettingInput(val parameter: SettingParameter, val text: String, val error: SettingsValidationError? = null)

data class SettingsUiState(
    val settings: UserSettings = UserSettings(), val input: SettingInput? = null,
    val loading: Boolean = true, val loadFailed: Boolean = false, val saving: Boolean = false, val notice: Int? = null,
)
