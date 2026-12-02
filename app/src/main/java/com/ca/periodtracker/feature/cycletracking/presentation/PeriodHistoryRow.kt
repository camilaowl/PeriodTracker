package com.ca.periodtracker.feature.cycletracking.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.ca.periodtracker.R
import com.ca.periodtracker.core.model.PeriodRecord

@Composable
fun PeriodHistoryRow(record: PeriodRecord, isSaving: Boolean, onEvent: (CycleTrackingEvent) -> Unit) {
    OutlinedCard(Modifier.fillMaxWidth().testTag("history-${record.id}")) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(formatDate(record.startDate), style = MaterialTheme.typography.titleMedium)
            Text(record.endDate?.let { stringResource(R.string.ends_on, formatDate(it)) } ?: stringResource(R.string.ongoing_period))
            record.bleedingDays?.let { Text(pluralStringResource(R.plurals.bleeding_duration, it, it)) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (record.isOngoing) TextButton(enabled = !isSaving, onClick = { onEvent(CycleTrackingEvent.FinishPeriod(record.id)) }) { Text(stringResource(R.string.finish_period)) }
                TextButton(enabled = !isSaving, onClick = { onEvent(CycleTrackingEvent.EditPeriod(record.id)) }) { Text(stringResource(R.string.edit_period)) }
                TextButton(enabled = !isSaving, onClick = { onEvent(CycleTrackingEvent.RequestDelete(record.id)) }) { Text(stringResource(R.string.delete)) }
            }
        }
    }
}
