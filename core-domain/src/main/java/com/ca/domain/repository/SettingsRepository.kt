package com.ca.domain.repository

import com.ca.domain.model.AppPreferencies
import com.ca.domain.model.settings.UserPreferencies
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    fun appPreferencies(): Flow<AppPreferencies>
    fun userPreferencies(): Flow<UserPreferencies>
    suspend fun updateMenstruationDuration(days: Int)
    suspend fun updateCycleDuration(days: Int)
    suspend fun updateLutealPhaseDuration(days: Int)
}
