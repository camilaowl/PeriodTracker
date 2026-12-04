package com.ca.periodtracker.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.platform.LocalView
import android.app.Activity
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ca.periodtracker.R
import com.ca.periodtracker.core.domain.CycleStatus
import com.ca.periodtracker.navigation.LocalNavigator
import com.ca.periodtracker.ui.designsystem.components.*
import com.ca.periodtracker.ui.designsystem.components.buttons.PeriodStartsEndButton
import com.ca.periodtracker.ui.designsystem.components.topbar.AppTopBar
import org.koin.compose.viewmodel.koinViewModel
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit

@Composable
fun HomeScreen() {
    val viewModel: HomeViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previous = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose { if (previous != null) controller.isAppearanceLightStatusBars = previous }
    }
    LifecycleResumeEffect(viewModel) { viewModel.refresh(); onPauseOrDispose { } }
    Scaffold(topBar = {
        AppTopBar(
            title = stringResource(R.string.today),
            onSettingsClick = navigator::openSettings,
            containerColor = Color(0xFF163454),
            contentColor = Color.White
        )
    }) { padding ->
        HomeContent(state, viewModel::onEvent, padding)
    }
}

@Composable
fun HomeContent(state: HomeUiState, onEvent: (HomeEvent) -> Unit, innerPadding: PaddingValues) {
    var showPhase by remember { mutableStateOf(false) }
    val phase = when (state.status) {
        CycleStatus.Menstruation -> R.string.status_menstruation
        CycleStatus.EstimatedOvulation -> R.string.status_ovulation
        CycleStatus.EstimatedFertileWindow -> R.string.status_fertile
        CycleStatus.OutsideEstimatedWindow -> R.string.status_outside
        null -> R.string.not_set
    }
    val formatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    @Composable fun dateLabel(date: java.time.LocalDate?): String {
        if (date == null) return stringResource(R.string.not_set)
        val days = ChronoUnit.DAYS.between(state.today, date)
        val count = kotlin.math.abs(days).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val relative = when {
            days > 0 -> pluralStringResource(R.plurals.relative_future, count, count)
            days < 0 -> pluralStringResource(R.plurals.relative_past, count, count)
            else -> stringResource(R.string.relative_today)
        }
        return stringResource(R.string.relative_date, date.format(formatter), relative)
    }
    Column(Modifier.padding(innerPadding).fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.fillMaxWidth().background(Color(0xFF163454), RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)).padding(16.dp)) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                if (state.cycleDay != null) {
                    Text(state.cycleDay.toString(), color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.cycle_day_label), color = Color.White, style = MaterialTheme.typography.headlineSmall)
                } else if (!state.loading && !state.loadFailed) Text(stringResource(R.string.no_recorded_cycle), color = Color.White)
            }
            TwoWeekCalendar(state.today, state.periodDays)
        }
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (state.loading) CircularProgressIndicator()
            if (state.error && state.selection == null) Text(stringResource(R.string.record_unavailable))
            if (state.loadFailed) {
                Text(stringResource(R.string.load_failed))
                TextButton(onClick = { onEvent(HomeEvent.Retry) }) { Text(stringResource(R.string.retry)) }
            }
            if (!state.loading && !state.loadFailed) {
            InfoCard(stringResource(R.string.cycle_phase), stringResource(phase), R.drawable.ic_sprout) { showPhase = true }
            InfoCard(stringResource(R.string.expected_ovulation), dateLabel(state.prediction?.ovulationDate), R.drawable.ic_ovulation)
            InfoCard(stringResource(R.string.next_period), dateLabel(state.prediction?.nextPeriod?.start), R.drawable.ic_calendar_outline)
            Spacer(Modifier.height(8.dp))
            PeriodStartsEndButton(state.activePeriod != null, !state.saving, { onEvent(if (state.activePeriod != null) HomeEvent.PeriodEnds else HomeEvent.PeriodStarts) })
            }
        }
        Spacer(Modifier.height(12.dp))
    }
    if (showPhase) AlertDialog(onDismissRequest = { showPhase = false }, title = { Text(stringResource(R.string.cycle_phase)) }, text = { Text(stringResource(R.string.calendar_estimate_notice)) }, confirmButton = { TextButton(onClick = { showPhase = false }) { Text(stringResource(R.string.close)) } })
    if (!state.loading && !state.loadFailed) state.selection?.let { date ->
        DateSelectionSheet(title = stringResource(if (state.ending) R.string.record_period_end else R.string.record_period_start), date = date, today = state.today, isSaving = state.saving, error = state.validationError?.let { stringResource(it.resourceId()) } ?: if (state.error) stringResource(R.string.operation_failed) else null, onDateChange = { onEvent(HomeEvent.SelectDate(it)) }, onConfirm = { onEvent(HomeEvent.Confirm) }, onDismiss = { onEvent(HomeEvent.Dismiss) })
    }
}
