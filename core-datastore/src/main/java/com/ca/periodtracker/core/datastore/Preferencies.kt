package com.ca.periodtracker.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.ca.domain.model.AppPreferencies
import com.ca.domain.model.UserPreferencies
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class Preferencies(private val dataStore: DataStore<Preferences>) {

    fun appPreferencies(): Flow<AppPreferencies> {
        TODO("Not yet implemented")
    }

    fun userPreferencies(): Flow<UserPreferencies> =
        dataStore.data
            .map { preferences ->
                UserPreferencies(
                    averageMenstruationDuration = preferences[AverageMenstruationDurationDays] ?: 5,
                    averageCycleDuration = preferences[AverageCycleDurationDays] ?: 28,
                    averageLutealPhase = preferences[AverageLutealPhaseDurationDays] ?: 14
                )
            }
            .distinctUntilChanged()

    suspend fun setAverageMenstruationDurationDays(days: Int) {
        dataStore.edit { it[AverageMenstruationDurationDays] = days }
    }

    suspend fun setAverageCycleDurationDays(days: Int) {
        dataStore.edit { it[AverageCycleDurationDays] = days }
    }

    suspend fun setAverageLutealPhaseDurationDays(days: Int) {
        dataStore.edit { it[AverageLutealPhaseDurationDays] = days }
    }

    private companion object {
        val AverageMenstruationDurationDays = intPreferencesKey("average_menstruation_duration_days")
        val AverageCycleDurationDays = intPreferencesKey("average_cycle_duration_days")
        val AverageLutealPhaseDurationDays = intPreferencesKey("average_luteal_phase_duration_days")
    }
}
