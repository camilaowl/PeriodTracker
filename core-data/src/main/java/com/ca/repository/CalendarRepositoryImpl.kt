package com.ca.repository

import androidx.room3.withWriteTransaction
import com.ca.domain.model.CalendarDayInfo
import com.ca.domain.model.CurrentCycle
import com.ca.domain.model.Cycle
import com.ca.domain.model.CyclePrediction
import com.ca.periodtracker.core.database.PeriodDao
import com.ca.periodtracker.core.database.PeriodTrackerDatabase
import com.ca.periodtracker.core.database.entities.toModel
import com.ca.periodtracker.core.database.entities.toEntity
import com.ca.domain.repository.InvalidPeriodRecordException
import com.ca.domain.repository.PeriodRecordNotFoundException
import com.ca.domain.repository.CalendarRepository
import com.ca.domain.repository.SettingsRepository
import com.ca.periodtracker.core.domain.CurrentDateSource
import com.ca.periodtracker.core.domain.PeriodRecordValidator
import com.ca.periodtracker.core.domain.PeriodValidationResult
import com.ca.domain.model.Period
import com.ca.domain.utils.CycleCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class CalendarRepositoryImpl(
    private val database: PeriodTrackerDatabase,
    private val dao: PeriodDao,
    private val calculator: CycleCalculator,
    private val validator: PeriodRecordValidator,
    private val settingsRepository: SettingsRepository,
    private val dateSource: CurrentDateSource,
) : CalendarRepository {
    override fun observePeriods(): Flow<List<Period>> = dao.observeAll().map { entities ->
        entities.map { it.toModel() }
    }

    override fun currentCycle(): Flow<CurrentCycle?> = observeCycleData { _, snapshot ->
        snapshot.currentCycle
    }

    override fun cycles(): Flow<List<Cycle>> = observeCycleData { _, snapshot ->
        snapshot.completedCycles
    }

    override fun prediction(): Flow<CyclePrediction?> = observeCycleData { _, snapshot ->
        snapshot.prediction
    }

    override fun calendarDaysForRange(from: LocalDate, to: LocalDate): Flow<List<CalendarDayInfo>> {
        if (from.isAfter(to)) return flowOf(emptyList())

        return observeCycleData { periods, snapshot ->
            generateSequence(from) { date ->
                if (date.isBefore(to)) date.plusDays(1) else null
            }.map { date ->
                calculator.dayInfo(periods, snapshot.prediction, date, snapshot.asOf)
            }.toList()
        }
    }

    private fun <T> observeCycleData(
        transform: (List<Period>, CycleCalculator.CycleSnapshot) -> T,
    ): Flow<T> = combine(
        observePeriods(),
        settingsRepository.userPreferencies(),
        dateSource.today,
    ) { periods, settings, today ->
        transform(periods, calculator.calculate(periods, settings, today))
    }

    override suspend fun getPeriods(): List<Period> = dao.getAll().map { it.toModel() }

    override suspend fun save(record: Period): Period = database.withWriteTransaction {
        if (record.id > 0 && dao.getById(record.id) == null) {
            throw PeriodRecordNotFoundException(record.id)
        }

        when (val result = validator.validate(record, dao.getAll().map { it.toModel() })) {
            is PeriodValidationResult.Invalid -> throw InvalidPeriodRecordException(result.error)
            PeriodValidationResult.Valid -> Unit
        }

        if (record.id == 0L) {
            record.copy(id = dao.insert(record.toEntity()))
        } else {
            if (dao.update(record.toEntity()) == 0) {
                throw PeriodRecordNotFoundException(record.id)
            }
            record
        }
    }

    override suspend fun delete(id: Long) {
        database.withWriteTransaction {
            if (dao.deleteById(id) == 0) {
                throw PeriodRecordNotFoundException(id)
            }
        }
    }
}
