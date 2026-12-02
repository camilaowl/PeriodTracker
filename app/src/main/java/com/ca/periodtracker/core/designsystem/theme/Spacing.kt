package com.ca.periodtracker.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class PeriodTrackerSpacing(
    val extraSmall: Dp = 4.dp,
    val small: Dp = 8.dp,
    val medium: Dp = 16.dp,
    val large: Dp = 24.dp,
    val extraLarge: Dp = 32.dp,
)

internal val DefaultPeriodTrackerSpacing = PeriodTrackerSpacing()

internal val LocalPeriodTrackerSpacing = staticCompositionLocalOf<PeriodTrackerSpacing> {
    error("PeriodTrackerTheme must be provided")
}
