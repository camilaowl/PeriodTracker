package com.ca.periodtracker.feature.settings.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ca.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: SettingsRepository,
    private val saved: SavedStateHandle
) : ViewModel() {
    private val mutableState = MutableStateFlow(SettingsUiState())
    val state = mutableState
        .onStart {
            viewModelScope.launch {
                repository.userPreferencies().collect { userPreferencies ->
                    mutableState.update { it.copy(userPreferencies = userPreferencies) }
                }
            }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            SettingsUiState()
        )


    fun onEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.UpdateMenstruationDuration -> viewModelScope.launch {
                repository.updateMenstruationDuration(event.days)
            }
            is SettingsEvent.UpdateCycleDuration -> viewModelScope.launch {
                repository.updateCycleDuration(event.days)
            }
            is SettingsEvent.UpdateLutealPhaseDuration -> viewModelScope.launch {
                repository.updateLutealPhaseDuration(event.days)
            }
        }
    }
}
