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
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ca.domain.model.CalendarDayInfo
import com.ca.domain.model.Period
import com.ca.periodtracker.R
import com.ca.periodtracker.navigation.LocalNavigator
import com.ca.periodtracker.ui.designsystem.components.bottomsheetdialog.AppBottomSheet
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
import java.util.Date

@Composable
internal fun CalendarScreen() {
    val viewModel: CalendarViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var showBottomDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(viewModel, lifecycle) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is CalendarEffect.ShowPeriodEdit -> {
                    showBottomDialog = true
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
            )
        }
    }

    if (showBottomDialog) {
        CalendarDayDetailsSheet(
            date = state.selectedDate,
            state = state,
            onDismiss = { showBottomDialog = false },
            onEditPeriod = { periodId ->
                viewModel.onEvent(CalendarEvent.EditPeriod(periodId))
            },
            onEvent = viewModel::onEvent,
        )
    }

//    PeriodEditBottomSheet(
//        state = edit,
//        selectedDate = state.selectedDate,
//        today = state.currentDate,
//        onDismiss = { viewModel.onEvent(CalendarEvent.DismissBottomSheetDialog) },
//        onSaveDays = { viewModel.onEvent(CalendarEvent.SavePeriodDays) },
//        onDateChange = { viewModel.onEvent(CalendarEvent.ChangePeriodEditDate(it)) },
//        onSaveDate = { viewModel.onEvent(CalendarEvent.SavePeriodEditDate(it)) },
//        onCancelDateEdit = { viewModel.onEvent(CalendarEvent.CancelPeriodEditDate) },
//    )
}

@Composable
private fun CalendarContent(
    state: CalendarViewState,
    onEvent: (CalendarEvent) -> Unit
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
            onNextMonth = { onEvent(CalendarEvent.NextMonth) },
            onPrevMonth = { onEvent(CalendarEvent.PrevMonth) },
            onDayClick = { date -> onEvent(CalendarEvent.SelectDate(date)) },
            selectedDate = state.selectedDate,
        )

        val selectedDay = state.selectedDayInfo
        if (selectedDay != null && YearMonth.from(selectedDay.date) == state.selectedMonth) {
            SelectedDayInfo(
                day = selectedDay,
            )
        }
    }
}

@Composable
private fun SelectedDayInfo(day: CalendarDayInfo) {
    val cycleDay = day.cycleDay

    val status = when {
        day.actualPeriod != null -> R.string.recorded_menstruation
        day.predictedStart -> R.string.predicted_start
        day.predictedPeriod -> R.string.predicted_period
        else -> day.status?.resourceId() ?: R.string.calendar_no_day_details.takeIf { cycleDay == null }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Theme.spacing.large, vertical = Theme.spacing.medium),
        shape = Theme.shapes.medium,
        color = Theme.colors.surfaceContainer,
        contentColor = Theme.colors.onSurface,
    ) {
        Column(
            modifier = Modifier.padding(Theme.spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Theme.spacing.extraSmall),
        ) {
            Text(
                text = formatDate(day.date),
                modifier = Modifier.semantics { heading() },
                style = Theme.typography.titleMedium,
            )
            if (cycleDay != null) {
                Text(
                    text = stringResource(R.string.cycle_day, cycleDay),
                    style = Theme.typography.bodyMedium,
                )
            }
            if (status != null) {
                Text(
                    text = stringResource(status),
                    style = Theme.typography.bodyMedium,
                )
            }
            if (day.uncertain) {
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
    state: CalendarViewState,
    onDismiss: () -> Unit,
    onEditPeriod: (Long) -> Unit,
    onEvent: (CalendarEvent) -> Unit,
) {

    AppBottomSheet(
        onDismissRequest = onDismiss,
        dismissEnabled = true,
        containerColor = Theme.colors.surface,
        dragHandle = {
            val description = stringResource(R.string.period_details_drag_handle)
            Box(
                modifier = Modifier
                    .padding(vertical = Theme.spacing.small + Theme.spacing.extraSmall)
                    .size(width = Theme.spacing.extraLarge, height = Theme.spacing.extraSmall)
                    .background(Theme.colors.onSurface.copy(alpha = 0.2f), CircleShape)
                    .semantics { contentDescription = description },
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Theme.spacing.large)
                .padding(bottom = Theme.spacing.extraLarge),
        ) {
            Text(
                text = stringResource(R.string.period_details_title),
                modifier = Modifier.semantics { heading() },
                style = Theme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = Theme.colors.onSurface,
            )
            Text(
                text = formatDate(date),
                modifier = Modifier.padding(bottom = Theme.spacing.large),
                style = Theme.typography.bodyMedium,
                color = Theme.colors.onSurface.copy(alpha = Theme.alphas.subdued),
            )
//            CalendarEditRow(
//                title = stringResource(R.string.change_period_dates),
//                value = if (period != null) periodDatesLabel(period) else null,
//                icon = R.drawable.ic_calendar_outline,
//                enabled = true,
//                onClick = { period?.let { onEditPeriod(it.id) } },
//            )
//            if (period != null) {
//                HorizontalDivider(
//                    color = Theme.colors.surfaceContainer,
//                )
//                CalendarEditRow(
//                    title = stringResource(R.string.remove_period),
//                    value = stringResource(R.string.remove_period_description),
//                    icon = R.drawable.ic_trash_outline,
//                    enabled = true,
//                    destructive = true,
//                    onClick = { onEvent(CalendarEvent.RemovePeriod(period.id)) },
//                )
//            }
//            if (recordEvent != null) {
//                HorizontalDivider(
//                    color = Theme.colors.surfaceContainer,
//                )
//                CalendarEditRow(
//                    title = stringResource(
//                        if (recordEvent == CalendarEvent.EndPeriod) R.string.period_ends else R.string.period_starts,
//                    ),
//                    value = null,
//                    icon = R.drawable.ic_calendar,
//                    enabled = true,
//                    showChevron = false,
//                    onClick = { onEvent(recordEvent) },
//                )
//            }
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
