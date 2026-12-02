package com.ca.periodtracker.feature.calendar.domain

import com.ca.periodtracker.core.domain.PeriodValidationError
import com.ca.periodtracker.core.model.PeriodRecord
import kotlinx.coroutines.flow.Flow

interface CalendarRepository {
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
