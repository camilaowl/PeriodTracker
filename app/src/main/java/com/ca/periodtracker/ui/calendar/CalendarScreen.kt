package com.ca.periodtracker.ui.calendar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ca.periodtracker.R
import com.ca.periodtracker.navigation.LocalNavigator
import com.ca.periodtracker.ui.designsystem.components.calendar.Calendar
import com.ca.periodtracker.ui.designsystem.components.calendar.CalendarDayStyle
import com.ca.periodtracker.ui.designsystem.components.topbar.AppTopBar
import org.koin.compose.viewmodel.koinViewModel
import java.time.LocalDate

@Composable
internal fun CalendarScreen(

) {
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
    Column() {
        Calendar(
            month = state.selectedMonth,
            dayStyles = mapOf<LocalDate, CalendarDayStyle>(),
            onMonthChange = {},
            onDayClick = { date ->
                onEvent(CalendarEvent.SelectDate(date))
            },

        )
    }
}
