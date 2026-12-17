package com.ca.periodtracker.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.ca.periodtracker.ui.designsystem.components.AppBottomSheet
import com.ca.periodtracker.ui.designsystem.components.DateSelectionContent
import com.ca.periodtracker.ui.designsystem.theme.EveTheme
import com.ca.periodtracker.ui.designsystem.theme.Theme
import com.ca.periodtracker.ui.designsystem.utils.formatDate
import com.ca.periodtracker.ui.designsystem.utils.resourceId
import java.time.LocalDate

@Composable
internal fun CalendarPeriodEditSheet(
    state: CalendarPeriodEditState,
    selectedDate: LocalDate,
    today: LocalDate,
    onEvent: (CalendarEvent) -> Unit,
) {
    val editor = state.dateEditor
    AppBottomSheet(
        onDismissRequest = { onEvent(CalendarEvent.DismissPeriodEdit) },
        dismissEnabled = editor?.isSaving != true,
        containerColor = Theme.colors.surface,
    ) {
        CalendarPeriodEditSheetContent(
            state = state,
            selectedDate = selectedDate,
            today = today,
            onEvent = onEvent,
        )
    }
}

@Composable
private fun CalendarPeriodEditSheetContent(
    state: CalendarPeriodEditState,
    selectedDate: LocalDate,
    today: LocalDate,
    onEvent: (CalendarEvent) -> Unit,
) {
    val editor = state.dateEditor
    if (editor == null) {
        PeriodEditOptions(
            period = state.period,
            selectedDate = selectedDate,
            onOptionClick = { onEvent(CalendarEvent.EditPeriodDate(it)) },
            onClose = { onEvent(CalendarEvent.DismissPeriodEdit) },
        )
    } else {
        val errorResource = when (val error = editor.error) {
            is CalendarPeriodEditError.InvalidDate -> error.validationError.resourceId()
            CalendarPeriodEditError.RecordUnavailable -> R.string.record_unavailable
            CalendarPeriodEditError.SaveFailed -> R.string.operation_failed
            null -> null
        }
        DateSelectionContent(
            title = stringResource(editor.field.titleResource),
            date = editor.date,
            today = today,
            isSaving = editor.isSaving,
            error = errorResource?.let { stringResource(it) },
            confirmLabel = stringResource(R.string.save),
            onDateChange = { onEvent(CalendarEvent.ChangePeriodEditDate(it)) },
            onConfirm = { onEvent(CalendarEvent.SavePeriodEditDate(it)) },
            onCancel = { onEvent(CalendarEvent.CancelPeriodEditDate) },
        )
    }
}

@Composable
private fun PeriodEditOptions(
    period: Period,
    selectedDate: LocalDate,
    onOptionClick: (CalendarPeriodDateField) -> Unit,
    onClose: () -> Unit,
) {
    val spacing = Theme.spacing
    val colors = Theme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = spacing.medium, end = spacing.medium, bottom = spacing.large),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = spacing.small, bottom = spacing.medium),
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
        PeriodDateOption(
            field = CalendarPeriodDateField.Start,
            value = formatDate(period.startDate),
            onClick = { onOptionClick(CalendarPeriodDateField.Start) },
        )
        HorizontalDivider(
            color = colors.surfaceContainer,
        )
        PeriodDateOption(
            field = CalendarPeriodDateField.End,
            value = period.endDate?.let { formatDate(it) } ?: stringResource(R.string.ongoing_period),
            onClick = { onOptionClick(CalendarPeriodDateField.End) },
        )
    }
}

@Composable
private fun PeriodDateOption(
    field: CalendarPeriodDateField,
    value: String,
    onClick: () -> Unit,
) {
    val colors = Theme.colors
    ListItem(
        modifier = Modifier.clickable(
            role = Role.Button,
            onClick = onClick,
        ),
        colors = ListItemDefaults.colors(
            containerColor = Color.Transparent,
        ),
        leadingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_calendar_outline),
                contentDescription = null,
                tint = colors.primary,
            )
        },
        headlineContent = {
            Text(
                text = stringResource(field.titleResource),
                style = Theme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
        },
        supportingContent = {
            Text(
                text = value,
                style = Theme.typography.bodyMedium,
                color = colors.onSurface.copy(alpha = Theme.alphas.subdued),
            )
        },
        trailingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = colors.onSurface.copy(alpha = Theme.alphas.disabled),
            )
        },
    )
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
                        state = CalendarPeriodEditState(period = period, dateEditor = editor),
                        selectedDate = period.startDate,
                        today = LocalDate.of(2026, 12, 22),
                        onEvent = {},
                    )
                }
            }
        }
    }
}
