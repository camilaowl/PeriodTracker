package com.ca.periodtracker.feature.calendar.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ca.periodtracker.R
import com.ca.periodtracker.core.domain.*
import com.ca.periodtracker.core.model.PeriodRecord
import com.ca.periodtracker.core.navigation.CalendarEditRequest
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class PeriodEditorState(
    val periodId: Long = 0,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val error: PeriodValidationError? = null,
)

data class CalendarUiState(
    val history: List<PeriodRecord> = emptyList(),
    val today: LocalDate = LocalDate.now(),
    val month: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val prediction: CyclePrediction? = null,
    val detailsOpen: Boolean = false,
    val editor: PeriodEditorState? = null,
    val pickingStart: Boolean? = null,
    val pickerDate: LocalDate? = null,
    val pendingDelete: Long? = null,
    val handledRequest: Long? = null,
    val loading: Boolean = true,
    val loadFailed: Boolean = false,
    val saving: Boolean = false,
    val notice: Int? = null,
)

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

class CalendarViewModel(
    private val periods: PeriodRepository,
    private val settings: SettingsRepository,
    private val dateSource: CurrentDateSource,
    private val saved: SavedStateHandle,
    private val calculator: CycleCalculator = CycleCalculator(),
) : ViewModel() {
    private val mutableState = MutableStateFlow(CalendarUiState(
        today = dateSource.today.value,
        month = saved.get<String>("calendar.month")?.let(YearMonth::parse) ?: YearMonth.from(dateSource.today.value),
        selectedDate = saved.get<String>("calendar.selected")?.let(LocalDate::parse) ?: dateSource.today.value,
        detailsOpen = saved["calendar.details"] ?: false,
        editor = restoreEditor(), pendingDelete = saved["calendar.delete"],
        pickingStart = saved["calendar.picking"], pickerDate = saved.get<String>("calendar.pickerDate")?.let(LocalDate::parse),
    ))
    val state = mutableState.asStateFlow()
    private var job: Job? = null
    init { observe() }

    private fun observe() {
        job?.cancel()
        mutableState.update { it.copy(loading = true, loadFailed = false) }
        job = viewModelScope.launch {
            combine(periods.observePeriods(), settings.observeSettings(), dateSource.today) { records, configuration, today ->
                Triple(records, calculator.predict(records, configuration, today), today)
            }.catch { mutableState.update { it.copy(loading = false, loadFailed = true) } }
                .collect { (records, prediction, today) ->
                    mutableState.update { it.copy(history = records, prediction = prediction, today = today, loading = false, loadFailed = false) }
                    processPendingRequest()
                }
        }
    }

    fun onEvent(event: CalendarEvent) {
        if (event is CalendarEvent.OpenRequestedPeriod) { requestEdit(event.request); return }
        if (state.value.saving) return
        when (event) {
            is CalendarEvent.ChangeMonth -> setMonth(state.value.month.plusMonths(event.offset))
            CalendarEvent.Today -> select(state.value.today, showDetails = false)
            is CalendarEvent.SelectDate -> select(event.date, showDetails = true)
            CalendarEvent.StartPeriod -> if (!state.value.selectedDate.isAfter(state.value.today)) {
                val active = state.value.history.firstOrNull(PeriodRecord::isOngoing)
                if (active != null) {
                    setEditor(PeriodEditorState(active.id, active.startDate, active.endDate))
                    mutableState.update { it.copy(notice = R.string.resolve_active_period) }
                } else setEditor(PeriodEditorState(startDate = state.value.selectedDate))
            }
            CalendarEvent.EndPeriod -> state.value.history.firstOrNull(PeriodRecord::isOngoing)?.let { active ->
                if (!state.value.selectedDate.isBefore(active.startDate) && !state.value.selectedDate.isAfter(state.value.today)) {
                    setEditor(PeriodEditorState(active.id, active.startDate, state.value.selectedDate))
                }
            }
            is CalendarEvent.EditPeriod -> openExisting(event.id)
            is CalendarEvent.PickField -> state.value.editor?.let { editor ->
                setPicker(event.start, if (event.start) editor.startDate else editor.endDate ?: editor.startDate)
            }
            is CalendarEvent.SelectPickerDate -> setPicker(state.value.pickingStart, event.date)
            CalendarEvent.ConfirmPicker -> {
                val editor = state.value.editor ?: return
                val date = state.value.pickerDate ?: return
                setEditor(if (state.value.pickingStart == true) editor.copy(startDate = date, error = null) else editor.copy(endDate = date, error = null))
                setPicker(null, null)
            }
            is CalendarEvent.SetOngoing -> state.value.editor?.let { setEditor(it.copy(endDate = if (event.ongoing) null else it.startDate, error = null)) }
            CalendarEvent.Save -> save()
            CalendarEvent.Dismiss -> when {
                state.value.pickingStart != null -> setPicker(null, null)
                state.value.pendingDelete != null -> setDelete(null)
                state.value.editor != null -> setEditor(null)
                else -> { saved["calendar.details"] = false; mutableState.update { it.copy(detailsOpen = false) } }
            }
            CalendarEvent.RequestDelete -> state.value.editor?.periodId?.takeIf { it > 0 }?.let(::setDelete)
            CalendarEvent.CancelDelete -> setDelete(null)
            CalendarEvent.ConfirmDelete -> delete()
            CalendarEvent.Retry -> observe()
            is CalendarEvent.OpenRequestedPeriod -> Unit
        }
    }

    private fun requestEdit(request: CalendarEditRequest) {
        if (saved.get<Long>("calendar.lastRequest") == request.token) {
            mutableState.update { it.copy(handledRequest = request.token) }
            return
        }
        saved["calendar.requestPeriod"] = request.periodId
        saved["calendar.requestToken"] = request.token
        if (!state.value.loading && !state.value.loadFailed && !state.value.saving) processPendingRequest()
    }

    private fun processPendingRequest() {
        if (state.value.saving) return
        val id = saved.get<Long>("calendar.requestPeriod") ?: return
        val token = saved.get<Long>("calendar.requestToken") ?: return
        openExisting(id, focus = true)
        saved["calendar.lastRequest"] = token
        saved["calendar.requestPeriod"] = null
        saved["calendar.requestToken"] = null
        mutableState.update { it.copy(handledRequest = token) }
    }

    private fun openExisting(id: Long, focus: Boolean = false) {
        val record = state.value.history.find { it.id == id }
        if (record == null) {
            setEditor(null)
            mutableState.update { it.copy(notice = R.string.record_unavailable) }
            return
        }
        if (focus) select(record.startDate, showDetails = false)
        setEditor(PeriodEditorState(record.id, record.startDate, record.endDate))
    }

    private fun save() {
        val editor = state.value.editor ?: return
        val candidate = PeriodRecord(editor.periodId, editor.startDate, editor.endDate)
        val validation = PeriodRecordValidator { dateSource.today.value }.validate(candidate, state.value.history)
        if (validation is PeriodValidationResult.Invalid) { setEditor(editor.copy(error = validation.error)); return }
        mutableState.update { it.copy(saving = true, notice = null) }
        viewModelScope.launch {
            try {
                val result = periods.save(candidate)
                setEditor(null)
                select(result.startDate, showDetails = false)
                mutableState.update { it.copy(notice = R.string.period_saved) }
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (invalid: InvalidPeriodRecordException) { setEditor(editor.copy(error = invalid.validationError))
            } catch (_: Exception) { mutableState.update { it.copy(notice = R.string.operation_failed) }
            } finally { mutableState.update { it.copy(saving = false) }; processPendingRequest() }
        }
    }

    private fun delete() {
        val id = state.value.pendingDelete ?: return
        mutableState.update { it.copy(saving = true) }
        viewModelScope.launch {
            try {
                periods.delete(id)
                setDelete(null); setEditor(null)
                mutableState.update { it.copy(notice = R.string.period_deleted) }
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (_: Exception) { mutableState.update { it.copy(notice = R.string.operation_failed) }
            } finally { mutableState.update { it.copy(saving = false) }; processPendingRequest() }
        }
    }

    private fun select(date: LocalDate, showDetails: Boolean) {
        saved["calendar.selected"] = date.toString()
        saved["calendar.details"] = showDetails
        setMonth(YearMonth.from(date))
        mutableState.update { it.copy(selectedDate = date, detailsOpen = showDetails, notice = null) }
    }
    private fun setMonth(month: YearMonth) {
        saved["calendar.month"] = month.toString()
        mutableState.update { it.copy(month = month) }
    }
    private fun setEditor(editor: PeriodEditorState?) {
        saved["calendar.editorId"] = editor?.periodId
        saved["calendar.start"] = editor?.startDate?.toString()
        saved["calendar.end"] = editor?.endDate?.toString()
        saved["calendar.error"] = editor?.error?.name
        saved["calendar.details"] = false
        saved["calendar.delete"] = null
        mutableState.update { it.copy(editor = editor, detailsOpen = false, pendingDelete = null, notice = null) }
        if (editor == null) setPicker(null, null)
    }
    private fun setPicker(start: Boolean?, date: LocalDate?) {
        saved["calendar.picking"] = start
        saved["calendar.pickerDate"] = date?.toString()
        mutableState.update { it.copy(pickingStart = start, pickerDate = date) }
    }
    private fun setDelete(id: Long?) {
        saved["calendar.delete"] = id
        mutableState.update { it.copy(pendingDelete = id) }
    }
    private fun restoreEditor(): PeriodEditorState? = saved.get<String>("calendar.start")?.let { start ->
        PeriodEditorState(saved["calendar.editorId"] ?: 0L, LocalDate.parse(start), saved.get<String>("calendar.end")?.let(LocalDate::parse), saved.get<String>("calendar.error")?.let(PeriodValidationError::valueOf))
    }
}
