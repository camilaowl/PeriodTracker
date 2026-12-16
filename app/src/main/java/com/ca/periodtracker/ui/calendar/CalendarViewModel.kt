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
    private val calendarRepository: CalendarRepository,
    private val settings: SettingsRepository,
    private val dateSource: CurrentDateSource,
    private val saved: SavedStateHandle
) : ViewModel() {
    private val mutableState = MutableStateFlow(CalendarUiState(currentDate = dateSource.today.value))
    val state = mutableState
        .onStart { loadData() }
        .stateIn(viewModelScope, SharingStarted.Lazily, CalendarUiState())

    private val validator = PeriodRecordValidator { dateSource.today.value }

    private fun loadData() {
        viewModelScope.launch {

        }
    }

    fun onEvent(event: CalendarEvent) {
        when (event) {
            is CalendarEvent.ChangeMonth -> {}
            CalendarEvent.Today -> {}
            is CalendarEvent.SelectDate -> {}
            CalendarEvent.StartPeriod -> {}
            CalendarEvent.EndPeriod -> {}
            is CalendarEvent.EditPeriod -> {}
        }
    }
}
