package com.ca.periodtracker.ui.calendar

import com.ca.domain.model.CalendarDayInfo
import com.ca.domain.model.CurrentCycle
import com.ca.domain.model.Period
import java.time.LocalDate
import java.time.YearMonth

data class CalendarViewState(
    val currentDate: LocalDate = LocalDate.now(),
    val selectedMonth: YearMonth = YearMonth.from(currentDate),
    val selectedDate: LocalDate = currentDate,
    val calendarDays: List<CalendarDayInfo> = emptyList(),
    val selectedDayInfo: CalendarDayInfo? = null,
    val currentCycle: CurrentCycle? = null,
    val periods: List<Period> = emptyList(),
)

internal fun Period.recordedDays(today: LocalDate): ClosedRange<LocalDate> = startDate..(endDate ?: today)
