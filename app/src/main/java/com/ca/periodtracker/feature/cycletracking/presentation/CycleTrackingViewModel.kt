package com.ca.periodtracker.feature.cycletracking.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ca.periodtracker.core.model.PeriodRecord
import com.ca.periodtracker.feature.cycletracking.domain.CycleEstimator
import com.ca.periodtracker.feature.cycletracking.domain.InvalidPeriodRecordException
import com.ca.periodtracker.feature.cycletracking.domain.PeriodRepository
import com.ca.periodtracker.feature.cycletracking.domain.PeriodRecordValidator
import com.ca.periodtracker.feature.cycletracking.domain.PeriodValidationError
import com.ca.periodtracker.feature.cycletracking.domain.PeriodValidationResult
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CycleTrackingViewModel(
    private val repository: PeriodRepository,
    private val savedStateHandle: SavedStateHandle,
    private val today: () -> LocalDate = LocalDate::now,
    private val estimator: CycleEstimator = CycleEstimator(),
) : ViewModel() {
    private val mutableState = MutableStateFlow(CycleTrackingUiState(editor = restoreEditor()))
    val state = mutableState.asStateFlow()
    private val effectChannel = Channel<CycleTrackingEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()
    private var historyJob: Job? = null

    init { observeHistory() }

    fun onEvent(event: CycleTrackingEvent) {
        if (state.value.isSaving) return
        when (event) {
            CycleTrackingEvent.AddPeriod, CycleTrackingEvent.StartToday -> setEditor(
                PeriodEditorUiState(startDate = today()),
            )
            is CycleTrackingEvent.EditPeriod -> edit(event.id, finish = false)
            is CycleTrackingEvent.FinishPeriod -> edit(event.id, finish = true)
            is CycleTrackingEvent.SetStartDate -> state.value.editor?.let {
                setEditor(it.copy(startDate = event.date, validationError = null, saveFailed = false))
            }
            is CycleTrackingEvent.SetEndDate -> state.value.editor?.let {
                setEditor(it.copy(endDate = event.date, validationError = null, saveFailed = false))
            }
            CycleTrackingEvent.SavePeriod -> save()
            CycleTrackingEvent.CancelEditor -> setEditor(null)
            is CycleTrackingEvent.RequestDelete -> mutableState.update { it.copy(pendingDeleteId = event.id) }
            CycleTrackingEvent.CancelDelete -> mutableState.update { it.copy(pendingDeleteId = null) }
            CycleTrackingEvent.ConfirmDelete -> delete()
            CycleTrackingEvent.Retry -> observeHistory()
            CycleTrackingEvent.RefreshDate -> mutableState.update {
                it.copy(insights = estimator.estimate(it.history, today()).toUiState())
            }
            CycleTrackingEvent.Back -> when {
                state.value.editor != null -> setEditor(null)
                state.value.pendingDeleteId != null -> mutableState.update { it.copy(pendingDeleteId = null) }
                else -> viewModelScope.launch { effectChannel.send(CycleTrackingEffect.NavigateBack) }
            }
        }
    }

    private fun observeHistory() {
        historyJob?.cancel()
        historyJob = viewModelScope.launch {
            mutableState.update { it.copy(isLoading = true, loadFailed = false) }
            try {
                repository.observePeriods().collect { records ->
                    mutableState.update {
                        it.copy(
                            history = records.sortedByDescending(PeriodRecord::startDate),
                            insights = estimator.estimate(records, today()).toUiState(),
                            isLoading = false,
                            loadFailed = false,
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableState.update { it.copy(isLoading = false, loadFailed = true) }
            }
        }
    }

    private fun edit(id: Long, finish: Boolean) {
        state.value.history.find { it.id == id }?.let {
            setEditor(PeriodEditorUiState(it.id, it.startDate, if (finish) today() else it.endDate))
        }
    }

    private fun save() {
        val editor = state.value.editor ?: return
        val candidate = PeriodRecord(editor.recordId, editor.startDate, editor.endDate)
        val validation = PeriodRecordValidator(today).validate(candidate, state.value.history)
        if (validation is PeriodValidationResult.Invalid) {
            setEditor(editor.copy(validationError = validation.error))
            return
        }
        mutableState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                repository.save(candidate)
                setEditor(null)
                effectChannel.send(CycleTrackingEffect.PeriodSaved)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (invalid: InvalidPeriodRecordException) {
                setEditor(editor.copy(validationError = invalid.validationError))
            } catch (_: Exception) {
                setEditor(editor.copy(saveFailed = true))
            } finally {
                mutableState.update { it.copy(isSaving = false) }
            }
        }
    }

    private fun delete() {
        val id = state.value.pendingDeleteId ?: return
        mutableState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                repository.delete(id)
                mutableState.update { it.copy(pendingDeleteId = null) }
                effectChannel.send(CycleTrackingEffect.PeriodDeleted)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                effectChannel.send(CycleTrackingEffect.OperationFailed)
            } finally {
                mutableState.update { it.copy(isSaving = false) }
            }
        }
    }

    private fun setEditor(editor: PeriodEditorUiState?) {
        savedStateHandle["editor.start"] = editor?.startDate?.toString()
        savedStateHandle["editor.end"] = editor?.endDate?.toString()
        savedStateHandle["editor.id"] = editor?.recordId
        savedStateHandle["editor.error"] = editor?.validationError?.name
        savedStateHandle["editor.saveFailed"] = editor?.saveFailed
        mutableState.update { it.copy(editor = editor) }
    }

    private fun restoreEditor(): PeriodEditorUiState? {
        val start = savedStateHandle.get<String>("editor.start") ?: return null
        return PeriodEditorUiState(
            recordId = savedStateHandle["editor.id"] ?: 0L,
            startDate = LocalDate.parse(start),
            endDate = savedStateHandle.get<String>("editor.end")?.let(LocalDate::parse),
            validationError = savedStateHandle.get<String>("editor.error")?.let(PeriodValidationError::valueOf),
            saveFailed = savedStateHandle["editor.saveFailed"] ?: false,
        )
    }
}
