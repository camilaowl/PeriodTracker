package com.ca.periodtracker.feature.cycletracking.domain

import com.ca.periodtracker.core.model.PeriodRecord
import kotlinx.coroutines.flow.Flow

interface PeriodRepository {
    fun observePeriods(): Flow<List<PeriodRecord>>

    suspend fun getPeriods(): List<PeriodRecord>

    suspend fun save(record: PeriodRecord): PeriodRecord

    suspend fun delete(id: Long)
}

class InvalidPeriodRecordException(
    val validationError: PeriodValidationError,
) : IllegalArgumentException(validationError.name)

class PeriodRecordNotFoundException(id: Long) :
    IllegalArgumentException("No period record exists with id $id")
