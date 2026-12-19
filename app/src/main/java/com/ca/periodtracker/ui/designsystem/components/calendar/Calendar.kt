package com.ca.periodtracker.ui.designsystem.components.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ca.periodtracker.R
import com.ca.periodtracker.ui.designsystem.theme.EveTheme
import com.ca.periodtracker.ui.designsystem.theme.Theme
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale


@Composable
fun Calendar(
    month: YearMonth,
    dayStyles: Map<LocalDate, CalendarDayStyle>,
    onNextMonth: () -> Unit,
    onPrevMonth: () -> Unit,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    locale: Locale = LocalConfiguration.current.locales[0] ?: Locale.ROOT,
    selectedDate: LocalDate? = null,
    selectedDays: Set<LocalDate> = emptySet(),
    enabledDays: Set<LocalDate>? = null,
) {
    val monthFormat = remember(locale) { DateTimeFormatter.ofPattern("LLLL yyyy", locale) }
    val dateFormat = remember(locale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale)
    }
    val spacing = Theme.spacing
    val colors = Theme.colors

    val firstWeekday = WeekFields.of(locale).firstDayOfWeek
    val leadingBlanks = (month.atDay(1).dayOfWeek.value - firstWeekday.value + 7) % 7
    val daysInMonth = month.lengthOfMonth()
    val weekCount = (leadingBlanks + daysInMonth + 6) / 7

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .padding(horizontal = spacing.large, vertical = spacing.medium),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val previousMonth = stringResource(R.string.previous_month)
            TextButton(
                onClick = { onPrevMonth() },
                modifier = Modifier.size(48.dp),
                contentPadding = PaddingValues(0.dp),
            ) {
                Text(
                    text = "‹",
                    modifier = Modifier.clearAndSetSemantics { contentDescription = previousMonth },
                    color = colors.onSurface,
                    style = Theme.typography.headlineSmall,
                )
            }
            Text(
                text = month.format(monthFormat),
                modifier = Modifier.weight(1f),
                color = colors.onSurface,
                style = Theme.typography.titleLarge,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            )
            val nextMonth = stringResource(R.string.next_month)
            TextButton(
                onClick = { onNextMonth() },
                modifier = Modifier.size(48.dp),
                contentPadding = PaddingValues(0.dp),
            ) {
                Text(
                    text = "›",
                    modifier = Modifier.clearAndSetSemantics { contentDescription = nextMonth },
                    color = colors.onSurface,
                    style = Theme.typography.headlineSmall,
                )
            }
        }

        Row(Modifier.fillMaxWidth().padding(vertical = spacing.small)) {
            repeat(7) { offset ->
                Text(
                    text = firstWeekday.plus(offset.toLong()).getDisplayName(TextStyle.SHORT, locale),
                    modifier = Modifier.weight(1f),
                    color = colors.onSurface,
                    style = Theme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        repeat(weekCount) { week ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { weekday ->
                    val dayOfMonth = week * 7 + weekday - leadingBlanks + 1
                    if (dayOfMonth in 1..daysInMonth) {
                        val date = month.atDay(dayOfMonth)
                        val dayStyle = dayStyles[date] ?: CalendarDayStyle.None
                        val selected = date == selectedDate || date in selectedDays

                        MonthCalendarDay(
                            day = date.dayOfMonth,
                            dateLabel = date.format(dateFormat),
                            dayStyle = dayStyle,
                            selected = selected,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 54.dp)
                                .clip(CircleShape)
                                .selectable(
                                    selected = selected,
                                    enabled = enabledDays == null || date in enabledDays,
                                    role = Role.Button,
                                ) {
                                    onDayClick(date)
                                },
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        CalendarLegend(Modifier.padding(top = spacing.small))
    }
}

@Composable
private fun MonthCalendarDay(
    day: Int,
    dateLabel: String,
    dayStyle: CalendarDayStyle,
    selected: Boolean,
    modifier: Modifier,
) {
    val colors = Theme.colors
    val markerColor = dayStyle.markerColor()
    val fill = when {
        dayStyle == CalendarDayStyle.PredictedPeriod -> markerColor.copy(alpha = 0.4f)
        dayStyle == CalendarDayStyle.None && selected -> colors.surfaceVariant.copy(alpha = 0.24f)
        else -> markerColor
    }
    val textColor = when (dayStyle) {
        CalendarDayStyle.RecordedPeriod -> colors.onRecorded
        CalendarDayStyle.PredictedPeriod -> colors.onPredicted
        CalendarDayStyle.FertileWindow -> colors.onSecondary
        else -> colors.onSurface
    }
    val selectionOutline = if (selected && dayStyle != CalendarDayStyle.None) {
        Modifier.border(1.dp, colors.onSurface, CircleShape)
    } else {
        Modifier
    }
    val predictedOutline = if (dayStyle == CalendarDayStyle.PredictedPeriod) {
        Modifier.predictedPeriodOutline(markerColor)
    } else {
        Modifier
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .widthIn(max = 40.dp)
                .aspectRatio(1f)
                .then(selectionOutline)
                .padding(2.dp)
                .background(fill, CircleShape)
                .then(predictedOutline),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = day.toString(),
                modifier = Modifier.clearAndSetSemantics { contentDescription = dateLabel },
                color = textColor,
                style = Theme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun CalendarLegend(modifier: Modifier) {
    val spacing = Theme.spacing
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(
            spacing.small + spacing.extraSmall,
            Alignment.CenterHorizontally,
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.extraSmall),
    ) {
        CalendarLegendItem(CalendarDayStyle.RecordedPeriod, stringResource(R.string.calendar_legend_period))
        CalendarLegendItem(CalendarDayStyle.PredictedPeriod, stringResource(R.string.calendar_legend_predicted))
        CalendarLegendItem(CalendarDayStyle.FertileWindow, stringResource(R.string.calendar_legend_fertile_window))
        CalendarLegendItem(CalendarDayStyle.Ovulation, stringResource(R.string.calendar_legend_ovulation))
    }
}

@Composable
private fun CalendarLegendItem(dayStyle: CalendarDayStyle, label: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Theme.spacing.extraSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).background(dayStyle.markerColor(), CircleShape))
        Text(
            text = label,
            color = Theme.colors.onSurface,
            style = Theme.typography.labelSmall,
        )
    }
}

@Preview(name = "Month calendar", widthDp = 390, locale = "en-rGB")
@Composable
private fun CalendarPreview() {
    val sampleMonth = YearMonth.of(2026, 12)
    var month by remember { mutableStateOf(sampleMonth) }
    var selectedDate by remember { mutableStateOf(sampleMonth.atDay(15)) }
    val dayStyles = remember(sampleMonth) {
        buildMap {
            (2..10).forEach { put(sampleMonth.atDay(it), CalendarDayStyle.RecordedPeriod) }
            listOf(18, 19, 20, 21, 22).forEach { put(sampleMonth.atDay(it), CalendarDayStyle.FertileWindow) }
            put(sampleMonth.atDay(24), CalendarDayStyle.Ovulation)
            (28..31).forEach { put(sampleMonth.atDay(it), CalendarDayStyle.PredictedPeriod) }
        }
    }
    EveTheme {
        Calendar(
            month = month,
            dayStyles = dayStyles,
            onNextMonth = { month = month.plusMonths(1) },
            onPrevMonth = { month = month.minusMonths(1) },
            onDayClick = { selectedDate = it },
            locale = Locale.UK,
            selectedDate = selectedDate,
        )
    }
}
