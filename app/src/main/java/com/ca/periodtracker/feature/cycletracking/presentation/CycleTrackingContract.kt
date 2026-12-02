package com.ca.periodtracker.feature.cycletracking.presentation

import com.ca.periodtracker.core.model.PeriodRecord
import com.ca.periodtracker.feature.cycletracking.domain.CycleEstimator
import com.ca.periodtracker.feature.cycletracking.domain.PeriodValidationError
import java.time.LocalDate

data class CycleTrackingUiState(
    val history: List<PeriodRecord> = emptyList(),
    val insights: CycleInsightsUiState = CycleEstimator().estimate(emptyList()).toUiState(),
    val editor: PeriodEditorUiState? = null,
    val pendingDeleteId: Long? = null,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val loadFailed: Boolean = false,
)

data class PeriodEditorUiState(
    val recordId: Long = 0,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val validationError: PeriodValidationError? = null,
    val saveFailed: Boolean = false,
)

sealed interface CycleTrackingEvent {
    data object AddPeriod : CycleTrackingEvent
    data object StartToday : CycleTrackingEvent
    data class EditPeriod(val id: Long) : CycleTrackingEvent
    data class FinishPeriod(val id: Long) : CycleTrackingEvent
    data class SetStartDate(val date: LocalDate) : CycleTrackingEvent
    data class SetEndDate(val date: LocalDate?) : CycleTrackingEvent
    data object SavePeriod : CycleTrackingEvent
    data object CancelEditor : CycleTrackingEvent
    data class RequestDelete(val id: Long) : CycleTrackingEvent
    data object ConfirmDelete : CycleTrackingEvent
    data object CancelDelete : CycleTrackingEvent
    data object Retry : CycleTrackingEvent
    data object RefreshDate : CycleTrackingEvent
    data object Back : CycleTrackingEvent
}

sealed interface CycleTrackingEffect {
    data object PeriodSaved : CycleTrackingEffect
    data object PeriodDeleted : CycleTrackingEffect
    data object OperationFailed : CycleTrackingEffect
    data object NavigateBack : CycleTrackingEffect
}
