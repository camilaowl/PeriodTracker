package com.ca.periodtracker.feature.calendar.presentation

import com.ca.periodtracker.core.navigation.CalendarEditRequest
import java.time.LocalDate

sealed interface CalendarEvent {
    data class ChangeMonth(val offset: Long) : CalendarEvent
    data object Today : CalendarEvent
    data class SelectDate(val date: LocalDate) : CalendarEvent
    data object StartPeriod : CalendarEvent
    data object EndPeriod : CalendarEvent
    data class EditPeriod(val id: Long) : CalendarEvent
    data class OpenRequestedPeriod(val request: CalendarEditRequest) : CalendarEvent
    data class PickField(val start: Boolean) : CalendarEvent
    data class SelectPickerDate(val date: LocalDate) : CalendarEvent
    data object ConfirmPicker : CalendarEvent
    data class SetOngoing(val ongoing: Boolean) : CalendarEvent
    data object Save : CalendarEvent
    data object Dismiss : CalendarEvent
    data object RequestDelete : CalendarEvent
    data object ConfirmDelete : CalendarEvent
    data object CancelDelete : CalendarEvent
    data object Retry : CalendarEvent
}
