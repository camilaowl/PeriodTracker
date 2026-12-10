package com.ca.periodtracker.ui.home

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ca.domain.model.Period
import com.ca.domain.repository.CalendarRepository
import com.ca.domain.repository.SettingsRepository
import com.ca.domain.usecase.GetTwoWeeksDayInfo
import com.ca.periodtracker.core.domain.CurrentDateSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

class HomeViewModel(
    private val getTwoWeeksDayInfo: GetTwoWeeksDayInfo,
    private val dateSource: CurrentDateSource,
    private val calendarRepository: CalendarRepository,
    private val settingsRepository: SettingsRepository,
    private val saved: SavedStateHandle
) : ViewModel() {
    private val mutableState = MutableStateFlow(HomeUiState())
    val state = mutableState
        .onStart { loadData() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    private fun loadData() {
        viewModelScope.launch {
            combine(
                calendarRepository.currentCycle(),
                getTwoWeeksDayInfo(dateSource.today),
                ::Pair,
            ).collect { (cycle, calendarDays) ->
                mutableState.update { it.copy(currentCycle = cycle, calendarDays = calendarDays) }
            }
            calendarRepository.prediction().collect {
                mutableState.value = mutableState.value.copy(prediction = it)
            }
        }
    }

    fun onEvent(event: HomeEvent) {
        when (event) {
            is HomeEvent.PeriodStarts -> {
                dateSource.refresh()
                val period = Period(startDate = dateSource.today.value)
                viewModelScope.launch {
                    try {
                        calendarRepository.save(period)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (failure: Exception) {
                        Log.w("HomeViewModel", "Could not save period start (${failure.javaClass.simpleName})")
                    }
                }
            }
            is HomeEvent.PeriodEnds -> {
            }
        }
    }
}
