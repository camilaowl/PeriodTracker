package com.ca.periodtracker.ui.designsystem.components.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ca.periodtracker.ui.designsystem.theme.Theme


@Composable
fun CalendarDay(
    weekday: String,
    day: Int,
    dayStyle: CalendarDayStyle,
    modifier: Modifier = Modifier
) {
    val markerColor = dayStyle.markerColor()
    val dayModifier = when (dayStyle) {
        CalendarDayStyle.PredictedPeriod -> Modifier.predictedPeriodOutline(markerColor)
        CalendarDayStyle.None -> Modifier
        else -> Modifier.background(markerColor, CircleShape)
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.extraSmall),
    ) {
        Text(
            text = weekday,
            color = Theme.colors.onPrimary,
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
                .then(dayModifier)
                .padding(vertical = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = day.toString(),
                color = Theme.colors.onPrimary,
                style = Theme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun CalendarDayStyle.markerColor(): Color {
    val colors = Theme.colors
    return when (this) {
        CalendarDayStyle.RecordedPeriod -> colors.recorded
        CalendarDayStyle.EstimatedPeriod -> colors.recorded.copy(alpha = 0.5f)
        CalendarDayStyle.PredictedPeriod -> colors.predicted
        CalendarDayStyle.FertileWindow -> colors.fertileWindow
        CalendarDayStyle.Ovulation -> colors.ovulation
        CalendarDayStyle.None -> Color.Transparent
    }
}

internal fun Modifier.predictedPeriodOutline(color: Color): Modifier = drawWithCache {
    val strokeWidth = 1.dp.toPx()
    val inset = strokeWidth / 2
    val stroke = Stroke(
        width = strokeWidth,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx())),
    )
    onDrawBehind {
        if (size.minDimension > strokeWidth) {
            drawRoundRect(
                color = color,
                topLeft = Offset(inset, inset),
                size = Size(size.width - strokeWidth, size.height - strokeWidth),
                cornerRadius = CornerRadius(size.minDimension / 2 - inset),
                style = stroke,
            )
        }
    }
}
