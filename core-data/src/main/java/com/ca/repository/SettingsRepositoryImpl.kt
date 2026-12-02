package com.ca.repository

import com.ca.periodtracker.core.datastore.Preferencies
import com.ca.domain.repository.SettingsRepository
import com.ca.periodtracker.core.model.SettingParameter
import com.ca.periodtracker.core.model.UserSettings
import kotlinx.coroutines.flow.Flow

class SettingsRepositoryImpl(
    private val preferencies: Preferencies,
) : SettingsRepository {
    override fun getAverageMenstruationDurationDays(): Flow<Int> =
        preferencies.getAverageMenstruationDurationDays()

    override suspend fun setAverageMenstruationDurationDays(days: Int) =
        preferencies.setAverageMenstruationDurationDays(days)

    override fun getAverageCycleDurationDays(): Flow<Int> =
        preferencies.getAverageCycleDurationDays()

    override suspend fun setAverageCycleDurationDays(days: Int) =
        preferencies.setAverageCycleDurationDays(days)

    override fun getAverageLutealPhaseDurationDays(): Flow<Int> =
        preferencies.getAverageLutealPhaseDurationDays()

    override suspend fun setAverageLutealPhaseDurationDays(days: Int) =
        preferencies.setAverageLutealPhaseDurationDays(days)

}
