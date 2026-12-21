package com.ca.periodtracker.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ca.domain.repository.CalendarRepository
import com.ca.domain.repository.SettingsRepository
import com.ca.utils.CurrentDateSource
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch


class CalendarViewModel(
    private val calendarRepository: CalendarRepository,
    private val settings: SettingsRepository,
    private val dateSource: CurrentDateSource,
) : ViewModel() {

    private val _state = MutableStateFlow(CalendarViewState(currentDate = dateSource.today.value))
    val state = _state.asStateFlow()

    private val _effect = Channel<CalendarEffect>(Channel.BUFFERED)
    internal val effect = _effect.receiveAsFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            combine(
                calendarRepository.calendarDays(),
                calendarRepository.observePeriods(),
                dateSource.today,
                ::Triple,
            ).collect { (calendarDays, periods, today) ->
                _state.update { state ->
                    state.copy(
                        currentDate = today,
                        calendarDays = calendarDays,
                        selectedDayInfo = calendarDays.firstOrNull { it.date == state.selectedDate },
                        periods = periods,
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
                    _effect.trySend(CalendarEffect.ShowPeriodEdit(event.date))
                } else {
                    _state.update { state ->
                        state.copy(
                            selectedDate = event.date,
                            selectedDayInfo = state.calendarDays.firstOrNull { it.date == event.date },
                        )
                    }
                }
            }
        }
    }
}
