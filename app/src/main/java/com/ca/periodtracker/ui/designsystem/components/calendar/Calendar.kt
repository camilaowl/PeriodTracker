package com.ca.periodtracker.ui.designsystem.components.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ca.periodtracker.R
import com.ca.periodtracker.ui.designsystem.theme.EveTheme
import com.ca.periodtracker.ui.designsystem.theme.Theme
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale


@Composable
fun Calendar(
    month: YearMonth,
    dayStyles: Map<LocalDate, CalendarDayStyle>,
    onMonthChange: (YearMonth) -> Unit,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    locale: Locale = LocalConfiguration.current.locales[0] ?: Locale.ROOT,
) {
    val monthFormat = remember(locale) { DateTimeFormatter.ofPattern("LLLL yyyy", locale) }
    var selectedDate by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    val selectedDayBackground = Theme.colors.onSurface.copy(alpha = 0.24f)

    val firstWeekday = WeekFields.of(locale).firstDayOfWeek
    val leadingBlanks = (month.atDay(1).dayOfWeek.value - firstWeekday.value + 7) % 7
    val daysInMonth = month.lengthOfMonth()
    val weekCount = (leadingBlanks + daysInMonth + 6) / 7

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Theme.colors.surfaceVariant, Theme.shapes.twoWeekCalendar)
            .padding(
                horizontal = Theme.spacing.large,
                vertical = Theme.spacing.small + Theme.spacing.extraSmall,
            ),
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.small),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val previousMonth = stringResource(R.string.previous_month)
            TextButton(onClick = { onMonthChange(month.minusMonths(1)) }) {
                Text(
                    text = "‹",
                    modifier = Modifier.clearAndSetSemantics { contentDescription = previousMonth },
                    color = Theme.colors.onSurfaceVariant,
                    style = Theme.typography.headlineMedium,
                )
            }
            Text(
                text = month.format(monthFormat),
                modifier = Modifier.weight(1f),
                color = Theme.colors.onSurfaceVariant,
                style = Theme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            val nextMonth = stringResource(R.string.next_month)
            TextButton(onClick = { onMonthChange(month.plusMonths(1)) }) {
                Text(
                    text = "›",
                    modifier = Modifier.clearAndSetSemantics { contentDescription = nextMonth },
                    color = Theme.colors.onSurfaceVariant,
                    style = Theme.typography.headlineMedium,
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
                        val selected = date == selectedDate

                        CalendarDay(
                            weekday = date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale),
                            day = date.dayOfMonth,
                            dayStyle = dayStyle,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(Theme.shapes.small)
                                .background(if (selected) selectedDayBackground else Color.Transparent)
                                .selectable(selected = selected, role = Role.Button) {
                                    selectedDate = date
                                    onDayClick(date)
                                },
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Preview(name = "Month calendar", widthDp = 422, locale = "en")
@Composable
private fun CalendarPreview() {
    val sampleMonth = YearMonth.of(2026, 6)
    var month by remember { mutableStateOf(sampleMonth) }
    EveTheme {
        Calendar(
            month = month,
            dayStyles = mapOf(
                sampleMonth.atDay(2) to CalendarDayStyle.RecordedPeriod,
                sampleMonth.atDay(3) to CalendarDayStyle.EstimatedPeriod,
                sampleMonth.atDay(13) to CalendarDayStyle.FertileWindow,
                sampleMonth.atDay(14) to CalendarDayStyle.Ovulation,
                sampleMonth.atDay(29) to CalendarDayStyle.PredictedPeriod,
            ),
            onMonthChange = { month = it },
            onDayClick = {},
        )
    }
}
