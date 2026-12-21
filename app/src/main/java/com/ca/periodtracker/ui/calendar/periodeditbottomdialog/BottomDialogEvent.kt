package com.ca.periodtracker.ui.calendar.periodeditbottomdialog

import com.ca.domain.model.Period
import java.time.LocalDate

internal sealed interface BottomDialogEvent {
    data class ChangePeriodDates(val period: Period) : BottomDialogEvent
    data class ToggleDay(val date: LocalDate) : BottomDialogEvent
    data object SaveDates : BottomDialogEvent
    data object CancelEdit : BottomDialogEvent
    data object StartPeriod : BottomDialogEvent
    data class EndPeriod(val periodId: Long) : BottomDialogEvent
    data class RemovePeriod(val periodId: Long) : BottomDialogEvent
    data object Dismiss : BottomDialogEvent
}
