package com.ca.periodtracker.feature.cycletracking.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.ca.periodtracker.R
import com.ca.periodtracker.core.designsystem.components.InfoCard
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun CycleTrackingContent(state: CycleTrackingUiState, onEvent: (CycleTrackingEvent) -> Unit) {
    Scaffold { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).testTag("tracking-list"),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineLarge) }
            item { Text(stringResource(R.string.local_only_notice)) }
            if (state.isLoading) item { CircularProgressIndicator() }
            if (state.loadFailed) item {
                Text(stringResource(R.string.load_failed))
                TextButton(onClick = { onEvent(CycleTrackingEvent.Retry) }) { Text(stringResource(R.string.retry)) }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onEvent(CycleTrackingEvent.StartToday) },
                        enabled = !state.isLoading && !state.isSaving && state.history.none { it.isOngoing },
                    ) { Text(stringResource(R.string.start_today)) }
                    OutlinedButton(
                        onClick = { onEvent(CycleTrackingEvent.AddPeriod) },
                        enabled = !state.isLoading && !state.isSaving,
                    ) { Text(stringResource(R.string.add_period)) }
                }
            }
            val insight = state.insights
            insight.emptyMessage?.let { message -> item { Text(stringResource(message.resourceId())) } }
            insight.averageCycleDays?.let { average -> item {
                InfoCard(stringResource(R.string.insight_average_cycle),
                    pluralStringResource(R.plurals.insight_average_days, average, average) + " · " +
                        pluralStringResource(R.plurals.insight_sample_count, insight.sampleCount, insight.sampleCount))
            } }
            insight.observedVariation?.let { range -> item {
                Text(stringResource(R.string.insight_observed_range, range.shortestCycleDays, range.longestCycleDays))
            } }
            insight.estimatedNextPeriod?.let { date -> item { InfoCard(stringResource(insight.nextPeriodLabel.resourceId()), formatDate(date)) } }
            insight.estimatedOvulation?.let { date -> item { InfoCard(stringResource(insight.ovulationLabel.resourceId()), formatDate(date)) } }
            insight.possibleFertileWindow?.let { window -> item {
                InfoCard(stringResource(insight.fertileWindowLabel.resourceId()), stringResource(R.string.date_range, formatDate(window.start), formatDate(window.endInclusive)))
            } }
            items(insight.warnings) { Text(stringResource(it.resourceId()), color = MaterialTheme.colorScheme.error) }
            item { Text(stringResource(insight.safetyNotice.resourceId()), style = MaterialTheme.typography.bodyMedium) }
            item { Text(stringResource(R.string.period_history), style = MaterialTheme.typography.headlineSmall) }
            if (state.history.isEmpty()) item { Text(stringResource(R.string.history_empty)) }
            items(state.history, key = { it.id }) { record ->
                PeriodHistoryRow(record, state.isSaving, onEvent)
            }
        }
    }
    state.editor?.let { PeriodEditor(it, state.isSaving, onEvent) }
    state.pendingDeleteId?.let {
        AlertDialog(
            onDismissRequest = { onEvent(CycleTrackingEvent.CancelDelete) },
            title = { Text(stringResource(R.string.delete_period_title)) },
            text = { Text(stringResource(R.string.delete_period_message)) },
            confirmButton = { TextButton(enabled = !state.isSaving, onClick = { onEvent(CycleTrackingEvent.ConfirmDelete) }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton(enabled = !state.isSaving, onClick = { onEvent(CycleTrackingEvent.CancelDelete) }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

fun formatDate(date: LocalDate): String = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))

internal fun InsightCopy.resourceId(): Int = when (this) {
    InsightCopy.EstimatedNextPeriod -> R.string.insight_estimated_next_period
    InsightCopy.EstimatedOvulation -> R.string.insight_estimated_ovulation
    InsightCopy.PossibleFertileWindow -> R.string.insight_possible_fertile_window
    InsightCopy.NoPeriods -> R.string.insight_no_periods
    InsightCopy.AnotherStartNeeded -> R.string.insight_another_start_needed
    InsightCopy.LimitedHistory -> R.string.insight_limited_history
    InsightCopy.VariableCycles -> R.string.insight_variable_cycles
    InsightCopy.EstimatedStartPassed -> R.string.insight_estimated_start_passed
    InsightCopy.SafetyNotice -> R.string.insight_safety_notice
}
