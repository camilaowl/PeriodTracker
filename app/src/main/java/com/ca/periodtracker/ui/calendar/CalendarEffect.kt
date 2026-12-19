package com.ca.periodtracker.ui.calendar

internal sealed interface CalendarEffect {
    data object ShowPeriodEdit : CalendarEffect
}
