package com.ca.periodtracker.ui.calendar

import java.time.LocalDate

sealed interface CalendarEvent {
    data class ChangeMonth(val offset: Long) : CalendarEvent
    data object Today : CalendarEvent
    data class SelectDate(val date: LocalDate) : CalendarEvent
    data object StartPeriod : CalendarEvent
    data object EndPeriod : CalendarEvent
    data class EditPeriod(val id: Long) : CalendarEvent
}
