package com.ca.periodtracker.ui.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ca.domain.repository.SettingsRepository
import com.ca.domain.repository.CalendarRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(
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
            calendarRepository.currentCycle().collect {
                mutableState.value = mutableState.value.copy(currentCycle = it)
            }
            calendarRepository.prediction().collect {
                mutableState.value = mutableState.value.copy(prediction = it)
            }
        }
    }

    fun onEvent(event: HomeEvent) {
        when (event) {
            is HomeEvent.PeriodStarts -> {

            }
            is HomeEvent.PeriodEnds -> {
            }
        }
    }
}
