package com.ca.periodtracker.ui.calendar

import java.time.LocalDate

internal sealed interface CalendarEffect {
    data class ShowDayDetails(val date: LocalDate) : CalendarEffect
    data class ShowPeriodEdit(val periodId: Long) : CalendarEffect
    data class PeriodRemoved(val date: LocalDate) : CalendarEffect
    data class PeriodRecorded(val date: LocalDate) : CalendarEffect
}
