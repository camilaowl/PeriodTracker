package com.ca.periodtracker.core.domain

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
        val history = existingRecords.filterNot { it.id == editingRecordId } + candidate
        if (history.any { it.startDate.isAfter(today) }) {
            return PeriodValidationResult.Invalid(PeriodValidationError.StartDateInFuture)
        }
        if (history.any { it.endDate?.isAfter(today) == true }) {
            return PeriodValidationResult.Invalid(PeriodValidationError.EndDateInFuture)
        }
        if (history.any { it.endDate?.isBefore(it.startDate) == true }) {
            return PeriodValidationResult.Invalid(PeriodValidationError.EndBeforeStart)
        }

        if (history.count(PeriodRecord::isOngoing) > 1) {
            return PeriodValidationResult.Invalid(PeriodValidationError.OngoingPeriodAlreadyExists)
        }
        val chronological = history.sortedBy(PeriodRecord::startDate)
        if (history.map(PeriodRecord::startDate).distinct().size != history.size ||
            chronological.dropLast(1).any(PeriodRecord::isOngoing) ||
            chronological.zipWithNext().any { (previous, next) -> previous.overlaps(next) }) {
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
