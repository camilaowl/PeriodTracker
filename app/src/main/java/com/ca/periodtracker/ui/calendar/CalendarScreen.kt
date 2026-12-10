package com.ca.periodtracker.ui.calendar

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ca.domain.model.CalendarDayInfo
import com.ca.periodtracker.R
import com.ca.periodtracker.ui.designsystem.theme.Theme
import com.ca.domain.utils.CycleCalculator
import com.ca.domain.model.CyclePrediction
import com.ca.periodtracker.feature.calendar.presentation.CalendarEvent
import com.ca.periodtracker.navigation.CALENDAR_EDIT_PERIOD_ID
import com.ca.periodtracker.navigation.LocalNavigator
import com.ca.periodtracker.feature.calendar.presentation.components.periodeditor.PeriodEditor
import com.ca.periodtracker.ui.designsystem.components.LoadingOrError
import com.ca.periodtracker.ui.designsystem.components.Notice
import com.ca.periodtracker.ui.designsystem.components.topbar.AppTopBar
import com.ca.periodtracker.ui.designsystem.components.topbar.AppTopBarContainerColor
import com.ca.periodtracker.ui.designsystem.utils.formatDate
import com.ca.periodtracker.ui.designsystem.utils.resourceId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale
import kotlinx.coroutines.flow.filterNotNull
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun CalendarScreen(
    navigationState: SavedStateHandle,
) {
    val model: CalendarViewModel = koinViewModel()
    val state by model.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    LaunchedEffect(model, navigationState) {
        navigationState.getStateFlow<Long?>(CALENDAR_EDIT_PERIOD_ID, null)
            .filterNotNull()
            .collect { periodId ->
                model.onEvent(CalendarEvent.OpenRequestedPeriod(periodId))
                navigationState[CALENDAR_EDIT_PERIOD_ID] = null
            }
    }
    BackHandler(state.editor != null || state.detailsOpen || state.pendingDelete != null) { model.onEvent(
        CalendarEvent.Dismiss) }
    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.tab_calendar),
                onSettingsClick = navigator::openSettings,
                containerColor = AppTopBarContainerColor,
                contentColor = Color.White,
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            CalendarContent(state, model::onEvent)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CalendarContent(
    state: CalendarUiState,
    onEvent: (CalendarEvent) -> Unit,
) {
    val calculator = remember { CycleCalculator() }
    val selectedInfo = calculator.dayInfo(state.history, state.prediction, state.selectedDate, state.today)
    val previousMonth = stringResource(R.string.previous_month)
    val nextMonth = stringResource(R.string.next_month)
    val locale = LocalConfiguration.current.locales[0] ?: Locale.ROOT
    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_scroll")
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        LoadingOrError(state.loading, state.loadFailed) { onEvent(CalendarEvent.Retry) }
        state.notice?.let { Notice(stringResource(it)) }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(
                onClick = { onEvent(CalendarEvent.ChangeMonth(-1)) },
                modifier = Modifier.semantics { contentDescription = previousMonth }) {
                Text(
                    "‹",
                    style = MaterialTheme.typography.headlineMedium
                )
            }
            Text(
                state.month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            TextButton(
                onClick = { onEvent(CalendarEvent.ChangeMonth(1)) },
                modifier = Modifier.semantics { contentDescription = nextMonth }) {
                Text(
                    "›",
                    style = MaterialTheme.typography.headlineMedium
                )
            }
        }
        TextButton(
            onClick = { onEvent(CalendarEvent.Today) },
            modifier = Modifier.align(Alignment.End)
        ) { Text(stringResource(R.string.today)) }
        val firstDay = WeekFields.of(locale).firstDayOfWeek
        Row(Modifier.fillMaxWidth()) {
            repeat(7) { index ->
                Text(
                    firstDay.plus(index.toLong()).getDisplayName(TextStyle.SHORT, locale),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
        val offset = (state.month.atDay(1).dayOfWeek.value - firstDay.value + 7) % 7
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat((offset + state.month.lengthOfMonth() + 6) / 7) { week ->
                Row(Modifier.fillMaxWidth()) {
                    repeat(7) { weekday ->
                        val day = week * 7 + weekday - offset + 1
                        if (day in 1..state.month.lengthOfMonth()) {
                            val date = state.month.atDay(day)
                            CalendarCell(
                                calculator.dayInfo(
                                    state.history,
                                    state.prediction,
                                    date,
                                    state.today
                                ),
                                date == state.selectedDate,
                                date == state.today,
                                Modifier.weight(1f)
                            ) { onEvent(CalendarEvent.SelectDate(date)) }
                        } else Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        Text(stringResource(R.string.calendar_legend), style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "●" to R.string.recorded_period,
                "◐" to R.string.predicted_period,
                "~" to R.string.status_fertile,
                "○" to R.string.status_ovulation,
                "T" to R.string.today,
                "✓" to R.string.selected_date,
                "▾" to R.string.predicted_start
            ).forEach { (symbol, label) ->
                val palette = Theme.calendar
                val color = when (label) {
                    R.string.recorded_period -> palette.recorded; R.string.predicted_period, R.string.predicted_start -> palette.predicted; R.string.status_fertile -> palette.fertile; else -> MaterialTheme.colorScheme.surface
                }
                val foreground = when (label) {
                    R.string.recorded_period -> palette.onRecorded; R.string.predicted_period, R.string.predicted_start, R.string.status_fertile -> palette.onLight; else -> MaterialTheme.colorScheme.onSurface
                }
                val outline = when (label) {
                    R.string.status_ovulation, R.string.today -> palette.ovulation; else -> MaterialTheme.colorScheme.onSurface
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        Modifier.size(18.dp).background(color, RoundedCornerShape(4.dp)).then(
                            if (label == R.string.status_ovulation || label == R.string.today || label == R.string.selected_date) Modifier.border(
                                1.dp,
                                outline,
                                RoundedCornerShape(4.dp)
                            ) else Modifier
                        ), contentAlignment = Alignment.Center
                    ) {
                        Text(
                            symbol,
                            color = foreground,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Text(stringResource(label), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) { DaySummary(selectedInfo, state.prediction) }
        }
        Text(
            stringResource(R.string.calendar_estimate_notice),
            style = MaterialTheme.typography.bodySmall
        )
    }
    if (state.detailsOpen && state.editor == null) {
        ModalBottomSheet(onDismissRequest = { onEvent(CalendarEvent.Dismiss) }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DaySummary(selectedInfo, state.prediction)
                if (!state.selectedDate.isAfter(state.today) && !state.loading && !state.loadFailed) {
                    val actualPeriod = selectedInfo.actualPeriod
                    actualPeriod?.let { period ->
                        Button(onClick = { onEvent(CalendarEvent.EditPeriod(period.id)) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.edit_period)) }
                    }
                    val active = state.history.firstOrNull { it.isOngoing }
                    if (active != null && !state.selectedDate.isBefore(active.startDate)) {
                        OutlinedButton(onClick = { onEvent(CalendarEvent.EndPeriod) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.record_period_end)) }
                    }
                    if (actualPeriod == null || (actualPeriod.isOngoing && state.selectedDate.isAfter(actualPeriod.startDate))) {
                        OutlinedButton(onClick = { onEvent(CalendarEvent.StartPeriod) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.record_period_start)) }
                    }
                }
                TextButton(onClick = { onEvent(CalendarEvent.Dismiss) }) { Text(stringResource(R.string.close)) }
            }
        }
    }
    if (state.editor != null) PeriodEditor(state, onEvent)
}

@Composable
private fun CalendarCell(info: CalendarDayInfo, selected: Boolean, today: Boolean, modifier: Modifier, onSelect: () -> Unit) {
    val palette = Theme.calendar
    val actual = info.actualPeriod != null
    val background = when { actual -> palette.recorded; info.predictedPeriod -> palette.predicted; info.estimatedFertile -> palette.fertile; else -> MaterialTheme.colorScheme.surface }
    val foreground = when { actual -> palette.onRecorded; info.predictedPeriod || info.estimatedFertile -> palette.onLight; else -> MaterialTheme.colorScheme.onSurface }
    val status = when { actual -> stringResource(R.string.recorded_period); info.predictedPeriod -> stringResource(R.string.predicted_period); else -> info.status?.let { stringResource(it.resourceId()) }.orEmpty() }
    val description = listOfNotNull(
        formatDate(info.date), status,
        if (info.estimatedOvulation) stringResource(R.string.status_ovulation) else null,
        if (info.predictedStart) stringResource(R.string.predicted_start) else null,
        if (today) stringResource(R.string.today) else null,
        if (selected) stringResource(R.string.selected_date) else null,
        if (info.uncertain) stringResource(R.string.predictions_uncertain) else null).joinToString(", ")
    Column(
        modifier.testTag("day-${info.date}").heightIn(min = 56.dp).clip(RoundedCornerShape(12.dp)).background(background)
            .then(if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(12.dp)) else Modifier)
            .selectable(selected, role = Role.Button, onClick = onSelect)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(3.dp)
            .then(if (today) Modifier.border(1.dp, if (actual) palette.onRecorded else MaterialTheme.colorScheme.secondary, RoundedCornerShape(8.dp)) else Modifier)
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(info.date.dayOfMonth.toString(), color = foreground, style = MaterialTheme.typography.bodyMedium)
        val marker = when { actual -> "●"; info.estimatedOvulation -> "○"; info.predictedStart -> "▾"; info.predictedPeriod -> "◐"; info.estimatedFertile -> "~"; else -> " " }
        Text(marker + if (today) " T" else "", color = foreground, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun DaySummary(info: CalendarDayInfo, prediction: CyclePrediction?) {
    Text(formatDate(info.date), style = MaterialTheme.typography.titleMedium)
    info.cycleDay?.let { Text(stringResource(R.string.cycle_day, it)) }
    Text(when { info.actualPeriod != null -> stringResource(R.string.recorded_menstruation); info.predictedPeriod -> stringResource(R.string.predicted_period); else -> info.status?.let { stringResource(it.resourceId()) } ?: stringResource(R.string.no_recorded_cycle) })
    info.actualPeriod?.let { period ->
        Text(stringResource(R.string.period_start_value, formatDate(period.startDate)))
        Text(period.endDate?.let { stringResource(R.string.period_end_value, formatDate(it)) } ?: stringResource(R.string.ongoing_period))
    }
    if (info.predictedStart) Text(stringResource(R.string.predicted_start))
    if (info.estimatedFertile) prediction?.estimatedFertileWindow?.let { window ->
        Text(stringResource(R.string.estimated_fertile_dates, formatDate(window.startDate), formatDate(window.endDate)))
    }
    if (info.estimatedOvulation) Text(stringResource(R.string.status_ovulation))
    if (info.uncertain) Text(stringResource(R.string.predictions_uncertain), color = MaterialTheme.colorScheme.error)
}
