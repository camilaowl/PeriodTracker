package com.ca.periodtracker.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class Preferencies(private val dataStore: DataStore<Preferences>) {
    fun getAverageMenstruationDurationDays(): Flow<Int> =
        observeDays(AverageMenstruationDurationDays, defaultDays = 5)

    suspend fun setAverageMenstruationDurationDays(days: Int) {
        dataStore.edit { it[AverageMenstruationDurationDays] = days }
    }

    fun getAverageCycleDurationDays(): Flow<Int> =
        observeDays(AverageCycleDurationDays, defaultDays = 28)

    suspend fun setAverageCycleDurationDays(days: Int) {
        dataStore.edit { it[AverageCycleDurationDays] = days }
    }

    fun getAverageLutealPhaseDurationDays(): Flow<Int> =
        observeDays(AverageLutealPhaseDurationDays, defaultDays = 14)

    suspend fun setAverageLutealPhaseDurationDays(days: Int) {
        dataStore.edit { it[AverageLutealPhaseDurationDays] = days }
    }

    private fun observeDays(key: Preferences.Key<Int>, defaultDays: Int): Flow<Int> =
        dataStore.data.map { it[key] ?: defaultDays }.distinctUntilChanged()

    private companion object {
        val AverageMenstruationDurationDays = intPreferencesKey("average_menstruation_duration_days")
        val AverageCycleDurationDays = intPreferencesKey("average_cycle_duration_days")
        val AverageLutealPhaseDurationDays = intPreferencesKey("average_luteal_phase_duration_days")
    }
}
