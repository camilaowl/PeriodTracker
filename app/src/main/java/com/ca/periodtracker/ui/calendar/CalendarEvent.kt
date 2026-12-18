package com.ca.periodtracker.ui.calendar

import java.time.LocalDate

sealed interface CalendarEvent {
    data class ChangeMonth(val offset: Long) : CalendarEvent
    data class SelectDate(val date: LocalDate) : CalendarEvent
    data object DismissDayDetails : CalendarEvent
    data object StartPeriod : CalendarEvent
    data object EndPeriod : CalendarEvent
    data class EditPeriod(val id: Long) : CalendarEvent
    data class RemovePeriod(val id: Long) : CalendarEvent
    data class TogglePeriodDay(val date: LocalDate) : CalendarEvent
    data object SavePeriodDays : CalendarEvent
    data class EditPeriodDate(val field: CalendarPeriodDateField) : CalendarEvent
    data class ChangePeriodEditDate(val date: LocalDate) : CalendarEvent
    data class SavePeriodEditDate(val date: LocalDate) : CalendarEvent
    data object CancelPeriodEditDate : CalendarEvent
    data object DismissPeriodEdit : CalendarEvent
}
