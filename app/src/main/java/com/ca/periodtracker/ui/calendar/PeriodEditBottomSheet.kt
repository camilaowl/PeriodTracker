package com.ca.periodtracker.ui.calendar

import android.icu.text.DateFormat
import android.icu.util.TimeZone
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ca.domain.error.CalendarPeriodEditError
import com.ca.domain.model.Period
import com.ca.periodtracker.R
import com.ca.periodtracker.ui.calendar.periodeditbottomdialog.BottomDialogEvent
import com.ca.periodtracker.ui.designsystem.components.bottomsheetdialog.AppBottomSheet
import com.ca.periodtracker.ui.designsystem.components.calendar.Calendar
import com.ca.periodtracker.ui.designsystem.components.calendar.CalendarDayStyle
import com.ca.periodtracker.ui.designsystem.theme.EveTheme
import com.ca.periodtracker.ui.designsystem.theme.Theme
import com.ca.periodtracker.ui.designsystem.utils.formatDate
import com.ca.periodtracker.ui.designsystem.utils.resourceId
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.util.Date

@Composable
internal fun PeriodEditBottomSheet(
    dismissEnabled: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    AppBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        dismissEnabled = dismissEnabled,
        containerColor = Theme.colors.surface,
        dragHandle = {
            val description = stringResource(R.string.period_details_drag_handle)
            Box(
                modifier = Modifier
                    .padding(vertical = Theme.spacing.small + Theme.spacing.extraSmall)
                    .size(width = Theme.spacing.extraLarge, height = Theme.spacing.extraSmall)
                    .background(Theme.colors.onSurface.copy(alpha = 0.2f), CircleShape)
                    .semantics { contentDescription = description },
            )
        },
        content = content,
    )
}

@Composable
internal fun PeriodDaysCalendar(
    state: CalendarPeriodDaysEditState,
    selectedDate: LocalDate,
    isSaving: Boolean,
    error: CalendarPeriodEditError?,
    canSelectDay: (LocalDate) -> Boolean,
    onToggleDay: (LocalDate) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
) {
    var month by rememberSaveable(selectedDate) { mutableStateOf(YearMonth.from(selectedDate)) }
    val monthDays = remember(month) { (1..month.lengthOfMonth()).map(month::atDay) }
    val selectedDays = remember(monthDays, state) { monthDays.filter(state::isSelected).toSet() }
    val dayStyles = remember(selectedDays) {
        selectedDays.associateWith { CalendarDayStyle.RecordedPeriod }
    }
    val selectedRange = remember(state) { state.selectedRange }
    val errorResource = if (state.hasChanges && selectedRange == null) {
        R.string.period_days_selection_error
    } else {
        error?.messageResource
    }
    val spacing = Theme.spacing

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = spacing.large),
    ) {
        Text(
            text = stringResource(R.string.change_period_dates),
            modifier = Modifier.padding(horizontal = spacing.large).semantics { heading() },
            style = Theme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
        Calendar(
            month = month,
            dayStyles = dayStyles,
            onNextMonth = { if (!isSaving) month = month.plusMonths(1) },
            onPrevMonth = { if (!isSaving) month = month.minusMonths(1) },
            onDayClick = onToggleDay,
            selectedDays = selectedDays,
            enabledDays = if (isSaving) emptySet() else monthDays.filter(canSelectDay).toSet(),
        )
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
                enabled = !isSaving,
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = stringResource(R.string.cancel),
                )
            }
            Button(
                onClick = onSave,
                enabled = state.hasChanges && selectedRange != null && !isSaving,
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = stringResource(R.string.save),
                )
            }
        }
    }
}

@Composable
internal fun PeriodEditOptions(
    selectedDate: LocalDate,
    today: LocalDate,
    period: Period?,
    enabled: Boolean,
    error: CalendarPeriodEditError?,
    onEvent: (BottomDialogEvent) -> Unit,
) {
    val spacing = Theme.spacing
    val colors = Theme.colors
    val recordEvent = when {
        period == null -> BottomDialogEvent.StartPeriod
        period.isOngoing -> BottomDialogEvent.EndPeriod(period.id)
        else -> null
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.large)
            .padding(bottom = spacing.extraLarge),
    ) {
        Text(
            text = stringResource(R.string.period_details_title),
            modifier = Modifier.semantics { heading() },
            style = Theme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurface,
        )
        Text(
            text = formatDate(selectedDate),
            modifier = Modifier.padding(bottom = spacing.large),
            style = Theme.typography.bodyMedium,
            color = colors.onSurface.copy(alpha = Theme.alphas.subdued),
        )
        CalendarEditRow(
            title = stringResource(R.string.change_period_dates),
            value = period?.let { periodDatesLabel(it, today) },
            icon = R.drawable.ic_calendar_outline,
            enabled = period != null && enabled,
            onClick = { period?.let { onEvent(BottomDialogEvent.ChangePeriodDates(it)) } },
        )
        if (period != null) {
            HorizontalDivider(
                color = colors.surfaceContainer,
            )
            CalendarEditRow(
                title = stringResource(R.string.remove_period),
                value = stringResource(R.string.remove_period_description),
                icon = R.drawable.ic_trash_outline,
                enabled = enabled,
                destructive = true,
                onClick = { onEvent(BottomDialogEvent.RemovePeriod(period.id)) },
            )
        }
        if (recordEvent != null) {
            HorizontalDivider(
                color = colors.surfaceContainer,
            )
            CalendarEditRow(
                title = stringResource(
                    if (recordEvent is BottomDialogEvent.EndPeriod) R.string.set_period_ended else R.string.set_period_started,
                ),
                value = null,
                icon = R.drawable.ic_calendar,
                enabled = enabled && !selectedDate.isAfter(today),
                showChevron = false,
                onClick = { onEvent(recordEvent) },
            )
        }
        if (error != null) {
            Text(
                text = stringResource(error.messageResource),
                modifier = Modifier.padding(horizontal = spacing.medium),
                color = MaterialTheme.colorScheme.error,
                style = Theme.typography.bodyMedium,
            )
        }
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

@Composable
private fun periodDatesLabel(period: Period, today: LocalDate): String {
    val end = period.endDate ?: today
    if (period.startDate.year != end.year) {
        return stringResource(
            R.string.period_dates_range,
            formatDate(period.startDate),
            formatDate(end),
        )
    }

    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) {
        DateFormat.getInstanceForSkeleton("MMMd", locale).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }
    val startLabel = formatter.format(period.startDate.toUtcDate())
    if (period.startDate == end) return startLabel
    return stringResource(
        R.string.period_dates_range,
        startLabel,
        formatter.format(end.toUtcDate()),
    )
}

private fun LocalDate.toUtcDate(): Date = Date.from(atStartOfDay(ZoneOffset.UTC).toInstant())

internal val CalendarPeriodEditError.messageResource: Int
    get() = when (this) {
        is CalendarPeriodEditError.InvalidDate -> validationError.resourceId()
        CalendarPeriodEditError.RecordUnavailable -> R.string.record_unavailable
        CalendarPeriodEditError.SaveFailed -> R.string.operation_failed
        CalendarPeriodEditError.RemoveFailed -> R.string.remove_period_failed
    }

@OptIn(ExperimentalMaterial3Api::class)
@Preview(name = "Period edit options", widthDp = 390, heightDp = 800)
@Composable
private fun PeriodEditOptionsPreview() {
    val period = Period(
        id = 1L,
        startDate = LocalDate.of(2026, 12, 15),
    )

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
                    PeriodEditOptions(
                        selectedDate = period.startDate,
                        today = LocalDate.of(2026, 12, 20),
                        period = period,
                        enabled = true,
                        error = null,
                        onEvent = {},
                    )
                }
            }
        }
    }
}
