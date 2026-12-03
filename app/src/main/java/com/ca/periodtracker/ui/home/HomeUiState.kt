package com.ca.periodtracker.ui.home

import com.ca.periodtracker.core.domain.CyclePrediction
import com.ca.periodtracker.core.domain.CycleStatus
import com.ca.periodtracker.core.domain.PeriodValidationError
import com.ca.periodtracker.core.model.PeriodRecord
import java.time.LocalDate

data class HomeUiState(
    val today: LocalDate = LocalDate.now(),
    val prediction: CyclePrediction? = null,
    val cycleDay: Long? = null,
    val status: CycleStatus? = null,
    val progress: Float = 0f,
    val activePeriod: PeriodRecord? = null,
    val ongoingDays: Long? = null,
)
