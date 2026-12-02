package com.ca.repository

import com.ca.domain.model.AppPreferencies
import com.ca.domain.model.UserPreferencies
import com.ca.periodtracker.core.datastore.Preferencies
import com.ca.domain.repository.SettingsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class SettingsRepositoryImpl(
    private val preferencies: Preferencies,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : SettingsRepository {

    override fun appPreferencies(): Flow<AppPreferencies> {
        TODO("Not yet implemented")
    }

    override fun userPreferencies(): Flow<UserPreferencies> = preferencies.userPreferencies()

    override suspend fun updateMenstruationDuration(days: Int) = withContext(ioDispatcher) {
        preferencies.setAverageMenstruationDurationDays(days)
    }

    override suspend fun updateCycleDuration(days: Int) = withContext(ioDispatcher) {
        preferencies.setAverageCycleDurationDays(days)
    }

    override suspend fun updateLutealPhaseDuration(days: Int) = withContext(ioDispatcher) {
        preferencies.setAverageLutealPhaseDurationDays(days)
    }
}
