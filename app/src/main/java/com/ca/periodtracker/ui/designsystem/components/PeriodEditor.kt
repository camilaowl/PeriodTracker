package com.ca.periodtracker.feature.calendar.presentation.components.periodeditor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ca.periodtracker.R
import com.ca.periodtracker.feature.calendar.presentation.CalendarEvent
import com.ca.periodtracker.ui.calendar.CalendarUiState
import com.ca.periodtracker.ui.designsystem.components.DateSelectionSheet
import com.ca.periodtracker.ui.designsystem.utils.formatDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodEditor(state: CalendarUiState, onEvent: (CalendarEvent) -> Unit) {
    val editor = state.editor ?: return
    val picker = state.datePicker
    if (picker != null) {
        DateSelectionSheet(
            title = stringResource(if (picker.isPickingStart) R.string.start_date else R.string.end_date),
            date = picker.date,
            today = state.today,
            isSaving = false,
            error = null,
            onDateChange = { onEvent(CalendarEvent.SelectPickerDate(it)) },
            onConfirm = { onEvent(CalendarEvent.ConfirmPicker) },
            onDismiss = { onEvent(CalendarEvent.Dismiss) },
        )
    } else {
        val startDate = formatDate(editor.startDate)
        val endDate = editor.endDate?.let(::formatDate)
        val notSet = stringResource(R.string.not_set)
        val startDescription = stringResource(R.string.period_start_value, startDate)
        val endDescription = endDate?.let { stringResource(R.string.period_end_value, it) } ?: notSet
        val ongoingDescription = stringResource(R.string.ongoing_period)

        ModalBottomSheet(
            onDismissRequest = { onEvent(CalendarEvent.Dismiss) },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = stringResource(if (editor.periodId == 0L) R.string.add_period else R.string.edit_period),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(stringResource(R.string.start_date), style = MaterialTheme.typography.labelLarge)
                OutlinedButton(
                    onClick = { onEvent(CalendarEvent.PickField(true)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_start_date")
                        .semantics { contentDescription = startDescription },
                ) {
                    Text(startDate)
                }
                Text(stringResource(R.string.end_date), style = MaterialTheme.typography.labelLarge)
                OutlinedButton(
                    onClick = { onEvent(CalendarEvent.PickField(false)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_end_date")
                        .semantics { contentDescription = endDescription },
                ) {
                    Text(endDate ?: notSet)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = editor.endDate == null,
                        onCheckedChange = { onEvent(CalendarEvent.SetOngoing(it)) },
                        modifier = Modifier.semantics { contentDescription = ongoingDescription },
                    )
                    Text(ongoingDescription)
                }
                Text(stringResource(R.string.inclusive_end_hint), style = MaterialTheme.typography.bodySmall)
                Button(
                    onClick = { onEvent(CalendarEvent.Save) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.save))
                }
                if (editor.periodId > 0) {
                    TextButton(
                        onClick = { onEvent(CalendarEvent.RequestDelete) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(
                    onClick = { onEvent(CalendarEvent.Dismiss) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        }
    }

    if (state.deleteConfirmationOpen) {
        AlertDialog(
            onDismissRequest = { onEvent(CalendarEvent.CancelDelete) },
            title = { Text(stringResource(R.string.delete_period_title)) },
            text = { Text(stringResource(R.string.delete_period_message)) },
            confirmButton = {
                TextButton(onClick = { onEvent(CalendarEvent.ConfirmDelete) }) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(CalendarEvent.CancelDelete) }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}
