package com.ca.periodtracker.feature.cycletracking.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ca.periodtracker.R
import com.ca.periodtracker.feature.cycletracking.domain.PeriodValidationError
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodEditor(state: PeriodEditorUiState, isSaving: Boolean, onEvent: (CycleTrackingEvent) -> Unit) {
    var pickingStart by remember { mutableStateOf<Boolean?>(null) }
    val ongoingLabel = stringResource(R.string.ongoing_period)
    AlertDialog(
        onDismissRequest = { if (!isSaving) onEvent(CycleTrackingEvent.CancelEditor) },
        title = { Text(stringResource(if (state.recordId == 0L) R.string.add_period else R.string.edit_period)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DateField(stringResource(R.string.start_date), state.startDate, isSaving) { pickingStart = true }
                DateField(stringResource(R.string.end_date), state.endDate, isSaving) { pickingStart = false }
                Row {
                    Checkbox(
                        modifier = Modifier.semantics { contentDescription = ongoingLabel },
                        checked = state.endDate == null,
                        enabled = !isSaving,
                        onCheckedChange = { ongoing -> onEvent(CycleTrackingEvent.SetEndDate(if (ongoing) null else state.startDate)) },
                    )
                    Text(stringResource(R.string.ongoing_period), modifier = Modifier.padding(top = 12.dp))
                }
                state.validationError?.let { Text(stringResource(it.resourceId()), color = MaterialTheme.colorScheme.error) }
                if (state.saveFailed) Text(stringResource(R.string.operation_failed), color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = { TextButton(enabled = !isSaving, onClick = { onEvent(CycleTrackingEvent.SavePeriod) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(enabled = !isSaving, onClick = { onEvent(CycleTrackingEvent.CancelEditor) }) { Text(stringResource(R.string.cancel)) } },
    )
    pickingStart?.let { start ->
        val date = if (start) state.startDate else state.endDate ?: state.startDate
        val picker = rememberDatePickerState(initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { pickingStart = null },
            confirmButton = {
                TextButton(onClick = {
                    picker.selectedDateMillis?.let { millis ->
                        val selected = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        onEvent(if (start) CycleTrackingEvent.SetStartDate(selected) else CycleTrackingEvent.SetEndDate(selected))
                    }
                    pickingStart = null
                }, enabled = picker.selectedDateMillis != null) { Text(stringResource(R.string.choose_date)) }
            },
            dismissButton = { TextButton(onClick = { pickingStart = null }) { Text(stringResource(R.string.cancel)) } },
        ) { DatePicker(state = picker) }
    }
}

@Composable
private fun DateField(label: String, date: LocalDate?, disabled: Boolean, onClick: () -> Unit) {
    Text(label, style = MaterialTheme.typography.labelLarge)
    OutlinedButton(enabled = !disabled, onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(date?.let(::formatDate) ?: stringResource(R.string.not_set))
    }
}

internal fun PeriodValidationError.resourceId(): Int = when (this) {
    PeriodValidationError.StartDateInFuture -> R.string.start_future_error
    PeriodValidationError.EndDateInFuture -> R.string.end_future_error
    PeriodValidationError.EndBeforeStart -> R.string.end_before_start_error
    PeriodValidationError.OverlapsExistingPeriod -> R.string.overlap_error
    PeriodValidationError.OngoingPeriodAlreadyExists -> R.string.existing_ongoing_error
}
