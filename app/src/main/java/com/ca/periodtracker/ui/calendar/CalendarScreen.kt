package com.ca.periodtracker.ui.calendar

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ca.domain.model.CalendarDayInfo
import com.ca.domain.model.CyclePrediction
import com.ca.domain.utils.CycleCalculator
import com.ca.periodtracker.R
import com.ca.periodtracker.feature.calendar.presentation.CalendarEvent
import com.ca.periodtracker.feature.calendar.presentation.components.periodeditor.PeriodEditor
import com.ca.periodtracker.navigation.CALENDAR_EDIT_PERIOD_ID
import com.ca.periodtracker.navigation.LocalNavigator
import com.ca.periodtracker.ui.designsystem.components.topbar.AppTopBar
import com.ca.periodtracker.ui.designsystem.components.topbar.AppTopBarContainerColor
import com.ca.periodtracker.ui.designsystem.theme.Theme
import com.ca.periodtracker.ui.designsystem.utils.formatDate
import com.ca.periodtracker.ui.designsystem.utils.resourceId
import kotlinx.coroutines.flow.filterNotNull
import org.koin.compose.viewmodel.koinViewModel
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

@Composable
internal fun CalendarScreen(
    navigationState: SavedStateHandle,
) {
    val viewModel: CalendarViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current

    LaunchedEffect(viewModel, navigationState) {
        navigationState.getStateFlow<Long?>(CALENDAR_EDIT_PERIOD_ID, null)
            .filterNotNull()
            .collect { periodId ->
                viewModel.onEvent(CalendarEvent.OpenRequestedPeriod(periodId))
                navigationState[CALENDAR_EDIT_PERIOD_ID] = null
            }
    }

    BackHandler(enabled = state.editor != null || state.detailsOpen) {
        viewModel.onEvent(CalendarEvent.Dismiss)
    }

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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
        ) {
            CalendarContent(state = state, onEvent = viewModel::onEvent)
        }
    }
}

@Composable
fun CalendarContent(
    state: CalendarUiState,
    onEvent: (CalendarEvent) -> Unit,
) {
    val calculator = remember { CycleCalculator() }
    val selectedInfo = calculator.dayInfo(
        state.history,
        state.prediction,
        state.selectedDate,
        state.today,
    )
    val locale = LocalConfiguration.current.locales[0] ?: Locale.ROOT

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_scroll")
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        CalendarMonthHeader(
            month = state.month,
            locale = locale,
            onMonthChange = { onEvent(CalendarEvent.ChangeMonth(it)) },
        )
        TextButton(
            onClick = { onEvent(CalendarEvent.Today) },
            modifier = Modifier.align(Alignment.End),
        ) {
            Text(stringResource(R.string.today))
        }
        CalendarMonthGrid(state, locale, calculator, onEvent)
        CalendarLegend()
        Card(Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DaySummary(selectedInfo, state.prediction)
            }
        }
        Text(
            stringResource(R.string.calendar_estimate_notice),
            style = MaterialTheme.typography.bodySmall,
        )
    }

    if (state.detailsOpen && state.editor == null) {
        DayDetailsSheet(state, selectedInfo, onEvent)
    }
    PeriodEditor(state, onEvent)
}

@Composable
private fun CalendarMonthHeader(
    month: YearMonth,
    locale: Locale,
    onMonthChange: (Long) -> Unit,
) {
    val previousMonth = stringResource(R.string.previous_month)
    val nextMonth = stringResource(R.string.next_month)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        TextButton(
            onClick = { onMonthChange(-1) },
            modifier = Modifier.semantics { contentDescription = previousMonth },
        ) {
            Text("‹", style = MaterialTheme.typography.headlineMedium)
        }
        Text(
            text = month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        TextButton(
            onClick = { onMonthChange(1) },
            modifier = Modifier.semantics { contentDescription = nextMonth },
        ) {
            Text("›", style = MaterialTheme.typography.headlineMedium)
        }
    }
}

@Composable
private fun CalendarMonthGrid(
    state: CalendarUiState,
    locale: Locale,
    calculator: CycleCalculator,
    onEvent: (CalendarEvent) -> Unit,
) {
    val month = state.month
    val firstDay = WeekFields.of(locale).firstDayOfWeek
    val offset = (month.atDay(1).dayOfWeek.value - firstDay.value + 7) % 7
    val daysInMonth = month.lengthOfMonth()

    Row(Modifier.fillMaxWidth()) {
        repeat(7) { index ->
            Text(
                text = firstDay.plus(index.toLong()).getDisplayName(TextStyle.SHORT, locale),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat((offset + daysInMonth + 6) / 7) { week ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { weekday ->
                    val day = week * 7 + weekday - offset + 1
                    if (day in 1..daysInMonth) {
                        val date = month.atDay(day)
                        CalendarCell(
                            info = calculator.dayInfo(state.history, state.prediction, date, state.today),
                            selected = date == state.selectedDate,
                            today = date == state.today,
                            modifier = Modifier.weight(1f),
                            onSelect = { onEvent(CalendarEvent.SelectDate(date)) },
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarLegend() {
    val palette = Theme.calendar

    Text(stringResource(R.string.calendar_legend), style = MaterialTheme.typography.titleSmall)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(
            "●" to R.string.recorded_period,
            "◐" to R.string.predicted_period,
            "~" to R.string.status_fertile,
            "○" to R.string.status_ovulation,
            "T" to R.string.today,
            "✓" to R.string.selected_date,
            "▾" to R.string.predicted_start,
        ).forEach { (symbol, label) ->
            val color = when (label) {
                R.string.recorded_period -> palette.recorded
                R.string.predicted_period, R.string.predicted_start -> palette.predicted
                R.string.status_fertile -> palette.fertile
                else -> MaterialTheme.colorScheme.surface
            }
            val foreground = when (label) {
                R.string.recorded_period -> palette.onRecorded
                R.string.predicted_period, R.string.predicted_start, R.string.status_fertile -> palette.onLight
                else -> MaterialTheme.colorScheme.onSurface
            }
            val outline = when (label) {
                R.string.status_ovulation, R.string.today -> palette.ovulation
                R.string.selected_date -> MaterialTheme.colorScheme.onSurface
                else -> null
            }
            val shape = RoundedCornerShape(4.dp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .background(color, shape)
                        .then(if (outline != null) Modifier.border(1.dp, outline, shape) else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(symbol, color = foreground, style = MaterialTheme.typography.labelSmall)
                }
                Text(stringResource(label), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayDetailsSheet(
    state: CalendarUiState,
    selectedInfo: CalendarDayInfo,
    onEvent: (CalendarEvent) -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = { onEvent(CalendarEvent.Dismiss) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DaySummary(selectedInfo, state.prediction)
            if (!state.selectedDate.isAfter(state.today)) {
                val actualPeriod = selectedInfo.actualPeriod
                actualPeriod?.let { period ->
                    Button(
                        onClick = { onEvent(CalendarEvent.EditPeriod(period.id)) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.edit_period))
                    }
                }
                val active = state.history.firstOrNull { it.isOngoing }
                if (active != null && !state.selectedDate.isBefore(active.startDate)) {
                    OutlinedButton(
                        onClick = { onEvent(CalendarEvent.EndPeriod) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.record_period_end))
                    }
                }
                if (actualPeriod == null ||
                    (actualPeriod.isOngoing && state.selectedDate.isAfter(actualPeriod.startDate))
                ) {
                    OutlinedButton(
                        onClick = { onEvent(CalendarEvent.StartPeriod) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.record_period_start))
                    }
                }
            }
            TextButton(onClick = { onEvent(CalendarEvent.Dismiss) }) {
                Text(stringResource(R.string.close))
            }
        }
    }
}

@Composable
private fun CalendarCell(
    info: CalendarDayInfo,
    selected: Boolean,
    today: Boolean,
    modifier: Modifier,
    onSelect: () -> Unit,
) {
    val palette = Theme.calendar
    val actual = info.actualPeriod != null
    val background = when {
        actual -> palette.recorded
        info.predictedPeriod -> palette.predicted
        info.estimatedFertile -> palette.fertile
        else -> MaterialTheme.colorScheme.surface
    }
    val foreground = when {
        actual -> palette.onRecorded
        info.predictedPeriod || info.estimatedFertile -> palette.onLight
        else -> MaterialTheme.colorScheme.onSurface
    }
    val status = when {
        actual -> stringResource(R.string.recorded_period)
        info.predictedPeriod -> stringResource(R.string.predicted_period)
        else -> info.status?.let { stringResource(it.resourceId()) }.orEmpty()
    }
    val description = listOfNotNull(
        formatDate(info.date),
        status,
        if (info.estimatedOvulation) stringResource(R.string.status_ovulation) else null,
        if (info.predictedStart) stringResource(R.string.predicted_start) else null,
        if (today) stringResource(R.string.today) else null,
        if (selected) stringResource(R.string.selected_date) else null,
        if (info.uncertain) stringResource(R.string.predictions_uncertain) else null,
    ).joinToString(", ")
    val shape = RoundedCornerShape(12.dp)
    val todayOutline = if (actual) palette.onRecorded else MaterialTheme.colorScheme.secondary
    val marker = when {
        actual -> "●"
        info.estimatedOvulation -> "○"
        info.predictedStart -> "▾"
        info.predictedPeriod -> "◐"
        info.estimatedFertile -> "~"
        else -> " "
    }
    Column(
        modifier = modifier
            .testTag("day-${info.date}")
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(background)
            .then(if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, shape) else Modifier)
            .selectable(selected, role = Role.Button, onClick = onSelect)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(3.dp)
            .then(if (today) Modifier.border(1.dp, todayOutline, RoundedCornerShape(8.dp)) else Modifier)
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(info.date.dayOfMonth.toString(), color = foreground, style = MaterialTheme.typography.bodyMedium)
        Text(marker + if (today) " T" else "", color = foreground, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun DaySummary(info: CalendarDayInfo, prediction: CyclePrediction?) {
    Text(formatDate(info.date), style = MaterialTheme.typography.titleMedium)
    info.cycleDay?.let { Text(stringResource(R.string.cycle_day, it)) }

    val status = when {
        info.actualPeriod != null -> R.string.recorded_menstruation
        info.predictedPeriod -> R.string.predicted_period
        else -> info.status?.resourceId() ?: R.string.no_recorded_cycle
    }
    Text(stringResource(status))

    info.actualPeriod?.let { period ->
        Text(stringResource(R.string.period_start_value, formatDate(period.startDate)))
        val endDate = period.endDate?.let { stringResource(R.string.period_end_value, formatDate(it)) }
        Text(endDate ?: stringResource(R.string.ongoing_period))
    }
    if (info.predictedStart) Text(stringResource(R.string.predicted_start))
    if (info.estimatedFertile) {
        prediction?.estimatedFertileWindow?.let { window ->
            Text(
                stringResource(
                    R.string.estimated_fertile_dates,
                    formatDate(window.startDate),
                    formatDate(window.endDate),
                )
            )
        }
    }
    if (info.estimatedOvulation) Text(stringResource(R.string.status_ovulation))
    if (info.uncertain) {
        Text(stringResource(R.string.predictions_uncertain), color = MaterialTheme.colorScheme.error)
    }
}
