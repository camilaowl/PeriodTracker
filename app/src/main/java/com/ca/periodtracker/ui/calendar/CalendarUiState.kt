package com.ca.periodtracker.ui.calendar

import com.ca.periodtracker.core.domain.CyclePrediction
import com.ca.periodtracker.core.domain.PeriodValidationError
import com.ca.domain.model.Period
import java.time.LocalDate
import java.time.YearMonth

data class PeriodEditorState(
    val periodId: Long = 0,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val error: PeriodValidationError? = null,
)

data class CalendarUiState(
    val history: List<Period> = emptyList(),
    val today: LocalDate = LocalDate.now(),
    val month: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val prediction: CyclePrediction? = null,
    val detailsOpen: Boolean = false,
    val editor: PeriodEditorState? = null,
    val pickingStart: Boolean? = null,
    val pickerDate: LocalDate? = null,
    val pendingDelete: Long? = null,
    val loading: Boolean = true,
    val loadFailed: Boolean = false,
    val saving: Boolean = false,
    val notice: Int? = null,
)
