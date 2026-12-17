package com.ca.periodtracker.ui.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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
    ModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismiss() },
        sheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
        ),
    ) {
        DateSelectionContent(
            title = title,
            date = date,
            today = today,
            isSaving = isSaving,
            error = error,
            confirmLabel = stringResource(R.string.confirm_date),
            onDateChange = onDateChange,
            onConfirm = { onConfirm() },
            onCancel = onDismiss,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DateSelectionContent(
    title: String,
    date: LocalDate,
    today: LocalDate,
    isSaving: Boolean,
    error: String?,
    confirmLabel: String,
    onDateChange: (LocalDate) -> Unit,
    onConfirm: (LocalDate) -> Unit,
    onCancel: () -> Unit,
) {
    val selectable = remember(today) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = !pickerDate(utcTimeMillis).isAfter(today)
            override fun isSelectableYear(year: Int) = year <= today.year
        }
    }
    val picker = rememberDatePickerState(
        initialSelectedDateMillis = date.toPickerMillis(),
        yearRange = 1..9999,
        selectableDates = selectable,
    )
    LaunchedEffect(picker.selectedDateMillis) {
        picker.selectedDateMillis?.let(::pickerDate)?.takeIf { it != date }?.let(onDateChange)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
    ) {
        Text(
            text = title,
            modifier = Modifier.padding(horizontal = 24.dp),
            style = MaterialTheme.typography.titleLarge,
        )
        DatePicker(
            state = picker,
            showModeToggle = true,
            modifier = Modifier.testTag("date_picker"),
        )
        if (error != null) {
            Text(
                text = error,
                modifier = Modifier.padding(horizontal = 24.dp),
                color = MaterialTheme.colorScheme.error,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = onCancel,
                enabled = !isSaving,
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = stringResource(R.string.cancel),
                )
            }
            Button(
                onClick = { picker.selectedDateMillis?.let { onConfirm(pickerDate(it)) } },
                enabled = !isSaving && picker.selectedDateMillis != null,
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = confirmLabel,
                )
            }
        }
    }
}
