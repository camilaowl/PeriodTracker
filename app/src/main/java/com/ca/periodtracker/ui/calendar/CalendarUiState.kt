package com.ca.periodtracker.ui.calendar

import com.ca.domain.model.CalendarDayInfo
import com.ca.domain.model.Period
import com.ca.periodtracker.core.domain.PeriodValidationError
import java.time.LocalDate
import java.time.YearMonth

data class CalendarUiState(
    val history: List<Period> = emptyList(),
    val currentDate: LocalDate = LocalDate.now(),
    val selectedMonth: YearMonth = YearMonth.from(currentDate),
    val selectedDate: LocalDate? = null,
    val calendarDays: List<CalendarDayInfo> = emptyList(),
    val calendarDaysFailed: Boolean = false,
    val periodEdit: CalendarPeriodEditState? = null,
) {
    internal val selectedPeriod: Period?
        get() = calendarDays.firstOrNull { it.date == selectedDate }?.actualPeriod
}

data class CalendarPeriodEditState(
    val period: Period,
    val dateEditor: CalendarPeriodDateEditState? = null,
)

data class CalendarPeriodDateEditState(
    val field: CalendarPeriodDateField,
    val date: LocalDate,
    val isSaving: Boolean = false,
    val error: CalendarPeriodEditError? = null,
)

enum class CalendarPeriodDateField { Start, End }

sealed interface CalendarPeriodEditError {
    data class InvalidDate(val validationError: PeriodValidationError) : CalendarPeriodEditError
    data object RecordUnavailable : CalendarPeriodEditError
    data object SaveFailed : CalendarPeriodEditError
}
