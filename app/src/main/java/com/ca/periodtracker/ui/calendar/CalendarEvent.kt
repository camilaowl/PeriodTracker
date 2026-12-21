package com.ca.periodtracker.ui.calendar

import java.time.LocalDate

sealed interface CalendarEvent {
    data object NextMonth : CalendarEvent
    data object PrevMonth : CalendarEvent
    data class SelectDate(val date: LocalDate) : CalendarEvent
}
