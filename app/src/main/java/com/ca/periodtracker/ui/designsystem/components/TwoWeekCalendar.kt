package com.ca.periodtracker.ui.designsystem.components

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
import com.ca.periodtracker.R
import com.ca.periodtracker.ui.designsystem.theme.PeriodTrackerTheme
import com.ca.periodtracker.ui.designsystem.theme.Theme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

enum class PeriodDayStyle { Recorded, Predicted }

private val PanelColor = Color(0xFF163454)
private val WeekdayColor = Color(0xFFB8CCE0)
private val DateColor = Color(0xFFE8F2FB)
private val RecordedColor = Color(0xFF087F80)
private val PredictedColor = Color(0xFF63DAD8)

fun twoWeekStart(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

/** Shows the week containing [weekOf], starting on Monday, followed by the next week. */
@Composable
fun TwoWeekCalendar(
    weekOf: LocalDate,
    periodDays: Map<LocalDate, PeriodDayStyle>,
    modifier: Modifier = Modifier,
) {
    val firstDate = twoWeekStart(weekOf)
    val locale = LocalConfiguration.current.locales[0] ?: Locale.ROOT
    val accessibleDateFormat = remember(locale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale)
    }
    val spacing = Theme.spacing

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(PanelColor, Theme.shapes.small)
            .padding(horizontal = spacing.large, vertical = spacing.small + spacing.extraSmall),
        verticalArrangement = Arrangement.spacedBy(spacing.small),
    ) {
        repeat(2) { week ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { day ->
                    val date = firstDate.plusDays((week * 7 + day).toLong())
                    TwoWeekCalendarDay(
                        weekday = date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale),
                        dateNumber = date.dayOfMonth,
                        accessibleDate = date.format(accessibleDateFormat),
                        periodStyle = periodDays[date],
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun TwoWeekCalendarDay(
    weekday: String,
    dateNumber: Int,
    accessibleDate: String,
    periodStyle: PeriodDayStyle?,
    modifier: Modifier,
) {
    val status = when (periodStyle) {
        PeriodDayStyle.Recorded -> stringResource(R.string.recorded_period)
        PeriodDayStyle.Predicted -> stringResource(R.string.predicted_period)
        null -> null
    }
    val description = if (status == null) accessibleDate else "$accessibleDate, $status"
    val pillModifier = when (periodStyle) {
        PeriodDayStyle.Recorded -> Modifier.background(RecordedColor, CircleShape)
        PeriodDayStyle.Predicted -> Modifier.predictedPeriodOutline()
        null -> Modifier
    }
    val dateColor = when (periodStyle) {
        PeriodDayStyle.Recorded -> Color.White
        PeriodDayStyle.Predicted -> PredictedColor
        null -> DateColor
    }

    Column(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.extraSmall),
    ) {
        Text(
            text = weekday,
            color = WeekdayColor,
            style = Theme.typography.labelSmall,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Theme.spacing.extraSmall)
                .heightIn(min = 26.dp)
                .then(pillModifier)
                .padding(vertical = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = dateNumber.toString(),
                color = dateColor,
                style = Theme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

private fun Modifier.predictedPeriodOutline(): Modifier = drawWithCache {
    val strokeWidth = 1.dp.toPx()
    val inset = strokeWidth / 2
    val stroke = Stroke(
        width = strokeWidth,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx())),
    )
    onDrawBehind {
        if (size.minDimension > strokeWidth) {
            drawRoundRect(
                color = PredictedColor,
                topLeft = Offset(inset, inset),
                size = Size(size.width - strokeWidth, size.height - strokeWidth),
                cornerRadius = CornerRadius(size.minDimension / 2 - inset),
                style = stroke,
            )
        }
    }
}

@Preview(name = "Two week calendar", widthDp = 422, locale = "en")
@Composable
private fun TwoWeekCalendarPreview() {
    val firstDate = LocalDate.of(2026, 6, 1)
    val periodDays = buildMap {
        for (day in 1..2) put(firstDate.withDayOfMonth(day), PeriodDayStyle.Recorded)
        for (day in 11..14) put(firstDate.withDayOfMonth(day), PeriodDayStyle.Predicted)
    }
    PeriodTrackerTheme {
        TwoWeekCalendar(weekOf = firstDate, periodDays = periodDays)
    }
}
