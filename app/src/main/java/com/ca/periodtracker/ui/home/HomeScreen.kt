package com.ca.periodtracker.ui.home

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ca.domain.model.CyclePhase
import com.ca.periodtracker.R
import com.ca.periodtracker.navigation.LocalNavigator
import com.ca.periodtracker.ui.designsystem.components.InfoCard
import com.ca.periodtracker.ui.designsystem.components.TwoWeekCalendar
import com.ca.periodtracker.ui.designsystem.components.buttons.PeriodStartsEndButton
import com.ca.periodtracker.ui.designsystem.components.formatDate
import com.ca.periodtracker.ui.designsystem.components.topbar.AppTopBar
import com.ca.periodtracker.ui.designsystem.theme.Theme
import org.koin.compose.viewmodel.koinViewModel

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

    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.today),
                onSettingsClick = navigator::openSettings,
                containerColor = Color(0xFF163454),
                contentColor = Color.White
            )
        }
    ) { padding ->
        HomeContent(
            state = state,
            onEvent = viewModel::onEvent,
            innerPadding = padding,
        )
    }
}

@Composable
fun HomeContent(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
    innerPadding: PaddingValues,
) {
    val spacing = Theme.spacing
    val ongoing = state.currentCycle?.period?.isOngoing == true

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding),
    ) {
        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight),
            ) {
                if (state.calendarDays.isNotEmpty()) {
                    TwoWeekCalendar(days = state.calendarDays)
                }
                Spacer(Modifier.weight(1f))
                HomeCycleInfo(
                    state = state,
                    modifier = Modifier.padding(spacing.medium),
                )
                Spacer(Modifier.weight(1f))
            }
        }

        PeriodStartsEndButton(
            ongoing = ongoing,
            enabled = true,
            onClick = { onEvent(if (ongoing) HomeEvent.PeriodEnds else HomeEvent.PeriodStarts) },
            modifier = Modifier.padding(spacing.medium),
        )
    }
}

@Composable
private fun HomeCycleInfo(state: HomeUiState, modifier: Modifier = Modifier) {
    val cycle = state.currentCycle ?: return

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Theme.spacing.small)) {
        val phase = when (cycle.phase) {
            CyclePhase.MENSTRUAL -> R.string.status_menstruation
            CyclePhase.FOLLICULAR -> R.string.estimated_follicular_phase
            CyclePhase.OVULATORY -> R.string.status_ovulation
            CyclePhase.LUTEAL -> R.string.estimated_luteal_phase
            CyclePhase.UNKNOWN -> R.string.not_set
        }
        Text(
            text = stringResource(R.string.cycle_day, state.cycleDay ?: cycle.dayNumber),
            style = MaterialTheme.typography.headlineSmall,
        )
        InfoCard(
            title = stringResource(R.string.cycle_phase),
            value = stringResource(phase),
            icon = R.drawable.ic_sprout,
        )
        state.prediction?.estimatedOvulationDate?.let { date ->
            InfoCard(
                title = stringResource(R.string.expected_ovulation),
                value = formatDate(date),
                icon = R.drawable.ic_ovulation,
            )
        }
        state.prediction?.expectedPeriod?.let { period ->
            InfoCard(
                title = stringResource(R.string.next_period),
                value = formatDate(period.startDate),
                icon = R.drawable.ic_calendar_outline,
            )
        }
    }
}
