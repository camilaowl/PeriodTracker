package com.ca.periodtracker.feature.settings.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ca.periodtracker.R
import com.ca.periodtracker.core.domain.*
import com.ca.periodtracker.core.model.SettingParameter
import com.ca.periodtracker.core.model.UserSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class SettingInput(val parameter: SettingParameter, val text: String, val error: SettingsValidationError? = null)
data class SettingsUiState(
    val settings: UserSettings = UserSettings(), val input: SettingInput? = null,
    val loading: Boolean = true, val loadFailed: Boolean = false, val saving: Boolean = false, val notice: Int? = null,
)
sealed interface SettingsEvent {
    data class Edit(val parameter: SettingParameter) : SettingsEvent
    data class ChangeText(val text: String) : SettingsEvent
    data object Apply : SettingsEvent
    data object Dismiss : SettingsEvent
    data object Retry : SettingsEvent
}

class SettingsViewModel(private val repository: SettingsRepository, private val saved: SavedStateHandle) : ViewModel() {
    private val mutableState = MutableStateFlow(SettingsUiState(input = saved.get<String>("settings.parameter")?.let {
        SettingInput(SettingParameter.valueOf(it), saved["settings.text"] ?: "", saved.get<String>("settings.error")?.let(SettingsValidationError::valueOf))
    }))
    val state = mutableState.asStateFlow()
    private var job: Job? = null
    init { observe() }
    private fun observe() {
        job?.cancel()
        mutableState.update { it.copy(loading = true, loadFailed = false) }
        job = viewModelScope.launch {
            repository.observeSettings().catch { mutableState.update { it.copy(loading = false, loadFailed = true) } }
                .collect { value -> mutableState.update { it.copy(settings = value, loading = false, loadFailed = false) } }
        }
    }
    fun onEvent(event: SettingsEvent) {
        if (state.value.saving) return
        when (event) {
            is SettingsEvent.Edit -> if (!state.value.loading && !state.value.loadFailed) {
                mutableState.update { it.copy(notice = null) }
                setInput(SettingInput(event.parameter, state.value.settings.value(event.parameter).toString()))
            }
            is SettingsEvent.ChangeText -> state.value.input?.let { setInput(it.copy(text = event.text, error = null)) }
            SettingsEvent.Apply -> apply()
            SettingsEvent.Dismiss -> setInput(null)
            SettingsEvent.Retry -> observe()
        }
    }
    private fun apply() {
        val input = state.value.input ?: return
        val days = SettingsValidator.parseDays(input.text)
        val error = if (days == null) SettingsValidationError.PositiveWholeNumber else SettingsValidator.validate(state.value.settings.withValue(input.parameter, days))
        if (error != null) { setInput(input.copy(error = error)); return }
        mutableState.update { it.copy(saving = true, notice = null) }
        viewModelScope.launch {
            try {
                repository.update(input.parameter, requireNotNull(days))
                setInput(null)
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (invalid: InvalidSettingsException) { setInput(input.copy(error = invalid.validationError))
            } catch (_: Exception) { mutableState.update { it.copy(notice = R.string.operation_failed) }
            } finally { mutableState.update { it.copy(saving = false) } }
        }
    }
    private fun setInput(input: SettingInput?) {
        saved["settings.parameter"] = input?.parameter?.name
        saved["settings.text"] = input?.text
        saved["settings.error"] = input?.error?.name
        mutableState.update { it.copy(input = input) }
    }
}
