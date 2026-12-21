package com.ca.periodtracker.ui.calendar.periodeditbottomdialog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import com.ca.periodtracker.ui.calendar.PeriodDaysCalendar
import com.ca.periodtracker.ui.calendar.PeriodEditBottomSheet
import com.ca.periodtracker.ui.calendar.PeriodEditOptions
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun CalendarEditBottomSheet(
    initialState: BottomDialogViewState,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    key(initialState.selectedDate) {
        val viewModel: BottomDialogViewModel = koinViewModel(
            viewModelStoreOwner = rememberViewModelStoreOwner(),
            parameters = { parametersOf(initialState) },
        )
        val state by viewModel.state.collectAsStateWithLifecycle()
        val lifecycle = LocalLifecycleOwner.current.lifecycle
        val dismiss by rememberUpdatedState(onDismiss)

        LaunchedEffect(viewModel, lifecycle) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.dismissRequests.collect { dismiss() }
            }
        }

        CalendarEditBottomSheetContent(
            state = state,
            onEvent = viewModel::onEvent,
            modifier = modifier,
        )
    }
}

@Composable
private fun CalendarEditBottomSheetContent(
    state: BottomDialogViewState,
    onEvent: (BottomDialogEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val edit = state.periodEdit
    PeriodEditBottomSheet(
        dismissEnabled = !state.isSaving,
        onDismiss = { onEvent(BottomDialogEvent.Dismiss) },
        modifier = modifier,
    ) {
        if (edit != null) {
            PeriodDaysCalendar(
                state = edit.daysEditor,
                selectedDate = state.selectedDate,
                isSaving = state.isSaving,
                error = state.error,
                canSelectDay = { date -> state.canSelectDay(date, edit.period.id) },
                onToggleDay = { date -> onEvent(BottomDialogEvent.ToggleDay(date)) },
                onSave = { onEvent(BottomDialogEvent.SaveDates) },
                onCancel = { onEvent(BottomDialogEvent.CancelEdit) },
            )
        } else {
            PeriodEditOptions(
                selectedDate = state.selectedDate,
                today = state.currentDate,
                period = state.selectedPeriod,
                enabled = !state.isSaving,
                error = state.error,
                onEvent = onEvent,
            )
        }
    }
}
