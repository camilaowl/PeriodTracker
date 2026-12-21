package com.ca.periodtracker.ui.calendar.periodeditbottomdialog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ca.domain.error.CalendarPeriodEditError
import com.ca.domain.model.Period
import com.ca.domain.repository.CalendarRepository
import com.ca.domain.repository.InvalidPeriodRecordException
import com.ca.domain.repository.PeriodRecordNotFoundException
import com.ca.periodtracker.ui.calendar.CalendarPeriodDaysEditState
import com.ca.periodtracker.ui.calendar.CalendarPeriodEditState
import com.ca.periodtracker.ui.calendar.recordedDays
import com.ca.utils.CurrentDateSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

internal class BottomDialogViewModel(
    private val calendarRepository: CalendarRepository,
    private val dateSource: CurrentDateSource,
    initialState: BottomDialogViewState,
) : ViewModel() {
    private data class Input(
        val periodEdit: CalendarPeriodEditState? = null,
        val isSaving: Boolean = false,
        val error: CalendarPeriodEditError? = null,
    )

    private val input = MutableStateFlow(Input())
    private val dismiss = Channel<Unit>(Channel.BUFFERED)
    val dismissRequests = dismiss.receiveAsFlow()

    val state = combine(
        calendarRepository.observePeriods(),
        dateSource.today,
        input,
    ) { periods, today, input ->
        initialState.copy(
            currentDate = today,
            periods = periods,
            periodEdit = input.periodEdit,
            isSaving = input.isSaving,
            error = input.error,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialState)

    fun onEvent(event: BottomDialogEvent) {
        if (input.value.isSaving) return

        when (event) {
            is BottomDialogEvent.ChangePeriodDates -> editPeriodDays(event.period)
            is BottomDialogEvent.ToggleDay -> toggleDay(event.date)
            BottomDialogEvent.SaveDates -> saveDates()
            BottomDialogEvent.CancelEdit -> input.value = Input()
            BottomDialogEvent.StartPeriod -> recordPeriod()
            is BottomDialogEvent.EndPeriod -> recordPeriod(event.periodId)
            is BottomDialogEvent.RemovePeriod -> removePeriod(event.periodId)
            BottomDialogEvent.Dismiss -> dismiss.trySend(Unit)
        }
    }

    private fun editPeriodDays(period: Period) {
        val current = state.value
        if (period != current.selectedPeriod) return

        input.value = Input(
            periodEdit = CalendarPeriodEditState(
                period = period,
                daysEditor = CalendarPeriodDaysEditState(period.recordedDays(current.currentDate)),
            ),
        )
    }

    private fun toggleDay(date: LocalDate) {
        val edit = input.value.periodEdit ?: return
        val editor = edit.daysEditor
        if (!state.value.canSelectDay(date, edit.period.id)) return

        val updated = when {
            date in editor.deselectedDays -> editor.copy(deselectedDays = editor.deselectedDays - date)
            date in editor.recordedDays -> editor.copy(deselectedDays = editor.deselectedDays + date)
            date in editor.addedDays -> editor.copy(addedDays = editor.addedDays - date)
            else -> editor.copy(addedDays = editor.addedDays + date)
        }
        input.update { it.copy(periodEdit = edit.copy(daysEditor = updated), error = null) }
    }

    private fun saveDates() {
        val edit = input.value.periodEdit ?: return
        val editor = edit.daysEditor
        val range = editor.selectedRange ?: return
        if (!editor.hasChanges) return

        savePeriod {
            val period = getPeriod(edit.period.id)
            if (period != edit.period) throw PeriodRecordNotFoundException(period.id)
            period.copy(
                startDate = range.start,
                endDate = range.endInclusive.takeUnless {
                    period.isOngoing && !it.isBefore(editor.recordedDays.endInclusive)
                },
            )
        }
    }

    private fun recordPeriod(periodId: Long? = null) {
        val current = state.value
        val date = current.selectedDate
        val period = current.selectedPeriod
        if (date.isAfter(dateSource.today.value)) return
        if (period?.id != periodId || period?.isOngoing == false) return

        savePeriod {
            if (periodId == null) {
                Period(startDate = date)
            } else {
                val ongoing = getPeriod(periodId)
                if (!ongoing.isOngoing) throw PeriodRecordNotFoundException(periodId)
                ongoing.copy(endDate = date)
            }
        }
    }

    private fun removePeriod(periodId: Long) {
        if (state.value.selectedPeriod?.id != periodId) return

        runPeriodAction {
            try {
                calendarRepository.delete(periodId)
                null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: PeriodRecordNotFoundException) {
                null
            } catch (_: Exception) {
                CalendarPeriodEditError.RemoveFailed
            }
        }
    }

    private suspend fun getPeriod(id: Long): Period =
        calendarRepository.getPeriods().firstOrNull { it.id == id }
            ?: throw PeriodRecordNotFoundException(id)

    private fun savePeriod(candidate: suspend () -> Period) {
        runPeriodAction {
            try {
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
        }
    }

    private fun runPeriodAction(action: suspend () -> CalendarPeriodEditError?) {
        input.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            val error = action()
            if (error == null) {
                dismiss.trySend(Unit)
            } else {
                input.update { it.copy(isSaving = false, error = error) }
            }
        }
    }
}
