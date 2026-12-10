package com.ca.periodtracker.ui.designsystem.theme

import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalContext

object Theme {
    val colors: EveColors
        @Composable @ReadOnlyComposable get() = LocalEveColors.current

    val typography: Typography
        @Composable @ReadOnlyComposable get() = LocalPeriodTrackerTypography.current

    val shapes: Shapes
        @Composable @ReadOnlyComposable get() = LocalPeriodTrackerShapes.current

    val spacing: PeriodTrackerSpacing
        @Composable @ReadOnlyComposable get() = LocalPeriodTrackerSpacing.current

    val elevations: PeriodTrackerElevations
        @Composable @ReadOnlyComposable get() = LocalPeriodTrackerElevations.current

    val alphas: PeriodTrackerAlphas
        @Composable @ReadOnlyComposable get() = LocalPeriodTrackerAlphas.current
}

@Composable
fun PeriodTrackerTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkEveColors else LightEveColors

    CompositionLocalProvider(
        LocalEveColors provides colors,
        LocalPeriodTrackerTypography provides DefaultPeriodTrackerTypography,
        LocalPeriodTrackerShapes provides DefaultPeriodTrackerShapes,
        LocalPeriodTrackerSpacing provides DefaultPeriodTrackerSpacing,
        LocalPeriodTrackerElevations provides DefaultPeriodTrackerElevations,
        LocalPeriodTrackerAlphas provides DefaultPeriodTrackerAlphas,
        content = content
    )
}
