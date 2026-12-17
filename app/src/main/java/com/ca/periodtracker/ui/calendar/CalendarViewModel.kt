package com.ca.periodtracker.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ca.domain.repository.CalendarRepository
import com.ca.domain.repository.SettingsRepository
import com.ca.periodtracker.core.domain.CurrentDateSource
import com.ca.periodtracker.core.domain.PeriodRecordValidator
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
            is CalendarEvent.EditPeriod -> {}
        }
    }
}
