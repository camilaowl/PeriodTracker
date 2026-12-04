package com.ca.periodtracker.feature.calendar.domain

import com.ca.periodtracker.core.domain.PeriodValidationError
import com.ca.domain.model.Period
import kotlinx.coroutines.flow.Flow

interface CalendarRepository {
    fun observePeriods(): Flow<List<Period>>

    suspend fun getPeriods(): List<Period>

    suspend fun save(record: Period): Period

    suspend fun delete(id: Long)
}

class InvalidPeriodRecordException(
    val validationError: PeriodValidationError,
) : IllegalArgumentException(validationError.name)

class PeriodRecordNotFoundException(id: Long) :
    IllegalArgumentException("No period record exists with id $id")
