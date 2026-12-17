package com.ca.periodtracker.ui.calendar

import android.icu.text.DateFormat
import android.icu.util.TimeZone
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.ca.domain.model.CalendarDayInfo
import com.ca.domain.model.CurrentCycle
import com.ca.domain.model.CyclePhase
import com.ca.domain.model.Period
import com.ca.periodtracker.R
import com.ca.periodtracker.navigation.LocalNavigator
import com.ca.periodtracker.ui.designsystem.components.AppBottomSheet
import com.ca.periodtracker.ui.designsystem.components.Notice
import com.ca.periodtracker.ui.designsystem.components.calendar.Calendar
import com.ca.periodtracker.ui.designsystem.components.calendar.toDayStyle
import com.ca.periodtracker.ui.designsystem.components.topbar.AppTopBar
import com.ca.periodtracker.ui.designsystem.components.toPickerMillis
import com.ca.periodtracker.ui.designsystem.theme.Theme
import com.ca.periodtracker.ui.designsystem.utils.formatDate
import com.ca.periodtracker.ui.designsystem.utils.resourceId
import org.koin.compose.viewmodel.koinViewModel
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.Date

@Composable
internal fun CalendarScreen() {
    val viewModel: CalendarViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val selectedCycle by viewModel.selectedCycle.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var detailsDate by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var periodEditId by rememberSaveable { mutableStateOf<Long?>(null) }

    LaunchedEffect(viewModel, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.effects.collect { effect ->
                when (effect) {
                    is CalendarEffect.ShowDayDetails -> {
                        periodEditId = null
                        detailsDate = effect.date
                    }
                    is CalendarEffect.ShowPeriodEdit -> periodEditId = effect.periodId
                    is CalendarEffect.PeriodRemoved -> if (detailsDate == effect.date) detailsDate = null
                    is CalendarEffect.PeriodRecorded -> if (detailsDate == effect.date) detailsDate = null
                }
            }
        }
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.tab_calendar),
                onSettingsClick = navigator::openSettings
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
        ) {
            CalendarContent(
                state = state,
                onEvent = viewModel::onEvent,
                selectedCycle = selectedCycle,
            )
        }
    }

    val date = detailsDate
    if (date != null && date == state.selectedDate && YearMonth.from(date) == state.selectedMonth) {
        CalendarDayDetailsSheet(
            date = date,
            state = state,
            onDismiss = { detailsDate = null },
            onEditPeriod = { periodId ->
                detailsDate = null
                viewModel.onEvent(CalendarEvent.EditPeriod(periodId))
            },
            onEvent = viewModel::onEvent,
        )
    }

    state.periodEdit?.takeIf { it.period.id == periodEditId }?.let { edit ->
        CalendarPeriodEditSheet(
            state = edit,
            selectedDate = state.selectedDate ?: edit.period.startDate,
            today = state.currentDate,
            onEvent = viewModel::onEvent,
        )
    }
}

@Composable
fun CalendarContent(
    state: CalendarUiState,
    onEvent: (CalendarEvent) -> Unit,
) {
    CalendarContent(
        state = state,
        onEvent = onEvent,
        selectedCycle = null,
    )
}

@Composable
private fun CalendarContent(
    state: CalendarUiState,
    onEvent: (CalendarEvent) -> Unit,
    selectedCycle: Result<SelectedCalendarCycle?>?,
) {
    val dayStyles = remember(state.calendarDays) {
        state.calendarDays.associate { it.date to it.toDayStyle() }
    }

    Column(
        modifier = Modifier.verticalScroll(rememberScrollState())
    ) {
        Calendar(
            month = state.selectedMonth,
            dayStyles = dayStyles,
            onMonthChange = { month ->
                val offset = ChronoUnit.MONTHS.between(state.selectedMonth, month)
                onEvent(CalendarEvent.ChangeMonth(offset))
            },
            onDayClick = { date -> onEvent(CalendarEvent.SelectDate(date)) },
            selectedDate = state.selectedDate,
        )
        if (state.calendarDaysFailed || selectedCycle?.isFailure == true) {
            Notice(stringResource(R.string.load_failed))
        }
        val selectedDate = state.selectedDate
        if (selectedDate != null && YearMonth.from(selectedDate) == state.selectedMonth) {
            SelectedDayInfo(
                date = selectedDate,
                day = state.selectedDay,
                cycle = selectedCycle?.getOrNull()?.takeIf { it.date == selectedDate }?.cycle,
            )
        }
    }
}

@Composable
private fun SelectedDayInfo(date: LocalDate, day: CalendarDayInfo?, cycle: CurrentCycle?) {
    val spacing = Theme.spacing
    val cycleDay = cycle?.dayNumber?.toLong() ?: day?.cycleDay
    val phase = when (cycle?.phase) {
        CyclePhase.MENSTRUAL -> R.string.recorded_menstruation
        CyclePhase.FOLLICULAR -> R.string.estimated_follicular_phase
        CyclePhase.OVULATORY -> R.string.status_ovulation
        CyclePhase.LUTEAL -> R.string.estimated_luteal_phase
        CyclePhase.UNKNOWN -> R.string.calendar_cycle_phase_unknown
        null -> null
    }
    val status = when {
        day == null -> null
        day.actualPeriod != null -> R.string.recorded_menstruation
        day.predictedStart -> R.string.predicted_start
        day.predictedPeriod -> R.string.predicted_period
        else -> day.status?.resourceId() ?: R.string.calendar_no_day_details.takeIf { cycleDay == null }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.large, vertical = spacing.medium),
        shape = Theme.shapes.medium,
        color = Theme.colors.surfaceContainer,
        contentColor = Theme.colors.onSurface,
    ) {
        Column(
            modifier = Modifier.padding(spacing.medium),
            verticalArrangement = Arrangement.spacedBy(spacing.extraSmall),
        ) {
            Text(
                text = formatDate(date),
                modifier = Modifier.semantics { heading() },
                style = Theme.typography.titleMedium,
            )
            if (cycleDay != null) {
                Text(
                    text = stringResource(R.string.cycle_day, cycleDay),
                    style = Theme.typography.bodyMedium,
                )
            }
            if (phase != null) {
                Text(
                    text = stringResource(phase),
                    style = Theme.typography.bodyMedium,
                )
            }
            if (status != null && status != phase) {
                Text(
                    text = stringResource(status),
                    style = Theme.typography.bodyMedium,
                )
            }
            if (day?.uncertain == true) {
                Text(
                    text = stringResource(R.string.predictions_uncertain),
                    style = Theme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun CalendarDayDetailsSheet(
    date: LocalDate,
    state: CalendarUiState,
    onDismiss: () -> Unit,
    onEditPeriod: (Long) -> Unit,
    onEvent: (CalendarEvent) -> Unit,
) {
    val period = state.selectedPeriod
    val isUpdatingPeriod = state.isRemovingPeriod || state.isRecordingPeriod
    val recordEvent = when {
        period == null -> CalendarEvent.StartPeriod
        period.isOngoing -> CalendarEvent.EndPeriod
        else -> null
    }
    val errorResource = if (state.removePeriodFailed) {
        R.string.remove_period_failed
    } else {
        state.recordPeriodError?.messageResource
    }
    val spacing = Theme.spacing
    val colors = Theme.colors
    AppBottomSheet(
        onDismissRequest = onDismiss,
        dismissEnabled = !isUpdatingPeriod,
        containerColor = colors.surface,
        dragHandle = {
            val description = stringResource(R.string.period_details_drag_handle)
            Box(
                modifier = Modifier
                    .padding(vertical = spacing.small + spacing.extraSmall)
                    .size(width = spacing.extraLarge, height = spacing.extraSmall)
                    .background(colors.onSurface.copy(alpha = 0.2f), CircleShape)
                    .semantics { contentDescription = description },
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.large)
                .padding(bottom = spacing.extraLarge),
        ) {
            Text(
                text = stringResource(R.string.period_details_title),
                modifier = Modifier.semantics { heading() },
                style = Theme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            Text(
                text = formatDate(date),
                modifier = Modifier.padding(bottom = spacing.large),
                style = Theme.typography.bodyMedium,
                color = colors.onSurface.copy(alpha = Theme.alphas.subdued),
            )
            CalendarEditRow(
                title = stringResource(R.string.change_period_dates),
                value = if (period != null) periodDatesLabel(period) else null,
                icon = R.drawable.ic_calendar_outline,
                enabled = period != null && !isUpdatingPeriod,
                onClick = { period?.let { onEditPeriod(it.id) } },
            )
            if (period != null) {
                HorizontalDivider(
                    color = colors.surfaceContainer,
                )
                CalendarEditRow(
                    title = stringResource(R.string.remove_period),
                    value = stringResource(R.string.remove_period_description),
                    icon = R.drawable.ic_trash_outline,
                    enabled = !isUpdatingPeriod,
                    destructive = true,
                    onClick = { onEvent(CalendarEvent.RemovePeriod(period.id)) },
                )
            }
            if (recordEvent != null) {
                HorizontalDivider(
                    color = colors.surfaceContainer,
                )
                CalendarEditRow(
                    title = stringResource(
                        if (recordEvent == CalendarEvent.EndPeriod) R.string.period_ends else R.string.period_starts,
                    ),
                    value = null,
                    icon = R.drawable.ic_calendar,
                    enabled = state.selectedDay != null && !date.isAfter(state.currentDate) && !isUpdatingPeriod,
                    showChevron = false,
                    onClick = { onEvent(recordEvent) },
                )
            }
            if (errorResource != null) {
                Text(
                    text = stringResource(errorResource),
                    modifier = Modifier.padding(horizontal = spacing.medium),
                    color = MaterialTheme.colorScheme.error,
                    style = Theme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun periodDatesLabel(period: Period): String {
    val end = period.endDate
    if (end == null) {
        return stringResource(
            R.string.period_dates_range,
            formatDate(period.startDate),
            stringResource(R.string.ongoing_period),
        )
    }
    if (period.startDate.year != end.year) {
        return stringResource(
            R.string.period_dates_range,
            formatDate(period.startDate),
            formatDate(end),
        )
    }

    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) {
        DateFormat.getInstanceForSkeleton("MMMd", locale).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }
    val startLabel = formatter.format(Date(period.startDate.toPickerMillis()))
    if (period.startDate == end) return startLabel
    return stringResource(
        R.string.period_dates_range,
        startLabel,
        formatter.format(Date(end.toPickerMillis())),
    )
}
