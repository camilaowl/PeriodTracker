package com.ca.periodtracker.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ca.domain.model.Period
import com.ca.domain.repository.CalendarRepository
import com.ca.domain.repository.InvalidPeriodRecordException
import com.ca.domain.repository.PeriodRecordNotFoundException
import com.ca.domain.repository.SettingsRepository
import com.ca.utils.CurrentDateSource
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
        viewModelScope.launch {
            calendarRepository.calendarDays().collect { calendarDays ->
                _state.update { state ->
                    state.copy(
                        calendarDays = calendarDays,
                        selectedDayInfo = calendarDays.firstOrNull { it.date == state.selectedDate },
                    )
                }
            }
        }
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
                if (_state.value.selectedDate == event.date) {
                    setEffect(CalendarEffect.ShowPeriodEdit)
                } else {
                    _state.update { state ->
                        state.copy(
                            selectedDate = event.date,
                            selectedDayInfo = state.calendarDays.firstOrNull { it.date == event.date },
                        )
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
            is CalendarEvent.EditPeriodDate -> {}
        }
    }

    private fun setEffect(effect: CalendarEffect) {
        _effect.trySend(effect)
    }

    private fun recordPeriod(ending: Boolean) {

    }

    private fun removePeriod(id: Long) {

    }

    private fun savePeriodDays() {

    }

    private fun savePeriodDate(date: LocalDate) {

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
}
