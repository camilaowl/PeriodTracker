package com.ca.domain.error

import com.ca.periodtracker.core.domain.PeriodValidationError

sealed interface CalendarPeriodEditError {
    data class InvalidDate(val validationError: PeriodValidationError) : CalendarPeriodEditError
    data object RecordUnavailable : CalendarPeriodEditError
    data object SaveFailed : CalendarPeriodEditError
    data object RemoveFailed : CalendarPeriodEditError
}
