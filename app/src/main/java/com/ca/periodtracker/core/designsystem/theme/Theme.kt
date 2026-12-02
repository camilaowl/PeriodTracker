package com.ca.periodtracker.core.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalContext

object Theme {
    val colors: ColorScheme
        @Composable @ReadOnlyComposable get() = LocalPeriodTrackerColors.current

    val typography: Typography
        @Composable @ReadOnlyComposable get() = LocalPeriodTrackerTypography.current

    val shapes: Shapes
        @Composable @ReadOnlyComposable get() = LocalPeriodTrackerShapes.current

    val calendar: CalendarColors
        @Composable @ReadOnlyComposable get() = LocalCalendarColors.current

    val spacing: PeriodTrackerSpacing
        @Composable @ReadOnlyComposable get() = LocalPeriodTrackerSpacing.current

    val elevations: PeriodTrackerElevations
        @Composable @ReadOnlyComposable get() = LocalPeriodTrackerElevations.current

    val alphas: PeriodTrackerAlphas
        @Composable @ReadOnlyComposable get() = LocalPeriodTrackerAlphas.current
}

@Composable
fun PeriodTrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colors = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if (darkTheme) DarkColors else LightColors

    CompositionLocalProvider(
        LocalPeriodTrackerColors provides colors,
        LocalPeriodTrackerTypography provides DefaultPeriodTrackerTypography,
        LocalPeriodTrackerShapes provides DefaultPeriodTrackerShapes,
        LocalCalendarColors provides calendarColors(darkTheme),
        LocalPeriodTrackerSpacing provides DefaultPeriodTrackerSpacing,
        LocalPeriodTrackerElevations provides DefaultPeriodTrackerElevations,
        LocalPeriodTrackerAlphas provides DefaultPeriodTrackerAlphas,
        content = content
    )
}
