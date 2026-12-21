package com.ca.periodtracker.ui.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.ca.domain.model.CalendarDayInfo
import com.ca.periodtracker.R
import com.ca.periodtracker.navigation.LocalNavigator
import com.ca.periodtracker.ui.calendar.periodeditbottomdialog.BottomDialogViewState
import com.ca.periodtracker.ui.calendar.periodeditbottomdialog.CalendarEditBottomSheet
import com.ca.periodtracker.ui.designsystem.components.calendar.Calendar
import com.ca.periodtracker.ui.designsystem.components.calendar.CalendarDayStyle
import com.ca.periodtracker.ui.designsystem.components.calendar.toDayStyle
import com.ca.periodtracker.ui.designsystem.components.topbar.AppTopBar
import com.ca.periodtracker.ui.designsystem.theme.Theme
import com.ca.periodtracker.ui.designsystem.utils.formatDate
import com.ca.periodtracker.ui.designsystem.utils.resourceId
import org.koin.compose.viewmodel.koinViewModel
import java.time.LocalDate
import java.time.YearMonth

@Composable
internal fun CalendarScreen() {
    val viewModel: CalendarViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var periodEditDate by rememberSaveable { mutableStateOf<LocalDate?>(null) }

    LaunchedEffect(viewModel, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.effect.collect { effect ->
                when (effect) {
                    is CalendarEffect.ShowPeriodEdit -> periodEditDate = effect.date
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

    periodEditDate?.let { date ->
        CalendarEditBottomSheet(
            initialState = BottomDialogViewState(
                selectedDate = date,
                currentDate = state.currentDate,
                periods = state.periods,
            ),
            onDismiss = { periodEditDate = null },
        )
    }
}

@Composable
private fun CalendarContent(
    state: CalendarViewState,
    onEvent: (CalendarEvent) -> Unit
) {
    val dayStyles = remember(state.calendarDays, state.periods, state.selectedMonth, state.currentDate) {
        state.calendarDays.associate { it.date to it.toDayStyle() }.toMutableMap().apply {
            val recordedRanges = state.periods.map { it.recordedDays(state.currentDate) }
            for (day in 1..state.selectedMonth.lengthOfMonth()) {
                val date = state.selectedMonth.atDay(day)
                if (recordedRanges.any { date in it }) put(date, CalendarDayStyle.RecordedPeriod)
            }
        }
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
