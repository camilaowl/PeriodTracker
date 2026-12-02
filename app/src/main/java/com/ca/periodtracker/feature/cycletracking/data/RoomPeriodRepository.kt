package com.ca.periodtracker.feature.cycletracking.data

import androidx.room3.withWriteTransaction
import com.ca.periodtracker.core.data.dao.PeriodRecordDao
import com.ca.periodtracker.core.data.entity.toDomain
import com.ca.periodtracker.core.data.entity.toEntity
import com.ca.periodtracker.core.database.PeriodTrackerDatabase
import com.ca.periodtracker.core.model.PeriodRecord
import com.ca.periodtracker.feature.cycletracking.domain.InvalidPeriodRecordException
import com.ca.periodtracker.feature.cycletracking.domain.PeriodRecordNotFoundException
import com.ca.periodtracker.feature.cycletracking.domain.PeriodRecordValidator
import com.ca.periodtracker.feature.cycletracking.domain.PeriodRepository
import com.ca.periodtracker.feature.cycletracking.domain.PeriodValidationResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomPeriodRepository(
    private val database: PeriodTrackerDatabase,
    private val validator: PeriodRecordValidator = PeriodRecordValidator(),
) : PeriodRepository {
    private val dao: PeriodRecordDao = database.periodRecordDao()

    override fun observePeriods(): Flow<List<PeriodRecord>> = dao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    override suspend fun getPeriods(): List<PeriodRecord> = dao.getAll().map { it.toDomain() }

    override suspend fun save(record: PeriodRecord): PeriodRecord = database.withWriteTransaction {
        if (record.id > 0 && dao.getById(record.id) == null) {
            throw PeriodRecordNotFoundException(record.id)
        }

        when (val result = validator.validate(record, dao.getAll().map { it.toDomain() })) {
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
