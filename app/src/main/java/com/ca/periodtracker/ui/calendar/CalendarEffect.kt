package com.ca.periodtracker.ui.calendar

internal sealed interface CalendarEffect {
    data class ShowPeriodEdit(val periodId: Long) : CalendarEffect
}
