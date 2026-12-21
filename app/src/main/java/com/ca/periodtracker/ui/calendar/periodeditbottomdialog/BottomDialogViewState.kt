package com.ca.periodtracker.ui.calendar.periodeditbottomdialog

import com.ca.domain.error.CalendarPeriodEditError
import com.ca.domain.model.Period
import com.ca.periodtracker.ui.calendar.CalendarPeriodEditState
import com.ca.periodtracker.ui.calendar.recordedDays
import java.time.LocalDate

internal data class BottomDialogViewState(
    val selectedDate: LocalDate,
    val currentDate: LocalDate,
    val periods: List<Period>,
    val periodEdit: CalendarPeriodEditState? = null,
    val isSaving: Boolean = false,
    val error: CalendarPeriodEditError? = null,
) {
    val selectedPeriod: Period?
        get() = periods.firstOrNull { selectedDate in it.recordedDays(currentDate) }

    fun canSelectDay(date: LocalDate, periodId: Long): Boolean =
        !date.isAfter(currentDate) && periods.none {
            it.id != periodId && date in it.recordedDays(currentDate)
        }
}
