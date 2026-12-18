package com.ca.periodtracker.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ca.domain.model.CurrentCycle
import com.ca.domain.model.CyclePhase
import com.ca.domain.model.Period
import com.ca.domain.repository.CalendarRepository
import com.ca.domain.repository.InvalidPeriodRecordException
import com.ca.domain.repository.PeriodRecordNotFoundException
import com.ca.domain.repository.SettingsRepository
import com.ca.domain.utils.CycleCalculator
import com.ca.periodtracker.core.domain.CurrentDateSource
import com.ca.periodtracker.core.domain.PeriodRecordValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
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
    init {
        dateSource.refresh()
    }

    private val mutableState = MutableStateFlow(CalendarUiState(currentDate = dateSource.today.value))
    private val effectChannel = Channel<CalendarEffect>(Channel.CONFLATED)
    internal val effects = effectChannel.receiveAsFlow()

    private val validator = PeriodRecordValidator { dateSource.today.value }
    private val calculator = CycleCalculator()

    internal val selectedCycle = combine(
        mutableState.map { it.selectedDate }.distinctUntilChanged(),
        dateSource.today,
        calendarRepository.observePeriods(),
        settings.userPreferencies(),
    ) { date, today, periods, preferences ->
        if (date == null) return@combine null
        val cycle = calculator.calculate(periods, preferences, date).currentCycle ?: return@combine null
        val cycleOnDate = if (date.isAfter(today) && cycle.period.isOngoing) {
            cycle.copy(phase = CyclePhase.UNKNOWN)
        } else {
            cycle
        }
        SelectedCalendarCycle(date, cycleOnDate)
    }
        .map { Result.success(it) }
        .catch { emit(Result.failure(it)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue = null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<CalendarUiState> = mutableState
        .map { it.selectedMonth }
        .distinctUntilChanged()
        .flatMapLatest { month ->
            val monthDays = calendarRepository.calendarDaysForRange(month.atDay(1), month.atEndOfMonth())
                .map { Result.success(it) }
                .onStart { emit(Result.success(emptyList())) }
                .catch { emit(Result.failure(it)) }

            combine(dateSource.today, mutableState, monthDays) { today, uiState, days ->
                uiState.copy(
                    currentDate = today,
                    selectedMonth = month,
                    calendarDays = days.getOrDefault(emptyList()),
                    calendarDaysFailed = days.isFailure,
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = mutableState.value,
        )

    fun onEvent(event: CalendarEvent) {
        val current = mutableState.value
        if (current.isRemovingPeriod || current.isRecordingPeriod) return
        val edit = current.periodEdit
        if (edit?.daysEditor?.isSaving == true) return
        if (edit?.dateEditor?.isSaving == true &&
            event !is CalendarEvent.ChangePeriodEditDate
        ) return

        when (event) {
            is CalendarEvent.ChangeMonth -> {
                mutableState.update { state ->
                    val month = state.selectedMonth.plusMonths(event.offset)
                    state.copy(
                        selectedMonth = month,
                        isDayDetailsOpen = state.isDayDetailsOpen && month == state.selectedMonth,
                    )
                }
            }
            is CalendarEvent.SelectDate -> {
                mutableState.update { state ->
                    if (state.selectedDate == event.date) {
                        state.copy(
                            isDayDetailsOpen = true,
                            periodEdit = null,
                            removePeriodFailed = false,
                            recordPeriodError = null,
                        )
                    } else {
                        state.copy(selectedDate = event.date, isDayDetailsOpen = false)
                    }
                }
            }
            CalendarEvent.DismissDayDetails -> mutableState.update { it.copy(isDayDetailsOpen = false) }
            CalendarEvent.StartPeriod -> recordPeriod(ending = false)
            CalendarEvent.EndPeriod -> recordPeriod(ending = true)
            is CalendarEvent.EditPeriod -> {
                val period = state.value.selectedPeriod?.takeIf { it.id == event.id } ?: return
                val lastRecordedDay = period.endDate ?: dateSource.today.value
                val days = CalendarPeriodDaysEditState(period.startDate..lastRecordedDay)
                mutableState.update { it.copy(periodEdit = CalendarPeriodEditState(period, daysEditor = days)) }
                effectChannel.trySend(CalendarEffect.ShowPeriodEdit(period.id))
            }
            is CalendarEvent.RemovePeriod -> removePeriod(event.id)
            is CalendarEvent.TogglePeriodDay -> updatePeriodDaysEditor { editor ->
                val date = event.date
                if (date !in editor.recordedDays) return@updatePeriodDaysEditor editor
                val deselectedDays = if (date in editor.deselectedDays) {
                    editor.deselectedDays - date
                } else {
                    editor.deselectedDays + date
                }
                editor.copy(deselectedDays = deselectedDays, error = null)
            }
            CalendarEvent.SavePeriodDays -> savePeriodDays()
            is CalendarEvent.EditPeriodDate -> openPeriodDateEditor(event.field)
            is CalendarEvent.ChangePeriodEditDate -> updatePeriodDateEditor { editor ->
                if (editor.date == event.date) editor else editor.copy(date = event.date, error = null)
            }
            is CalendarEvent.SavePeriodEditDate -> savePeriodDate(event.date)
            CalendarEvent.CancelPeriodEditDate -> updatePeriodDateEditor { null }
            CalendarEvent.DismissPeriodEdit -> mutableState.update { it.copy(periodEdit = null) }
        }
    }

    private fun recordPeriod(ending: Boolean) {
        val day = state.value.selectedDay ?: return
        val date = day.date
        val period = day.actualPeriod
        if (date != mutableState.value.selectedDate || date.isAfter(dateSource.today.value)) return
        if (ending && period?.isOngoing != true || !ending && period != null) return

        mutableState.update {
            it.copy(isRecordingPeriod = true, recordPeriodError = null, removePeriodFailed = false)
        }
        viewModelScope.launch {
            val error = if (period == null) {
                savePeriod { Period(startDate = date) }
            } else {
                savePeriodUpdate(period.id) { current ->
                    if (!current.isOngoing) throw PeriodRecordNotFoundException(current.id)
                    current.copy(endDate = date)
                }
            }

            mutableState.update {
                it.copy(
                    isRecordingPeriod = false,
                    recordPeriodError = error,
                    isDayDetailsOpen = it.isDayDetailsOpen && error != null,
                )
            }
        }
    }

    private fun removePeriod(id: Long) {
        val selection = state.value
        val date = selection.selectedDate ?: return
        if (selection.selectedPeriod?.id != id || date != mutableState.value.selectedDate) return

        mutableState.update {
            it.copy(isRemovingPeriod = true, removePeriodFailed = false, recordPeriodError = null)
        }
        viewModelScope.launch {
            val removed = try {
                calendarRepository.delete(id)
                true
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: PeriodRecordNotFoundException) {
                true
            } catch (_: Exception) {
                false
            }

            mutableState.update {
                it.copy(
                    isRemovingPeriod = false,
                    removePeriodFailed = !removed,
                    isDayDetailsOpen = it.isDayDetailsOpen && !removed,
                )
            }
        }
    }

    private fun openPeriodDateEditor(field: CalendarPeriodDateField) {
        mutableState.update { state ->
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
        val edit = mutableState.value.periodEdit ?: return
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
                mutableState.update { it.copy(periodEdit = null) }
            } else {
                updatePeriodDaysEditor { it.copy(isSaving = false, error = error) }
            }
        }
    }

    private fun updatePeriodDaysEditor(
        transform: (CalendarPeriodDaysEditState) -> CalendarPeriodDaysEditState,
    ) {
        mutableState.update { state ->
            val edit = state.periodEdit ?: return@update state
            val editor = edit.daysEditor ?: return@update state
            if (edit.dateEditor != null) return@update state
            state.copy(periodEdit = edit.copy(daysEditor = transform(editor)))
        }
    }

    private fun savePeriodDate(date: LocalDate) {
        val edit = mutableState.value.periodEdit ?: return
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
                mutableState.update { it.copy(periodEdit = null) }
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
        mutableState.update { state ->
            val edit = state.periodEdit ?: return@update state
            val editor = edit.dateEditor ?: return@update state
            state.copy(periodEdit = edit.copy(dateEditor = transform(editor)))
        }
    }
}
