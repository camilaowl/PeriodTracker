package com.ca.periodtracker.feature.stats.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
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
import com.ca.domain.model.CycleStatistics
import com.ca.domain.model.Period
import com.ca.periodtracker.navigation.LocalNavigator
import com.ca.periodtracker.ui.designsystem.components.LoadingOrError
import com.ca.periodtracker.ui.designsystem.components.Notice
import com.ca.periodtracker.ui.designsystem.components.topbar.AppTopBar
import com.ca.periodtracker.ui.designsystem.components.topbar.AppTopBarContainerColor
import com.ca.periodtracker.ui.designsystem.utils.countText
import com.ca.periodtracker.ui.designsystem.utils.formatDate
import com.ca.periodtracker.ui.statistics.StatsViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun StatsScreen() {
    val model: StatsViewModel = koinViewModel()
    val state by model.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(model, navigator, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            model.effects.collect { effect -> when (effect) { is StatsEffect.OpenCalendar -> navigator.editPeriod(effect.periodId) } }
        }
    }
    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.tab_statistics),
                onSettingsClick = navigator::openSettings,
                containerColor = AppTopBarContainerColor,
                contentColor = Color.White,
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            StatsContent(state, model::onEvent)
        }
    }
}

@Composable
fun StatsContent(
    state: StatsUiState,
    onEvent: (StatsEvent) -> Unit,
) {
    val statistics = state.statistics
    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_scroll")
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        LoadingOrError(state.loading, state.loadFailed) { onEvent(StatsEvent.Retry) }
        if (!state.loading && !state.loadFailed) {
            SummaryCard(
                stringResource(R.string.average_cycle),
                statistics.averageCycleLengthDays?.toLong(),
                statistics.cycleSampleCount
            )
            SummaryCard(
                stringResource(R.string.average_period),
                statistics.averagePeriodLengthDays?.toLong(),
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
            if (statistics.currentCycle == null) Notice(stringResource(R.string.statistics_empty))
            statistics.currentCycle?.let { period ->
                Text(
                    stringResource(R.string.current_cycle),
                    style = MaterialTheme.typography.titleLarge
                )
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
                        Text(countText(R.plurals.cycle_length_value, cycle.lengthDays.toLong()))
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

