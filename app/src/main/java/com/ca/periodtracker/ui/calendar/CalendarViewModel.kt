package com.ca.periodtracker.ui.calendar

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ca.domain.model.Period
import com.ca.domain.repository.CalendarRepository
import com.ca.domain.repository.SettingsRepository
import com.ca.domain.utils.CycleCalculator
import com.ca.periodtracker.core.domain.CurrentDateSource
import com.ca.periodtracker.core.domain.PeriodRecordValidator
import com.ca.periodtracker.core.domain.PeriodValidationResult
import com.ca.periodtracker.feature.calendar.presentation.CalendarEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

class CalendarViewModel(
    private val periods: CalendarRepository,
    private val settings: SettingsRepository,
    private val dateSource: CurrentDateSource,
    private val saved: SavedStateHandle,
    private val calculator: CycleCalculator,
) : ViewModel() {
    private val mutableState = MutableStateFlow(restoreState())
    private val validator = PeriodRecordValidator { dateSource.today.value }
    private var hasLoadedData = false
    private var writeInProgress = false

    val state = mutableState
        .onStart { loadData() }
        .stateIn(viewModelScope, SharingStarted.Lazily, mutableState.value)

    private fun loadData() {
        viewModelScope.launch {
            try {
                combine(
                    periods.observePeriods(),
                    settings.userPreferencies(),
                    dateSource.today,
                    ::Triple,
                ).collect { (records, preferences, today) ->
                    val prediction = records.maxByOrNull(Period::startDate)?.let {
                        calculator.predict(it.startDate, preferences)
                    }
                    mutableState.update {
                        it.copy(history = records, prediction = prediction, today = today)
                    }
                    hasLoadedData = true
                    processPendingRequest()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                hasLoadedData = false
                Log.w(TAG, "Could not load calendar data (${failure.javaClass.simpleName})")
            }
        }
    }

    fun onEvent(event: CalendarEvent) {
        if (writeInProgress && event !is CalendarEvent.OpenRequestedPeriod) return

        val current = mutableState.value
        when (event) {
            is CalendarEvent.ChangeMonth -> setMonth(current.month.plusMonths(event.offset))
            CalendarEvent.Today -> select(current.today, showDetails = false)
            is CalendarEvent.SelectDate -> select(event.date, showDetails = true)
            CalendarEvent.StartPeriod -> startPeriod(current)
            CalendarEvent.EndPeriod -> endPeriod(current)
            is CalendarEvent.EditPeriod -> openExisting(event.id)
            is CalendarEvent.OpenRequestedPeriod -> requestEdit(event.periodId)
            is CalendarEvent.PickField -> current.editor?.let { editor ->
                val date = if (event.start) editor.startDate else editor.endDate ?: editor.startDate
                setPicker(PeriodDatePickerState(isPickingStart = event.start, date = date))
            }
            is CalendarEvent.SelectPickerDate -> current.datePicker?.let { picker ->
                setPicker(picker.copy(date = event.date))
            }
            CalendarEvent.ConfirmPicker -> confirmPicker(current)
            is CalendarEvent.SetOngoing -> current.editor?.let { editor ->
                setEditor(editor.copy(endDate = if (event.ongoing) null else editor.startDate))
            }
            CalendarEvent.Save -> save()
            CalendarEvent.Dismiss -> dismiss(current)
            CalendarEvent.RequestDelete -> setDeleteConfirmation(open = true)
            CalendarEvent.CancelDelete -> setDeleteConfirmation(open = false)
            CalendarEvent.ConfirmDelete -> delete()
        }
    }

    private fun startPeriod(current: CalendarUiState) {
        if (!hasLoadedData || current.selectedDate.isAfter(current.today)) return

        val active = current.history.firstOrNull(Period::isOngoing)
        val editor = active?.let { PeriodEditorState(it.id, it.startDate, it.endDate) }
            ?: PeriodEditorState(startDate = current.selectedDate)
        setEditor(editor)
    }

    private fun endPeriod(current: CalendarUiState) {
        if (!hasLoadedData) return

        val active = current.history.firstOrNull(Period::isOngoing) ?: return
        val endDate = current.selectedDate
        if (endDate in active.startDate..current.today) {
            setEditor(PeriodEditorState(active.id, active.startDate, endDate))
        }
    }

    private fun confirmPicker(current: CalendarUiState) {
        val editor = current.editor ?: return
        val picker = current.datePicker ?: return
        val updatedEditor = if (picker.isPickingStart) {
            editor.copy(startDate = picker.date)
        } else {
            editor.copy(endDate = picker.date)
        }
        setEditor(updatedEditor)
        setPicker(null)
    }

    private fun dismiss(current: CalendarUiState) {
        when {
            current.datePicker != null -> setPicker(null)
            current.deleteConfirmationOpen -> setDeleteConfirmation(open = false)
            current.editor != null -> setEditor(null)
            else -> {
                saved["calendar.details"] = false
                mutableState.update { it.copy(detailsOpen = false) }
            }
        }
    }

    private fun requestEdit(periodId: Long) {
        saved["calendar.requestPeriod"] = periodId
        processPendingRequest()
    }

    private fun processPendingRequest() {
        if (!hasLoadedData || writeInProgress) return
        val id = saved.get<Long>("calendar.requestPeriod") ?: return

        openExisting(id, focus = true)
        saved["calendar.requestPeriod"] = null
    }

    private fun openExisting(id: Long, focus: Boolean = false) {
        val record = mutableState.value.history.find { it.id == id }
        if (record == null) {
            setEditor(null)
            return
        }
        if (focus) select(record.startDate, showDetails = false)
        setEditor(PeriodEditorState(record.id, record.startDate, record.endDate))
    }

    private fun save() {
        val editor = mutableState.value.editor ?: return
        val candidate = Period(editor.periodId, editor.startDate, editor.endDate)
        if (validator.validate(candidate, mutableState.value.history) is PeriodValidationResult.Invalid) return

        writePeriod(action = "save period") {
            val result = periods.save(candidate)
            setEditor(null)
            select(result.startDate, showDetails = false)
        }
    }

    private fun delete() {
        val current = mutableState.value
        if (!current.deleteConfirmationOpen) return
        val id = current.editor?.periodId ?: return

        writePeriod(action = "delete period") {
            periods.delete(id)
            setEditor(null)
        }
    }

    private fun writePeriod(action: String, write: suspend () -> Unit) {
        writeInProgress = true
        viewModelScope.launch {
            try {
                write()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Log.w(TAG, "Could not $action (${failure.javaClass.simpleName})")
            } finally {
                writeInProgress = false
                processPendingRequest()
            }
        }
    }

    private fun select(date: LocalDate, showDetails: Boolean) {
        val month = YearMonth.from(date)
        saved["calendar.selected"] = date.toString()
        saved["calendar.details"] = showDetails
        saved["calendar.month"] = month.toString()
        mutableState.update { it.copy(selectedDate = date, detailsOpen = showDetails, month = month) }
    }

    private fun setMonth(month: YearMonth) {
        saved["calendar.month"] = month.toString()
        mutableState.update { it.copy(month = month) }
    }

    private fun setEditor(editor: PeriodEditorState?) {
        saved["calendar.editorId"] = editor?.periodId
        saved["calendar.start"] = editor?.startDate?.toString()
        saved["calendar.end"] = editor?.endDate?.toString()
        saved["calendar.details"] = false
        saved["calendar.delete"] = null
        mutableState.update {
            it.copy(editor = editor, detailsOpen = false, deleteConfirmationOpen = false)
        }
        if (editor == null) setPicker(null)
    }

    private fun setPicker(picker: PeriodDatePickerState?) {
        saved["calendar.picking"] = picker?.isPickingStart
        saved["calendar.pickerDate"] = picker?.date?.toString()
        mutableState.update { it.copy(datePicker = picker) }
    }

    private fun setDeleteConfirmation(open: Boolean) {
        val id = mutableState.value.editor?.periodId?.takeIf { open && it > 0 }
        saved["calendar.delete"] = id
        mutableState.update { it.copy(deleteConfirmationOpen = id != null) }
    }

    private fun restoreState(): CalendarUiState {
        val today = dateSource.today.value
        val editor = restoreEditor()
        return CalendarUiState(
            today = today,
            month = saved.get<String>("calendar.month")?.let(YearMonth::parse)
                ?: YearMonth.from(today),
            selectedDate = saved.get<String>("calendar.selected")?.let(LocalDate::parse) ?: today,
            detailsOpen = saved["calendar.details"] ?: false,
            editor = editor,
            datePicker = restorePicker(),
            deleteConfirmationOpen = editor != null && saved.get<Long>("calendar.delete") == editor.periodId,
        )
    }

    private fun restoreEditor(): PeriodEditorState? {
        val start = saved.get<String>("calendar.start") ?: return null
        return PeriodEditorState(
            periodId = saved["calendar.editorId"] ?: 0L,
            startDate = LocalDate.parse(start),
            endDate = saved.get<String>("calendar.end")?.let(LocalDate::parse),
        )
    }

    private fun restorePicker(): PeriodDatePickerState? {
        val isPickingStart = saved.get<Boolean>("calendar.picking") ?: return null
        val date = saved.get<String>("calendar.pickerDate")?.let(LocalDate::parse) ?: return null
        return PeriodDatePickerState(isPickingStart = isPickingStart, date = date)
    }

    private companion object {
        const val TAG = "CalendarViewModel"
    }
}
