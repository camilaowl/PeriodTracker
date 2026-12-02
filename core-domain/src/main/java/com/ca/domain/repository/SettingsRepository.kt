package com.ca.periodtracker.feature.settings.domain

import com.ca.periodtracker.core.model.SettingParameter
import com.ca.periodtracker.core.model.UserSettings
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    fun observeSettings(): Flow<UserSettings>
    suspend fun getSettings(): UserSettings
    suspend fun update(parameter: SettingParameter, days: Int): UserSettings
}
