package com.ca.periodtracker.feature.calendar.presentation.components.periodeditor

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ca.periodtracker.R
import com.ca.periodtracker.feature.calendar.presentation.CalendarEvent
import com.ca.periodtracker.feature.calendar.presentation.CalendarUiState
import com.ca.periodtracker.ui.designsystem.components.DateSelectionSheet
import com.ca.periodtracker.ui.designsystem.components.Notice
import com.ca.periodtracker.ui.designsystem.components.formatDate
import com.ca.periodtracker.ui.designsystem.components.resourceId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodEditor(state: CalendarUiState, onEvent: (CalendarEvent) -> Unit) {
    val editor = state.editor ?: return
    val startDescription = stringResource(R.string.period_start_value, formatDate(editor.startDate))
    val endDescription = editor.endDate?.let { stringResource(R.string.period_end_value,
        formatDate(it)
    ) } ?: stringResource(R.string.not_set)
    val ongoingDescription = stringResource(R.string.ongoing_period)
    if (state.pickingStart != null && state.pickerDate != null) {
        DateSelectionSheet(
            title = stringResource(if (state.pickingStart) R.string.start_date else R.string.end_date),
            date = state.pickerDate,
            today = state.today,
            isSaving = state.saving,
            error = null,
            onDateChange = { onEvent(CalendarEvent.SelectPickerDate(it)) },
            onConfirm = { onEvent(CalendarEvent.ConfirmPicker) },
            onDismiss = { onEvent(CalendarEvent.Dismiss) },
        )
    } else {
        ModalBottomSheet(onDismissRequest = { onEvent(CalendarEvent.Dismiss) }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(if (editor.periodId == 0L) R.string.add_period else R.string.edit_period), style = MaterialTheme.typography.titleLarge)
                state.notice?.let { Notice(stringResource(it)) }
                Text(stringResource(R.string.start_date), style = MaterialTheme.typography.labelLarge)
                OutlinedButton(enabled = !state.saving, onClick = { onEvent(CalendarEvent.PickField(true)) }, modifier = Modifier.fillMaxWidth().testTag("edit_start_date").semantics { contentDescription = startDescription }) { Text(
                    formatDate(editor.startDate)
                ) }
                Text(stringResource(R.string.end_date), style = MaterialTheme.typography.labelLarge)
                OutlinedButton(enabled = !state.saving, onClick = { onEvent(CalendarEvent.PickField(false)) }, modifier = Modifier.fillMaxWidth().testTag("edit_end_date").semantics { contentDescription = endDescription }) { Text(editor.endDate?.let(
                    ::formatDate
                ) ?: stringResource(R.string.not_set)) }
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Checkbox(checked = editor.endDate == null, enabled = !state.saving, onCheckedChange = { onEvent(CalendarEvent.SetOngoing(it)) }, modifier = Modifier.semantics { contentDescription = ongoingDescription })
                    Text(stringResource(R.string.ongoing_period))
                }
                editor.error?.let { Text(stringResource(it.resourceId()), color = MaterialTheme.colorScheme.error) }
                Text(stringResource(R.string.inclusive_end_hint), style = MaterialTheme.typography.bodySmall)
                if (state.saving) LinearProgressIndicator(Modifier.fillMaxWidth())
                Button(enabled = !state.saving, onClick = { onEvent(CalendarEvent.Save) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.save)) }
                if (editor.periodId > 0) TextButton(enabled = !state.saving, onClick = { onEvent(CalendarEvent.RequestDelete) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
                TextButton(enabled = !state.saving, onClick = { onEvent(CalendarEvent.Dismiss) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.cancel)) }
            }
        }
    }
    if (state.pendingDelete != null) AlertDialog(
        onDismissRequest = { if (!state.saving) onEvent(CalendarEvent.CancelDelete) },
        title = { Text(stringResource(R.string.delete_period_title)) },
        text = { Text(stringResource(R.string.delete_period_message)) },
        confirmButton = { TextButton(enabled = !state.saving, onClick = { onEvent(CalendarEvent.ConfirmDelete) }) { Text(stringResource(R.string.delete)) } },
        dismissButton = { TextButton(enabled = !state.saving, onClick = { onEvent(CalendarEvent.CancelDelete) }) { Text(stringResource(R.string.cancel)) } },
    )
}
