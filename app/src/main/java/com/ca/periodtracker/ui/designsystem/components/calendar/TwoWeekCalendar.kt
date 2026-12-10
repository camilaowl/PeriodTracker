package com.ca.periodtracker.ui.designsystem.components.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ca.domain.model.CalendarDayInfo
import com.ca.domain.model.Period
import com.ca.periodtracker.R
import com.ca.periodtracker.ui.designsystem.theme.EveTheme
import com.ca.periodtracker.ui.designsystem.theme.Theme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun TwoWeekCalendar(
    days: List<CalendarDayInfo>,
    locale: Locale = LocalConfiguration.current.locales[0] ?: Locale.ROOT,
    modifier: Modifier = Modifier,
) {
    val accessibleDateFormat = remember(locale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Theme.colors.surfaceVariant,
                Theme.shapes.twoWeekCalendar
            )
            .padding(
                horizontal = Theme.spacing.large,
                vertical = Theme.spacing.small + Theme.spacing.extraSmall
            ),
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.small),
    ) {
        days.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { day ->
                    val date = day.date
                    CalendarDay(
                        weekday = date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale),
                        day = date.dayOfMonth,
                        dayStyle = day.toDayStyle(),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Preview(name = "Two week calendar", widthDp = 422, locale = "en")
@Composable
private fun TwoWeekCalendarPreview() {
    val firstDate = LocalDate.of(2026, 6, 1)
    val days = List(14) { offset ->
        val date = firstDate.plusDays(offset.toLong())
        CalendarDayInfo(
            date = date,
            cycleDay = null,
            actualPeriod = if (offset < 2) Period(startDate = firstDate, endDate = firstDate.plusDays(1)) else null,
            status = null,
            predictedPeriod = offset in 10..13,
            estimatedFertile = false,
            estimatedOvulation = false,
            predictedStart = offset == 10,
            uncertain = false,
        )
    }
    EveTheme {
        TwoWeekCalendar(days = days)
    }
}
