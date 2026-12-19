package com.ca.periodtracker.ui.calendar

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ca.domain.model.Period
import com.ca.periodtracker.R
import com.ca.periodtracker.ui.designsystem.components.bottomsheetdialog.AppBottomSheet
import com.ca.periodtracker.ui.designsystem.components.DateSelectionContent
import com.ca.periodtracker.ui.designsystem.components.calendar.Calendar
import com.ca.periodtracker.ui.designsystem.components.calendar.CalendarDayStyle
import com.ca.periodtracker.ui.designsystem.theme.EveTheme
import com.ca.periodtracker.ui.designsystem.theme.Theme
import com.ca.periodtracker.ui.designsystem.utils.formatDate
import com.ca.periodtracker.ui.designsystem.utils.resourceId
import java.time.LocalDate
import java.time.YearMonth

@Composable
internal fun PeriodEditBottomSheet(
    state: CalendarPeriodEditState,
    selectedDate: LocalDate,
    today: LocalDate,
    onDismiss: () -> Unit,
    onSaveDays: () -> Unit,
    onDateChange: (LocalDate) -> Unit,
    onSaveDate: (LocalDate) -> Unit,
    onCancelDateEdit: () -> Unit,
) {
    val editor = state.dateEditor
    AppBottomSheet(
        onDismissRequest = onDismiss,
        dismissEnabled = editor?.isSaving != true && state.daysEditor?.isSaving != true,
        containerColor = Theme.colors.surface,
    ) {
        CalendarPeriodEditSheetContent(
            state = state,
            selectedDate = selectedDate,
            today = today,
            onDismiss = onDismiss,
            onSaveDays = onSaveDays,
            onDateChange = onDateChange,
            onSaveDate = onSaveDate,
            onCancelDateEdit = onCancelDateEdit,
        )
    }
}

@Composable
private fun CalendarPeriodEditSheetContent(
    state: CalendarPeriodEditState,
    selectedDate: LocalDate,
    today: LocalDate,
    onDismiss: () -> Unit,
    onSaveDays: () -> Unit,
    onDateChange: (LocalDate) -> Unit,
    onSaveDate: (LocalDate) -> Unit,
    onCancelDateEdit: () -> Unit,
) {
    val editor = state.dateEditor
    val daysEditor = state.daysEditor
    var month by rememberSaveable(selectedDate) { mutableStateOf(YearMonth.from(selectedDate)) }
    if (editor == null) {
        PeriodEditOptions(
            selectedDate = selectedDate,
            closeEnabled = daysEditor?.isSaving != true,
            onClose = onDismiss,
        ) {
            if (daysEditor != null) {
                PeriodDaysCalendar(
                    state = daysEditor,
                    month = month,
                    onNextMonth = {},
                    onPrevMonth = {},
                    onSave = onSaveDays,
                    onCancel = onDismiss,
                )
            }
        }
    } else {
        DateSelectionContent(
            title = stringResource(editor.field.titleResource),
            date = editor.date,
            today = today,
            isSaving = editor.isSaving,
            error = editor.error?.messageResource?.let { stringResource(it) },
            confirmLabel = stringResource(R.string.save),
            onDateChange = onDateChange,
            onConfirm = onSaveDate,
            onCancel = onCancelDateEdit,
        )
    }
}

@Composable
private fun PeriodDaysCalendar(
    state: CalendarPeriodDaysEditState,
    month: YearMonth,
    onNextMonth: () -> Unit,
    onPrevMonth: () -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
) {
    val recordedDays = remember(month, state.recordedDays) {
        (1..month.lengthOfMonth())
            .map(month::atDay)
            .filter { it in state.recordedDays }
            .toSet()
    }
    val selectedDays = remember(recordedDays, state.deselectedDays) {
        recordedDays - state.deselectedDays
    }
    val dayStyles = remember(selectedDays) {
        selectedDays.associateWith { CalendarDayStyle.RecordedPeriod }
    }
    val hasChanges = state.deselectedDays.isNotEmpty()
    val canSave = remember(state.recordedDays, state.deselectedDays) { state.selectedRange != null }
    val spacing = Theme.spacing

    Calendar(
        month = month,
        dayStyles = dayStyles,
        onNextMonth = {},
        onPrevMonth = {},
        onDayClick = {},
        selectedDays = selectedDays,
        enabledDays = if (state.isSaving) emptySet() else recordedDays,
    )
    val errorResource = if (hasChanges && !canSave) {
        R.string.period_days_selection_error
    } else {
        state.error?.messageResource
    }
    if (errorResource != null) {
        Text(
            text = stringResource(errorResource),
            modifier = Modifier.padding(horizontal = spacing.large),
            color = MaterialTheme.colorScheme.error,
            style = Theme.typography.bodyMedium,
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.large, vertical = spacing.small),
        horizontalArrangement = Arrangement.spacedBy(spacing.small),
    ) {
        OutlinedButton(
            onClick = onCancel,
            enabled = !state.isSaving,
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = stringResource(R.string.cancel),
            )
        }
        Button(
            onClick = onSave,
            enabled = hasChanges && canSave && !state.isSaving,
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = stringResource(R.string.save),
            )
        }
    }
}

@Composable
private fun PeriodEditOptions(
    selectedDate: LocalDate,
    closeEnabled: Boolean,
    onClose: () -> Unit,
    calendar: @Composable () -> Unit,
) {
    val spacing = Theme.spacing
    val colors = Theme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = spacing.large),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = spacing.medium + spacing.small, end = spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = stringResource(R.string.edit_period),
                    style = Theme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                Text(
                    text = formatDate(selectedDate),
                    style = Theme.typography.bodyMedium,
                    color = colors.onSurface.copy(alpha = Theme.alphas.subdued),
                )
            }
            IconButton(
                onClick = onClose,
                enabled = closeEnabled,
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(colors.surfaceVariant.copy(alpha = 0.2f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.close),
                        modifier = Modifier.size(16.dp),
                        tint = colors.primary,
                    )
                }
            }
        }
        calendar()
    }
}

@Composable
internal fun CalendarEditRow(
    title: String,
    value: String?,
    @DrawableRes icon: Int,
    enabled: Boolean,
    destructive: Boolean = false,
    showChevron: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = Theme.colors
    val disabledColor = colors.onSurface.copy(alpha = Theme.alphas.disabled)
    val iconColor = if (destructive) MaterialTheme.colorScheme.error else colors.primary
    val titleColor = when {
        !enabled -> disabledColor
        destructive -> iconColor
        else -> colors.onSurface
    }
    ListItem(
        modifier = Modifier.clickable(
            enabled = enabled,
            role = Role.Button,
            onClick = onClick,
        ),
        colors = ListItemDefaults.colors(
            containerColor = Color.Transparent,
        ),
        leadingContent = {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = if (enabled) iconColor else disabledColor,
            )
        },
        headlineContent = {
            Text(
                text = title,
                style = Theme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = titleColor,
            )
        },
        supportingContent = value?.let {
            {
                Text(
                    text = it,
                    style = Theme.typography.bodySmall,
                    color = colors.onSurface.copy(alpha = Theme.alphas.subdued),
                )
            }
        },
        trailingContent = if (showChevron) {
            {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = disabledColor,
                )
            }
        } else null,
    )
}

internal val CalendarPeriodEditError.messageResource: Int
    get() = when (this) {
        is CalendarPeriodEditError.InvalidDate -> validationError.resourceId()
        CalendarPeriodEditError.RecordUnavailable -> R.string.record_unavailable
        CalendarPeriodEditError.SaveFailed -> R.string.operation_failed
    }

private val CalendarPeriodDateField.titleResource: Int
    get() = when (this) {
        CalendarPeriodDateField.Start -> R.string.edit_start_date
        CalendarPeriodDateField.End -> R.string.edit_end_date
    }

@Preview(name = "Period edit options", widthDp = 390, heightDp = 800)
@Composable
private fun PeriodEditOptionsPreview() {
    PeriodEditSheetPreview(
        field = null,
    )
}

@Preview(name = "Edit period start date", widthDp = 390, heightDp = 800)
@Composable
private fun PeriodStartDatePreview() {
    PeriodEditSheetPreview(
        field = CalendarPeriodDateField.Start,
    )
}

@Preview(name = "Edit period end date", widthDp = 390, heightDp = 800)
@Composable
private fun PeriodEndDatePreview() {
    PeriodEditSheetPreview(
        field = CalendarPeriodDateField.End,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeriodEditSheetPreview(field: CalendarPeriodDateField?) {
    val period = Period(
        id = 1L,
        startDate = LocalDate.of(2026, 12, 15),
        endDate = LocalDate.of(2026, 12, 20),
    )
    val editor = field?.let {
        CalendarPeriodDateEditState(
            field = it,
            date = when (it) {
                CalendarPeriodDateField.Start -> period.startDate
                CalendarPeriodDateField.End -> requireNotNull(period.endDate)
            },
        )
    }

    EveTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f)),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter),
                shape = BottomSheetDefaults.ExpandedShape,
                color = Theme.colors.surface,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    BottomSheetDefaults.DragHandle()
                    CalendarPeriodEditSheetContent(
                        state = CalendarPeriodEditState(
                            period = period,
                            dateEditor = editor,
                            daysEditor = CalendarPeriodDaysEditState(
                                recordedDays = period.startDate..requireNotNull(period.endDate),
                            ),
                        ),
                        selectedDate = period.startDate,
                        today = LocalDate.of(2026, 12, 22),
                        onDismiss = {},
                        onSaveDays = {},
                        onDateChange = {},
                        onSaveDate = {},
                        onCancelDateEdit = {},
                    )
                }
            }
        }
    }
}
