package com.ca.periodtracker.ui.calendar

import com.ca.domain.model.CalendarDayInfo
import com.ca.domain.model.Period
import java.time.LocalDate
import java.time.YearMonth

data class CalendarUiState(
    val history: List<Period> = emptyList(),
    val currentDate: LocalDate = LocalDate.now(),
    val selectedMonth: YearMonth = YearMonth.from(currentDate),
    val selectedDate: LocalDate? = null,
    val calendarDays: List<CalendarDayInfo> = emptyList(),
    val calendarDaysFailed: Boolean = false,
)
