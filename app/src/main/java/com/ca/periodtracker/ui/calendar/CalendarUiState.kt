package com.ca.periodtracker.ui.calendar

import com.ca.domain.model.CalendarDayInfo
import com.ca.domain.model.Period
import com.ca.periodtracker.core.domain.PeriodValidationError
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

data class CalendarUiState(
    val history: List<Period> = emptyList(),
    val currentDate: LocalDate = LocalDate.now(),
    val selectedMonth: YearMonth = YearMonth.from(currentDate),
    val selectedDate: LocalDate? = currentDate,
    val calendarDays: List<CalendarDayInfo> = emptyList(),
    val calendarDaysFailed: Boolean = false,
    val periodEdit: CalendarPeriodEditState? = null,
    val isRemovingPeriod: Boolean = false,
    val removePeriodFailed: Boolean = false,
    val isRecordingPeriod: Boolean = false,
    val recordPeriodError: CalendarPeriodEditError? = null,
    val isDayDetailsOpen: Boolean = false,
) {
    internal val selectedDay: CalendarDayInfo?
        get() = calendarDays.firstOrNull { it.date == selectedDate }

    internal val selectedPeriod: Period?
        get() = selectedDay?.actualPeriod
}

data class CalendarPeriodEditState(
    val period: Period,
    val dateEditor: CalendarPeriodDateEditState? = null,
    val daysEditor: CalendarPeriodDaysEditState? = null,
)

data class CalendarPeriodDaysEditState(
    val recordedDays: ClosedRange<LocalDate>,
    val deselectedDays: Set<LocalDate> = emptySet(),
    val isSaving: Boolean = false,
    val error: CalendarPeriodEditError? = null,
) {
    internal val selectedRange: ClosedRange<LocalDate>?
        get() {
            val selectedCount = ChronoUnit.DAYS.between(recordedDays.start, recordedDays.endInclusive) +
                1 - deselectedDays.size
            if (selectedCount <= 0) return null

            var start = recordedDays.start
            var end = recordedDays.endInclusive
            while (start in deselectedDays) start = start.plusDays(1)
            while (end in deselectedDays) end = end.minusDays(1)

            return (start..end).takeIf { ChronoUnit.DAYS.between(start, end) + 1 == selectedCount }
        }
}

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
