package com.ca.periodtracker.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

@Immutable
data class PeriodTrackerAlphas(
    val disabled: Float = 0.38f,
    val subdued: Float = 0.60f,
    val full: Float = 1f,
)

internal val DefaultPeriodTrackerAlphas = PeriodTrackerAlphas()

internal val LocalPeriodTrackerAlphas = staticCompositionLocalOf<PeriodTrackerAlphas> {
    error("PeriodTrackerTheme must be provided")
}
