package com.ca.periodtracker.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class CalendarColors(
    val recorded: Color,
    val onRecorded: Color,
    val predicted: Color,
    val fertile: Color,
    val ovulation: Color,
    val onLight: Color,
)

internal val LightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF99365D), onPrimary = Color.White,
    secondary = Color(0xFF176D65), onSecondary = Color.White,
    primaryContainer = Color(0xFFF9DCE7), onPrimaryContainer = Color(0xFF5F1A37),
    secondaryContainer = Color(0xFFD6F4EE), onSecondaryContainer = Color(0xFF0F4F49),
    background = Color(0xFFFFF8FA), surface = Color(0xFFFFF8FA),
    surfaceContainer = Color(0xFFF8EAF0), onSurface = Color(0xFF30232B),
    onSurfaceVariant = Color(0xFF6C535F),
)

internal val DarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFFF4A8C5), onPrimary = Color(0xFF57152F),
    secondary = Color(0xFF8AD5CC), onSecondary = Color(0xFF003B35),
    primaryContainer = Color(0xFF5F2942), onPrimaryContainer = Color(0xFFFFD8E7),
    secondaryContainer = Color(0xFF1C514B), onSecondaryContainer = Color(0xFFA5EEE5),
    background = Color(0xFF20191D), surface = Color(0xFF20191D),
    surfaceContainer = Color(0xFF30262D), onSurface = Color(0xFFF5E6EE),
    onSurfaceVariant = Color(0xFFD7C1CE),
)

internal fun calendarColors(dark: Boolean) = CalendarColors(
    recorded = Color(0xFFA13863),
    onRecorded = Color.White,
    predicted = Color(0xFFF9DCE7),
    fertile = Color(0xFFD6F4EE),
    ovulation = if (dark) Color(0xFF8AD5CC) else Color(0xFF107A74),
    onLight = Color(0xFF30232B),
)

internal val LocalPeriodTrackerColors = staticCompositionLocalOf<ColorScheme> {
    error("PeriodTrackerTheme must be provided")
}

internal val LocalCalendarColors = staticCompositionLocalOf<CalendarColors> {
    error("PeriodTrackerTheme must be provided")
}
