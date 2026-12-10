package com.ca.periodtracker.ui.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val Purple200 = Color(0xFFBB86FC)
val Purple500 = Color(0xFF6200EE)
val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)

val Blue100 = Color(0xFFBBDEFB)
val Green100 = Color(0xFFC8E6C9)
val Orange100 = Color(0xFFFFE0B2)
val Pink100 = Color(0xFFF8BBD0)
val Grey100 = Color(0xFFF5F5F5)
val Purple100 = Color(0xFFE1BEE7)

val Grey800 = Color(0xFF424242)
val Black = Color(0xFF000000)
val White = Color(0xFFFFFFFF)
val DeepPurple200 = Color(0xFFb39ddb)
val DarkRed = Color(0xFFCF6679)
val Grey50 = Color(0xFFFAFAFA)
val Grey900 = Color(0xFF212121)
val blueGrey600 = Color(0xFF546E7A)
val blueGrey400 = Color(0xFF78909C)

val Orange800 = Color(0xFFEF6C00)
val Orange900 = Color(0xFFE65100)
val DeepOrange900 = Color(0xFFBF360C)

val Indigo50 = Color(0xFFE8EAF6)
val Indigo100 = Color(0xFFC5CAE9)
val Indigo200 = Color(0xFF9FA8DA)
val Indigo300 = Color(0xFF7986CB)
val Indigo400 = Color(0xFF5C6BC0)
val Indigo500 = Color(0xFF3F51B5)
val Indigo600 = Color(0xFF3949AB)
val Indigo700 = Color(0xFF303F9F)
val Indigo800 = Color(0xFF283593)
val Indigo900 = Color(0xFF1A237E)
val IndigoA100 = Color(0xFF8C9EFF)
val IndigoA200 = Color(0xFF536DFE)
val IndigoA400 = Color(0xFF3D5AFE)
val IndigoA700 = Color(0xFF304FFE)

@Immutable
data class EveColors(
    val background: Color,
    val primary: Color,
    val secondary: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val error:Color,
    val primaryContainer: Color,
    val secondaryContainer: Color,
    val surfaceContainer: Color,
    val onBackground: Color,
    val onPrimary: Color,
    val onSecondary: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val onError: Color,
    val recorded: Color,
    val onRecorded: Color,
    val predicted: Color,
    val onPredicted: Color,
    val fertileWindow: Color,
    val ovulation: Color
)

internal val LightEveColors = EveColors(
    background = Grey100,
    primary = Purple500,
    secondary = Green100,
    surface = White,
    surfaceVariant = Indigo200,
    error = DarkRed,
    primaryContainer = Purple200,
    secondaryContainer = Green100,
    surfaceContainer = Grey100,
    onBackground = Grey900,
    onPrimary = White,
    onSecondary = Grey900,
    onSurface = Grey900,
    onSurfaceVariant = Black,
    onError = White,
    recorded = Orange800,
    onRecorded = Black,
    predicted = Blue100,
    onPredicted = Grey900,
    fertileWindow = Green100,
    ovulation = Pink100
)

internal val DarkEveColors = EveColors(
    background = Grey100,
    primary = Purple500,
    secondary = Green100,
    surface = White,
    surfaceVariant = Indigo400,
    error = DarkRed,
    primaryContainer = Purple200,
    secondaryContainer = Green100,
    surfaceContainer = Grey100,
    onBackground = Grey900,
    onPrimary = White,
    onSecondary = Grey900,
    onSurface = Grey900,
    onSurfaceVariant = White,
    onError = White,
    recorded = DeepOrange900,
    onRecorded = White,
    predicted = Blue100,
    onPredicted = Grey900,
    fertileWindow = Green100,
    ovulation = Pink100
)

internal val LocalEveColors = staticCompositionLocalOf<EveColors> {
    error("No EveColors provided")
}
