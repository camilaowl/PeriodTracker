package com.ca.periodtracker.ui.calendar

import java.time.LocalDate

internal sealed interface CalendarEffect {
    data class ShowPeriodEdit(val date: LocalDate) : CalendarEffect
}
