package com.ca.periodtracker.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ca.domain.repository.CalendarRepository
import com.ca.domain.repository.InvalidPeriodRecordException
import com.ca.domain.repository.PeriodRecordNotFoundException
import com.ca.domain.repository.SettingsRepository
import com.ca.periodtracker.core.domain.CurrentDateSource
import com.ca.periodtracker.core.domain.PeriodRecordValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

class CalendarViewModel(
    private val calendarRepository: CalendarRepository,
    private val settings: SettingsRepository,
    private val dateSource: CurrentDateSource,
) : ViewModel() {
    private val mutableState = MutableStateFlow(CalendarUiState(currentDate = dateSource.today.value))

    private val validator = PeriodRecordValidator { dateSource.today.value }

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
        if (mutableState.value.periodEdit?.dateEditor?.isSaving == true &&
            event !is CalendarEvent.ChangePeriodEditDate
        ) return

        when (event) {
            is CalendarEvent.ChangeMonth -> {
                mutableState.update { state ->
                    state.copy(selectedMonth = state.selectedMonth.plusMonths(event.offset))
                }
            }
            CalendarEvent.Today -> {}
            is CalendarEvent.SelectDate -> mutableState.update { it.copy(selectedDate = event.date) }
            CalendarEvent.StartPeriod -> {}
            CalendarEvent.EndPeriod -> {}
            is CalendarEvent.EditPeriod -> {
                val period = state.value.selectedPeriod?.takeIf { it.id == event.id } ?: return
                mutableState.update { it.copy(periodEdit = CalendarPeriodEditState(period)) }
            }
            is CalendarEvent.EditPeriodDate -> openPeriodDateEditor(event.field)
            is CalendarEvent.ChangePeriodEditDate -> updatePeriodDateEditor { editor ->
                if (editor.date == event.date) editor else editor.copy(date = event.date, error = null)
            }
            is CalendarEvent.SavePeriodEditDate -> savePeriodDate(event.date)
            CalendarEvent.CancelPeriodEditDate -> updatePeriodDateEditor { null }
            CalendarEvent.DismissPeriodEdit -> mutableState.update { it.copy(periodEdit = null) }
        }
    }

    private fun openPeriodDateEditor(field: CalendarPeriodDateField) {
        mutableState.update { state ->
            val edit = state.periodEdit ?: return@update state
            val date = when (field) {
                CalendarPeriodDateField.Start -> edit.period.startDate
                CalendarPeriodDateField.End -> edit.period.endDate ?: state.selectedDate ?: edit.period.startDate
            }
            state.copy(periodEdit = edit.copy(dateEditor = CalendarPeriodDateEditState(field, date)))
        }
    }

    private fun savePeriodDate(date: LocalDate) {
        val edit = mutableState.value.periodEdit ?: return
        val editor = edit.dateEditor ?: return

        updatePeriodDateEditor { it.copy(date = date, isSaving = true, error = null) }
        viewModelScope.launch {
            val error = try {
                val period = calendarRepository.getPeriods().firstOrNull { it.id == edit.period.id }
                    ?: throw PeriodRecordNotFoundException(edit.period.id)
                val candidate = when (editor.field) {
                    CalendarPeriodDateField.Start -> period.copy(startDate = date)
                    CalendarPeriodDateField.End -> period.copy(endDate = date)
                }
                calendarRepository.save(candidate)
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
