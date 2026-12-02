package com.ca.periodtracker.core.designsystem.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.ca.periodtracker.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

fun LocalDate.toPickerMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
fun pickerDate(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateSelectionSheet(
    title: String,
    date: LocalDate,
    today: LocalDate,
    isSaving: Boolean,
    error: String?,
    onDateChange: (LocalDate) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val selectable = remember(today) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = !pickerDate(utcTimeMillis).isAfter(today)
            override fun isSelectableYear(year: Int) = year <= today.year
        }
    }
    val picker = rememberDatePickerState(initialSelectedDateMillis = date.toPickerMillis(), yearRange = 1..9999, selectableDates = selectable)
    LaunchedEffect(picker.selectedDateMillis) {
        picker.selectedDateMillis?.let(::pickerDate)?.takeIf { it != date }?.let(onDateChange)
    }
    ModalBottomSheet(onDismissRequest = { if (!isSaving) onDismiss() }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            Text(title, Modifier.padding(horizontal = 24.dp), style = MaterialTheme.typography.titleLarge)
            DatePicker(picker, showModeToggle = true, modifier = Modifier.testTag("date_picker"))
            error?.let { Text(it, Modifier.padding(horizontal = 24.dp), color = MaterialTheme.colorScheme.error) }
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onDismiss, enabled = !isSaving, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.cancel)) }
                Button(onClick = onConfirm, enabled = !isSaving && picker.selectedDateMillis != null, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.confirm_date)) }
            }
        }
    }
}
