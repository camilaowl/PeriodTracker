package com.ca.periodtracker.feature.home.presentation

import com.ca.periodtracker.core.domain.CyclePrediction
import com.ca.periodtracker.core.domain.CycleStatus
import com.ca.periodtracker.core.domain.PeriodValidationError
import com.ca.periodtracker.core.model.PeriodRecord
import java.time.LocalDate

data class HomeDateInput(val periodId: Long, val date: LocalDate, val error: PeriodValidationError? = null)

data class HomeUiState(
    val history: List<PeriodRecord> = emptyList(),
    val today: LocalDate = LocalDate.now(),
    val prediction: CyclePrediction? = null,
    val cycleDay: Long? = null,
    val status: CycleStatus? = null,
    val progress: Float = 0f,
    val activePeriod: PeriodRecord? = null,
    val ongoingDays: Long? = null,
    val input: HomeDateInput? = null,
    val loading: Boolean = true,
    val loadFailed: Boolean = false,
    val saving: Boolean = false,
    val notice: Int? = null,
)
