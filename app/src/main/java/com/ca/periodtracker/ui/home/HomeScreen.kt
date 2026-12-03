package com.ca.periodtracker.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ca.periodtracker.R
import com.ca.periodtracker.core.domain.CycleStatus
import com.ca.periodtracker.ui.designsystem.components.DateSelectionSheet
import com.ca.periodtracker.ui.designsystem.components.LoadingOrError
import com.ca.periodtracker.ui.designsystem.components.Notice
import com.ca.periodtracker.ui.designsystem.components.ScreenColumn
import com.ca.periodtracker.ui.designsystem.components.countText
import com.ca.periodtracker.ui.designsystem.components.formatDate
import com.ca.periodtracker.ui.designsystem.components.resourceId
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen() {
    val viewModel: HomeViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    BackHandler(state.input != null) { viewModel.onEvent(HomeEvent.Dismiss) }
    HomeContent(state, viewModel::onEvent)
}

@Composable
fun HomeContent(state: HomeUiState, onEvent: (HomeEvent) -> Unit) {
    val action = stringResource(if (state.activePeriod == null) R.string.period_started else R.string.period_ended)
    ScreenColumn(stringResource(R.string.tab_home)) {
        Text(
            stringResource(R.string.home_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LoadingOrError(state.loading, state.loadFailed) { onEvent(HomeEvent.Retry) }
        state.notice?.let { Notice(stringResource(it)) }
        if (!state.loading && !state.loadFailed) {
            if (state.cycleDay == null) {
                Notice(stringResource(R.string.first_period_prompt))
            } else {
                val cycleDescription = stringResource(R.string.cycle_day, state.cycleDay)
                Box(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        progress = { state.progress },
                        modifier = Modifier.size(220.dp)
                            .semantics { contentDescription = cycleDescription },
                        strokeWidth = 12.dp
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            stringResource(R.string.current_cycle_day),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            state.cycleDay.toString(),
                            style = MaterialTheme.typography.displayMedium
                        )
                    }
                }
                state.status?.let {
                    Text(
                        stringResource(it.resourceId()),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                if (state.status == CycleStatus.Menstruation) {
                    Text(
                        stringResource(if (state.activePeriod != null) R.string.ongoing_period else R.string.recorded_period),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                state.ongoingDays?.let { Text(countText(R.plurals.ongoing_duration, it)) }
            }
            Button(
                onClick = { onEvent(HomeEvent.OpenAction) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
            ) { Text(action) }
            state.prediction?.let { prediction ->
                val countdown = when {
                    prediction.daysUntilNextPeriod > 0 -> countText(
                        R.plurals.days_until_period,
                        prediction.daysUntilNextPeriod
                    )

                    prediction.daysUntilNextPeriod == 0L -> stringResource(R.string.period_due_today)
                    else -> countText(
                        R.plurals.days_past_prediction,
                        -prediction.daysUntilNextPeriod
                    )
                }
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(countdown, style = MaterialTheme.typography.titleLarge)
                        Text(
                            stringResource(
                                R.string.estimated_next_start,
                                formatDate(prediction.nextPeriod.start)
                            )
                        )
                        if (prediction.isUncertain) Text(
                            stringResource(R.string.predictions_uncertain),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            stringResource(
                                R.string.estimated_ovulation_date,
                                formatDate(prediction.ovulationDate)
                            )
                        )
                        Text(
                            stringResource(
                                R.string.estimated_fertile_dates,
                                formatDate(prediction.fertileWindow.start),
                                formatDate(prediction.fertileWindow.endInclusive)
                            )
                        )
                        Text(
                            stringResource(R.string.calendar_estimate_notice),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
        Text(
            stringResource(R.string.local_only_notice),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    state.input?.let { input ->
        DateSelectionSheet(
            title = action,
            date = input.date,
            today = state.today,
            isSaving = state.saving,
            error = input.error?.let { stringResource(it.resourceId()) }
                ?: state.notice?.takeIf { it == R.string.operation_failed || it == R.string.record_unavailable }
                    ?.let { stringResource(it) },
            onDateChange = { onEvent(HomeEvent.SelectDate(it)) },
            onConfirm = { onEvent(HomeEvent.Confirm) },
            onDismiss = { onEvent(HomeEvent.Dismiss) },
        )
    }
}
