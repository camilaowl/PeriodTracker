package com.ca.periodtracker.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.ca.domain.model.AppPreferencies
import com.ca.domain.model.settings.CyclePredictionSettings
import com.ca.domain.model.settings.UserPreferencies
import com.ca.domain.utils.CycleConstants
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
                    cyclePredictionSettings = CyclePredictionSettings(
                        averageMenstruationDuration = preferences[AVERAGE_MENSTRUATION_DURATION_DAYS]
                            ?: CycleConstants.PERIOD_LENGTH_DAYS,
                        averageCycleDuration = preferences[AVERAGE_CYCLE_DURATION_DAYS]
                            ?: CycleConstants.CYCLE_LENGTH_DAYS,
                        averageLutealPhase = preferences[AVERAGE_LUTEAL_PHASE_DURATION_DAYS]
                            ?: CycleConstants.LUTEAL_LENGTH_DAYS,
                    ),
                )
            }
            .distinctUntilChanged()

    suspend fun setAverageMenstruationDurationDays(days: Int) {
        dataStore.edit { it[AVERAGE_MENSTRUATION_DURATION_DAYS] = days }
    }

    suspend fun setAverageCycleDurationDays(days: Int) {
        dataStore.edit { it[AVERAGE_CYCLE_DURATION_DAYS] = days }
    }

    suspend fun setAverageLutealPhaseDurationDays(days: Int) {
        dataStore.edit { it[AVERAGE_LUTEAL_PHASE_DURATION_DAYS] = days }
    }

    private companion object {
        val AVERAGE_MENSTRUATION_DURATION_DAYS = intPreferencesKey("average_menstruation_duration_days")
        val AVERAGE_CYCLE_DURATION_DAYS = intPreferencesKey("average_cycle_duration_days")
        val AVERAGE_LUTEAL_PHASE_DURATION_DAYS = intPreferencesKey("average_luteal_phase_duration_days")
    }
}
