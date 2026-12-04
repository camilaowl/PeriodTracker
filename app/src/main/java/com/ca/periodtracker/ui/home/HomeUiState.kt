package com.ca.periodtracker.ui.home

import com.ca.periodtracker.core.domain.CyclePrediction
import com.ca.periodtracker.core.domain.CycleStatus
import com.ca.domain.model.Period
import java.time.LocalDate
import com.ca.periodtracker.ui.designsystem.components.PeriodDayStyle
import com.ca.periodtracker.core.domain.PeriodValidationError

data class HomeUiState(
    val today: LocalDate = LocalDate.now(),
    val history: List<Period> = emptyList(),
    val prediction: CyclePrediction? = null,
    val cycleDay: Long? = null,
    val status: CycleStatus? = null,
    val activePeriod: Period? = null,
    val selection: LocalDate? = null,
    val endingId: Long? = null,
    val ending: Boolean = false,
    val periodDays: Map<LocalDate, PeriodDayStyle> = emptyMap(),
    val loading: Boolean = true,
    val loadFailed: Boolean = false,
    val saving: Boolean = false,
    val error: Boolean = false,
    val validationError: PeriodValidationError? = null,
)
