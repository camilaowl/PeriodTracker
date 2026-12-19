package com.ca.periodtracker.ui.calendar

import com.ca.domain.model.DateRange
import java.time.LocalDate

sealed interface CalendarEvent {
    data object NextMonth : CalendarEvent

    data object PrevMonth : CalendarEvent
    data class SelectDate(val date: LocalDate) : CalendarEvent
    data object StartPeriod : CalendarEvent
    data object EndPeriod : CalendarEvent
    data class EditPeriod(val id: Long) : CalendarEvent
    data class RemovePeriod(val id: Long) : CalendarEvent
    data class SavePeriodDays(val dateRange: DateRange) : CalendarEvent
    data class EditPeriodDate(val field: CalendarPeriodDateField) : CalendarEvent
}
