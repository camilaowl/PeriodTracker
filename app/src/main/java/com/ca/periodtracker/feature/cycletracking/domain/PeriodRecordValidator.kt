package com.ca.periodtracker.feature.cycletracking.domain

import com.ca.periodtracker.core.model.PeriodRecord
import java.time.LocalDate

class PeriodRecordValidator(
    private val currentDate: () -> LocalDate = LocalDate::now,
) {
    fun validate(
        candidate: PeriodRecord,
        existingRecords: List<PeriodRecord>,
        editingRecordId: Long? = candidate.id.takeIf { it > 0 },
    ): PeriodValidationResult {
        val today = currentDate()
        if (candidate.startDate.isAfter(today)) {
            return PeriodValidationResult.Invalid(PeriodValidationError.StartDateInFuture)
        }
        if (candidate.endDate?.isAfter(today) == true) {
            return PeriodValidationResult.Invalid(PeriodValidationError.EndDateInFuture)
        }
        if (candidate.endDate?.isBefore(candidate.startDate) == true) {
            return PeriodValidationResult.Invalid(PeriodValidationError.EndBeforeStart)
        }

        val otherRecords = existingRecords.filterNot { it.id == editingRecordId }
        if (candidate.isOngoing && otherRecords.any(PeriodRecord::isOngoing)) {
            return PeriodValidationResult.Invalid(PeriodValidationError.OngoingPeriodAlreadyExists)
        }
        if (otherRecords.any { it.overlaps(candidate) }) {
            return PeriodValidationResult.Invalid(PeriodValidationError.OverlapsExistingPeriod)
        }

        return PeriodValidationResult.Valid
    }

    private fun PeriodRecord.overlaps(other: PeriodRecord): Boolean {
        val thisEnds = endDate ?: LocalDate.MAX
        val otherEnds = other.endDate ?: LocalDate.MAX
        return !startDate.isAfter(otherEnds) && !other.startDate.isAfter(thisEnds)
    }
}

sealed interface PeriodValidationResult {
    data object Valid : PeriodValidationResult

    data class Invalid(val error: PeriodValidationError) : PeriodValidationResult
}

enum class PeriodValidationError {
    StartDateInFuture,
    EndDateInFuture,
    EndBeforeStart,
    OverlapsExistingPeriod,
    OngoingPeriodAlreadyExists,
}
