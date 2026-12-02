package com.ca.periodtracker.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

internal val DefaultPeriodTrackerShapes = Shapes(
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
)

internal val LocalPeriodTrackerShapes = staticCompositionLocalOf<Shapes> {
    error("PeriodTrackerTheme must be provided")
}
