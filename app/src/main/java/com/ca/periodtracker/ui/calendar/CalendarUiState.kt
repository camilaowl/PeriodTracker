package com.ca.periodtracker.ui.calendar

import com.ca.domain.model.CyclePrediction
import com.ca.domain.model.Period
import java.time.LocalDate
import java.time.YearMonth

data class PeriodEditorState(
    val periodId: Long = 0,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
)

data class PeriodDatePickerState(
    val isPickingStart: Boolean,
    val date: LocalDate,
)

data class CalendarUiState(
    val history: List<Period> = emptyList(),
    val today: LocalDate = LocalDate.now(),
    val month: YearMonth = YearMonth.from(today),
    val selectedDate: LocalDate = today,
    val prediction: CyclePrediction? = null,
    val detailsOpen: Boolean = false,
    val editor: PeriodEditorState? = null,
    val datePicker: PeriodDatePickerState? = null,
    val deleteConfirmationOpen: Boolean = false,
)
