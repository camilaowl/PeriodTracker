package com.ca.periodtracker.feature.settings.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ca.periodtracker.R
import com.ca.periodtracker.core.designsystem.components.*
import com.ca.periodtracker.core.domain.SettingsValidationError
import com.ca.periodtracker.core.model.SettingParameter

@Composable
fun SettingsScreen(factory: ViewModelProvider.Factory) {
    val model: SettingsViewModel = viewModel(factory = factory)
    val state by model.state.collectAsStateWithLifecycle()
    BackHandler(state.input != null) { model.onEvent(SettingsEvent.Dismiss) }
    SettingsContent(state, model::onEvent)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsContent(state: SettingsUiState, onEvent: (SettingsEvent) -> Unit) {
    ScreenColumn(stringResource(R.string.tab_settings)) {
        Text(stringResource(R.string.settings_subtitle), style = MaterialTheme.typography.bodyLarge)
        LoadingOrError(state.loading, state.loadFailed) { onEvent(SettingsEvent.Retry) }
        state.notice?.let { Notice(stringResource(it)) }
        if (!state.loading && !state.loadFailed) SettingParameter.entries.forEach { parameter ->
            Card(onClick = { onEvent(SettingsEvent.Edit(parameter)) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(parameter.resourceId()), style = MaterialTheme.typography.titleMedium)
                    Text(countText(R.plurals.days_value, state.settings.value(parameter).toLong()), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        Text(stringResource(R.string.settings_averages_independent), style = MaterialTheme.typography.bodySmall)
    }
    state.input?.let { input ->
        ModalBottomSheet(onDismissRequest = { onEvent(SettingsEvent.Dismiss) }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            Column(Modifier.fillMaxWidth().imePadding().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(input.parameter.resourceId()), style = MaterialTheme.typography.titleLarge)
                val error = input.error?.let { when (it) {
                    SettingsValidationError.PositiveWholeNumber -> R.string.positive_integer_error
                    SettingsValidationError.PeriodTooLong -> R.string.period_setting_error
                    SettingsValidationError.LutealTooLong -> R.string.luteal_setting_error
                } }
                OutlinedTextField(
                    value = input.text, onValueChange = { onEvent(SettingsEvent.ChangeText(it)) },
                    label = { Text(stringResource(R.string.days_label)) }, singleLine = true, enabled = !state.saving,
                    isError = error != null, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = { if (error != null) Text(stringResource(error)) }, modifier = Modifier.fillMaxWidth(),
                )
                state.notice?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
                Button(enabled = !state.saving, onClick = { onEvent(SettingsEvent.Apply) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.apply)) }
                TextButton(enabled = !state.saving, onClick = { onEvent(SettingsEvent.Dismiss) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.cancel)) }
            }
        }
    }
}

private fun SettingParameter.resourceId(): Int = when (this) {
    SettingParameter.PeriodDuration -> R.string.setting_period_duration
    SettingParameter.CycleLength -> R.string.setting_cycle_length
    SettingParameter.LutealPhase -> R.string.setting_luteal_phase
}
