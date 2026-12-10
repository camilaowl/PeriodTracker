package com.ca.domain.repository

import com.ca.domain.model.CalendarDayInfo
import com.ca.domain.model.CurrentCycle
import com.ca.domain.model.Cycle
import com.ca.domain.model.CyclePrediction
import com.ca.periodtracker.core.domain.PeriodValidationError
import com.ca.domain.model.Period
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface CalendarRepository {
    fun observePeriods(): Flow<List<Period>>

    fun currentCycle(): Flow<CurrentCycle?>

    fun cycles(): Flow<List<Cycle>>

    fun prediction(): Flow<CyclePrediction?>

    fun calendarDaysForRange(from: LocalDate, to: LocalDate): Flow<List<CalendarDayInfo>>

    suspend fun getPeriods(): List<Period>

    suspend fun save(record: Period): Period

    suspend fun delete(id: Long)
}

class InvalidPeriodRecordException(
    val validationError: PeriodValidationError,
) : IllegalArgumentException(validationError.name)

class PeriodRecordNotFoundException(id: Long) :
    IllegalArgumentException("No period record exists with id $id")
