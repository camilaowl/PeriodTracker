package com.ca.domain.repository

import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    fun getAverageMenstruationDurationDays(): Flow<Int>
    suspend fun setAverageMenstruationDurationDays(days: Int)

    fun getAverageCycleDurationDays(): Flow<Int>
    suspend fun setAverageCycleDurationDays(days: Int)

    fun getAverageLutealPhaseDurationDays(): Flow<Int>
    suspend fun setAverageLutealPhaseDurationDays(days: Int)
}
