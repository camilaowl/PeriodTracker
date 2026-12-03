package com.ca.periodtracker.feature.settings.presentation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ca.periodtracker.R
import com.ca.periodtracker.ui.designsystem.components.ControlCard
import com.ca.periodtracker.ui.designsystem.components.NumberStepper
import com.ca.periodtracker.ui.designsystem.components.ScreenColumn
import com.ca.periodtracker.ui.designsystem.theme.PeriodTrackerTheme
import com.ca.periodtracker.ui.designsystem.theme.Theme
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingsScreen() {
    val viewModel: SettingsViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    SettingsContent(state, viewModel::onEvent)
}

@Composable
fun SettingsContent(state: SettingsUiState, onEvent: (SettingsEvent) -> Unit) {
    ScreenColumn(
        title = stringResource(R.string.tab_settings),
        horizontalPadding = Theme.spacing.medium,
        modifier = Modifier.background(Theme.colors.surface),
        titleStyle = Theme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
        titleColor = Theme.colors.onSurface,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DurationCard(
                title = R.string.setting_period_duration,
                description = R.string.setting_period_duration_description,
                icon = R.drawable.ic_droplet,
                value = state.userPreferencies.averageMenstruationDuration,
                onValueChange = { onEvent(SettingsEvent.UpdateMenstruationDuration(it)) },
            )
            DurationCard(
                title = R.string.setting_cycle_length,
                description = R.string.setting_cycle_length_description,
                icon = R.drawable.ic_cycle,
                value = state.userPreferencies.averageCycleDuration,
                onValueChange = { onEvent(SettingsEvent.UpdateCycleDuration(it)) },
            )
            DurationCard(
                title = R.string.setting_luteal_phase,
                description = R.string.setting_luteal_phase_description,
                icon = R.drawable.ic_calendar_outline,
                value = state.userPreferencies.averageLutealPhase,
                onValueChange = { onEvent(SettingsEvent.UpdateLutealPhaseDuration(it)) },
            )
        }
    }
}

@Composable
private fun DurationCard(
    @StringRes title: Int,
    @StringRes description: Int,
    @DrawableRes icon: Int,
    value: Int,
    onValueChange: (Int) -> Unit,
) {
    val label = stringResource(title)
    ControlCard(
        title = label,
        description = stringResource(description),
        icon = painterResource(icon),
    ) {
        NumberStepper(
            valueText = value.toString(),
            decreaseLabel = stringResource(R.string.setting_decrease, label),
            increaseLabel = stringResource(R.string.setting_increase, label),
            decreaseEnabled = value > 1,
            increaseEnabled = value < 30,
            onDecrease = { onValueChange(value - 1) },
            onIncrease = { onValueChange(value + 1) },
        )
    }
}

@Preview(name = "Settings", widthDp = 390, heightDp = 620)
@Composable
private fun SettingsScreenPreview() {
    PeriodTrackerTheme {
        SettingsContent(
            state = SettingsUiState(),
            onEvent = {},
        )
    }
}
