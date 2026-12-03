package com.ca.periodtracker.feature.stats.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.ca.periodtracker.R
import com.ca.periodtracker.core.domain.CycleStatistics
import com.ca.periodtracker.core.model.PeriodRecord
import com.ca.periodtracker.navigation.LocalNavigator
import com.ca.periodtracker.ui.designsystem.components.LoadingOrError
import com.ca.periodtracker.ui.designsystem.components.Notice
import com.ca.periodtracker.ui.designsystem.components.ScreenColumn
import com.ca.periodtracker.ui.designsystem.components.countText
import com.ca.periodtracker.ui.designsystem.components.formatDate
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun StatsScreen(titleAction: (@Composable () -> Unit)? = null) {
    val model: StatsViewModel = koinViewModel()
    val state by model.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(model, navigator, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            model.effects.collect { effect -> when (effect) { is StatsEffect.OpenCalendar -> navigator.editPeriod(effect.periodId) } }
        }
    }
    StatsContent(state, titleAction, model::onEvent)
}

@Composable
fun StatsContent(
    state: StatsUiState,
    titleAction: (@Composable () -> Unit)? = null,
    onEvent: (StatsEvent) -> Unit,
) {
    val statistics = state.statistics
    ScreenColumn(stringResource(R.string.tab_statistics), titleAction = titleAction) {
        LoadingOrError(state.loading, state.loadFailed) { onEvent(StatsEvent.Retry) }
        if (!state.loading && !state.loadFailed) {
            SummaryCard(
                stringResource(R.string.average_cycle),
                statistics.averageCycleDays,
                statistics.recentCycles.size
            )
            SummaryCard(
                stringResource(R.string.average_period),
                statistics.averagePeriodDays,
                statistics.periodSampleCount
            )
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        stringResource(R.string.completed_cycles),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        statistics.completedCycles.size.toString(),
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
            }
            if (statistics.currentPeriod == null) Notice(stringResource(R.string.statistics_empty))
            if (statistics.recentCycles.isEmpty()) {
                Notice(stringResource(R.string.chart_empty))
            } else CycleChart(statistics)
            statistics.currentPeriod?.let { period ->
                Text(
                    stringResource(R.string.current_cycle),
                    style = MaterialTheme.typography.titleLarge
                )
                Card(
                    onClick = { onEvent(StatsEvent.OpenCycle(period.id)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            stringResource(R.string.ongoing_cycle),
                            style = MaterialTheme.typography.titleMedium
                        )
                        state.currentCycleDay?.let { Text(stringResource(R.string.cycle_day, it)) }
                        PeriodDetails(period)
                        Text(
                            stringResource(R.string.open_in_calendar),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            if (statistics.completedCycles.isNotEmpty()) Text(
                stringResource(R.string.cycle_history),
                style = MaterialTheme.typography.titleLarge
            )
            statistics.completedCycles.asReversed().forEach { cycle ->
                Card(
                    onClick = { onEvent(StatsEvent.OpenCycle(cycle.period.id)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            stringResource(
                                R.string.cycle_dates,
                                formatDate(cycle.period.startDate),
                                formatDate(cycle.endDate)
                            ), style = MaterialTheme.typography.titleMedium
                        )
                        Text(countText(R.plurals.cycle_length_value, cycle.lengthDays))
                        PeriodDetails(cycle.period)
                        Text(
                            stringResource(R.string.open_in_calendar),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(title: String, days: Long?, samples: Int) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge)
            Text(days?.let { countText(R.plurals.days_value, it) } ?: stringResource(R.string.not_enough_data), style = MaterialTheme.typography.headlineSmall)
            if (days != null) Text(countText(R.plurals.samples_used, samples.toLong()), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun PeriodDetails(period: PeriodRecord) {
    Text(stringResource(R.string.period_start_value, formatDate(period.startDate)))
    Text(period.endDate?.let { stringResource(R.string.period_end_value, formatDate(it)) } ?: stringResource(R.string.ongoing_period))
    period.bleedingDays?.let { Text(countText(R.plurals.period_duration_value, it.toLong())) }
}

@Composable
private fun CycleChart(statistics: CycleStatistics) {
    val cycles = statistics.recentCycles
    val barColor = MaterialTheme.colorScheme.primary
    val lineColor = MaterialTheme.colorScheme.secondary
    val description = countText(R.plurals.chart_accessibility, statistics.averageCycleDays ?: 0)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.recent_cycles_chart), style = MaterialTheme.typography.titleMedium)
            Text(countText(R.plurals.average_line, statistics.averageCycleDays ?: 0), color = lineColor, style = MaterialTheme.typography.labelLarge)
            Canvas(Modifier.fillMaxWidth().height(160.dp).semantics { contentDescription = description }) {
                val maximum = cycles.maxOf { it.lengthDays }.toFloat().coerceAtLeast(1f) * 1.15f
                val step = size.width / cycles.size
                cycles.forEachIndexed { index, cycle ->
                    val height = size.height * cycle.lengthDays / maximum
                    drawRoundRect(barColor, Offset(step * index + step * .2f, size.height - height), Size(step * .6f, height), cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()))
                }
                val lineY = size.height * (1 - (statistics.exactCycleMean ?: 0.0).toFloat() / maximum)
                drawLine(lineColor, Offset(0f, lineY), Offset(size.width, lineY), strokeWidth = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
            }
            Row(Modifier.fillMaxWidth()) {
                cycles.forEach { cycle -> Text(countText(R.plurals.days_value, cycle.lengthDays), Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
            }
            cycles.forEach { cycle ->
                Text(pluralStringResource(R.plurals.chart_cycle_label, cycle.lengthDays.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                    formatDate(cycle.period.startDate),
                    formatDate(cycle.endDate), cycle.lengthDays), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
