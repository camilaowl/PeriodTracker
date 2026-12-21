package com.ca.periodtracker.ui.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

@Immutable
data class EveShapes(
    val small: Shape,
    val medium: Shape,
    val large: Shape,
    val twoWeekCalendar: Shape
)

internal val DefaultEveShapes = EveShapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    twoWeekCalendar = RoundedCornerShape(topStart = 0.dp, topEnd = 0.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
)

internal val LocalEveShapes = staticCompositionLocalOf<EveShapes> {
    error("No EveShapes provided")
}
