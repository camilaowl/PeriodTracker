package com.ca.periodtracker.ui.calendar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ca.periodtracker.R
import com.ca.periodtracker.navigation.LocalNavigator
import com.ca.periodtracker.ui.designsystem.components.Notice
import com.ca.periodtracker.ui.designsystem.components.calendar.Calendar
import com.ca.periodtracker.ui.designsystem.components.calendar.toDayStyle
import com.ca.periodtracker.ui.designsystem.components.topbar.AppTopBar
import com.ca.periodtracker.ui.designsystem.theme.Theme
import org.koin.compose.viewmodel.koinViewModel
import java.time.temporal.ChronoUnit

@Composable
internal fun CalendarScreen() {
    val viewModel: CalendarViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current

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
            CalendarContent(state = state, onEvent = viewModel::onEvent)
        }
    }
}

@Composable
fun CalendarContent(
    state: CalendarUiState,
    onEvent: (CalendarEvent) -> Unit,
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
        if (state.calendarDaysFailed) {
            Notice(stringResource(R.string.load_failed))
        }
        state.selectedPeriod?.let { period ->
            OutlinedButton(
                onClick = { onEvent(CalendarEvent.EditPeriod(period.id)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Theme.spacing.large, vertical = Theme.spacing.small),
            ) {
                Text(
                    text = stringResource(R.string.edit_period),
                )
            }
        }
    }
    state.periodEdit?.let { edit ->
        CalendarPeriodEditSheet(
            state = edit,
            selectedDate = state.selectedDate ?: edit.period.startDate,
            today = state.currentDate,
            onEvent = onEvent,
        )
    }
}
