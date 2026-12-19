package com.ca.periodtracker.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ca.domain.model.CurrentCycle
import com.ca.domain.model.Period
import com.ca.domain.repository.CalendarRepository
import com.ca.domain.repository.InvalidPeriodRecordException
import com.ca.domain.repository.PeriodRecordNotFoundException
import com.ca.domain.repository.SettingsRepository
import com.ca.periodtracker.core.domain.CurrentDateSource
import com.ca.periodtracker.core.domain.PeriodRecordValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

internal data class SelectedCalendarCycle(val date: LocalDate, val cycle: CurrentCycle)

class CalendarViewModel(
    private val calendarRepository: CalendarRepository,
    private val settings: SettingsRepository,
    private val dateSource: CurrentDateSource,
) : ViewModel() {

    private val _state = MutableStateFlow(CalendarViewState(currentDate = dateSource.today.value))
    val state: StateFlow<CalendarViewState> = _state
        .onStart { loadData() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = _state.value,
        )

    private val _effect = Channel<CalendarEffect>(Channel.BUFFERED)
    internal val effect = _effect.receiveAsFlow()

    private val validator = PeriodRecordValidator { dateSource.today.value }

    private fun loadData() {

    }

    fun onEvent(event: CalendarEvent) {
        when (event) {
            is CalendarEvent.NextMonth -> {
                _state.update { state ->
                    state.copy(selectedMonth = state.selectedMonth.plusMonths(1))
                }
            }
            is CalendarEvent.PrevMonth -> {
                _state.update { state ->
                    state.copy(selectedMonth = state.selectedMonth.minusMonths(1))
                }
            }
            is CalendarEvent.SelectDate -> {
                if (state.value.selectedDate == event.date) {
                    setEffect(CalendarEffect.ShowPeriodEdit)
                } else {
                    _state.update { state ->
                        state.copy(selectedDate = event.date)
                    }
                }

            }
            CalendarEvent.StartPeriod -> recordPeriod(ending = false)
            CalendarEvent.EndPeriod -> recordPeriod(ending = true)
            is CalendarEvent.EditPeriod -> {
                _effect.trySend(CalendarEffect.ShowPeriodEdit)
            }
            is CalendarEvent.RemovePeriod -> removePeriod(event.id)
            is CalendarEvent.SavePeriodDays -> savePeriodDays()
            is CalendarEvent.EditPeriodDate -> openPeriodDateEditor(event.field)
        }
    }

    private fun setEffect(effect: CalendarEffect) {
        _effect.trySend(effect)
    }

    private fun recordPeriod(ending: Boolean) {

    }

    private fun removePeriod(id: Long) {

    }

    private fun openPeriodDateEditor(field: CalendarPeriodDateField) {
        _state.update { state ->
            val edit = state.periodEdit ?: return@update state
            if (edit.daysEditor?.deselectedDays?.isNotEmpty() == true) return@update state
            val date = when (field) {
                CalendarPeriodDateField.Start -> edit.period.startDate
                CalendarPeriodDateField.End -> edit.period.endDate ?: state.selectedDate ?: edit.period.startDate
            }
            state.copy(periodEdit = edit.copy(dateEditor = CalendarPeriodDateEditState(field, date)))
        }
    }

    private fun savePeriodDays() {
        val edit = _state.value.periodEdit ?: return
        val editor = edit.daysEditor ?: return
        if (edit.dateEditor != null || editor.deselectedDays.isEmpty()) return
        val range = editor.selectedRange ?: return

        updatePeriodDaysEditor { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            val error = savePeriodUpdate(edit.period.id) { period ->
                if (period != edit.period) throw PeriodRecordNotFoundException(period.id)
                period.copy(
                    startDate = range.start,
                    endDate = range.endInclusive.takeUnless {
                        period.isOngoing && it == editor.recordedDays.endInclusive
                    },
                )
            }
            if (error == null) {
                _state.update { it.copy(periodEdit = null) }
            } else {
                updatePeriodDaysEditor { it.copy(isSaving = false, error = error) }
            }
        }
    }

    private fun updatePeriodDaysEditor(
        transform: (CalendarPeriodDaysEditState) -> CalendarPeriodDaysEditState,
    ) {
        _state.update { state ->
            val edit = state.periodEdit ?: return@update state
            val editor = edit.daysEditor ?: return@update state
            if (edit.dateEditor != null) return@update state
            state.copy(periodEdit = edit.copy(daysEditor = transform(editor)))
        }
    }

    private fun savePeriodDate(date: LocalDate) {
        val edit = _state.value.periodEdit ?: return
        val editor = edit.dateEditor ?: return

        updatePeriodDateEditor { it.copy(date = date, isSaving = true, error = null) }
        viewModelScope.launch {
            val error = savePeriodUpdate(edit.period.id) { period ->
                when (editor.field) {
                    CalendarPeriodDateField.Start -> period.copy(startDate = date)
                    CalendarPeriodDateField.End -> period.copy(endDate = date)
                }
            }

            if (error == null) {
                _state.update { it.copy(periodEdit = null) }
            } else {
                updatePeriodDateEditor { current ->
                    current.copy(
                        isSaving = false,
                        error = error.takeUnless { it is CalendarPeriodEditError.InvalidDate && current.date != date },
                    )
                }
            }
        }
    }

    private suspend fun savePeriodUpdate(
        id: Long,
        update: (Period) -> Period,
    ): CalendarPeriodEditError? = savePeriod {
        val period = calendarRepository.getPeriods().firstOrNull { it.id == id }
            ?: throw PeriodRecordNotFoundException(id)
        update(period)
    }

    private suspend fun savePeriod(candidate: suspend () -> Period): CalendarPeriodEditError? = try {
        calendarRepository.save(candidate())
        null
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (invalid: InvalidPeriodRecordException) {
        CalendarPeriodEditError.InvalidDate(invalid.validationError)
    } catch (_: PeriodRecordNotFoundException) {
        CalendarPeriodEditError.RecordUnavailable
    } catch (_: Exception) {
        CalendarPeriodEditError.SaveFailed
    }

    private fun updatePeriodDateEditor(
        transform: (CalendarPeriodDateEditState) -> CalendarPeriodDateEditState?,
    ) {
        _state.update { state ->
            val edit = state.periodEdit ?: return@update state
            val editor = edit.dateEditor ?: return@update state
            state.copy(periodEdit = edit.copy(dateEditor = transform(editor)))
        }
    }
}
