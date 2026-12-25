package com.danish.opendial.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val CallGreen = Color(0xFF16A34A)
val CallRed = Color(0xFFDC2626)
val StarAmber = Color(0xFFF59E0B)

private val LightColors = lightColorScheme(
    primary = Color(0xFF0B6E5B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFB8F1E3),
    onPrimaryContainer = Color(0xFF002118),
    secondary = Color(0xFF4D635C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCFE9DF),
    onSecondaryContainer = Color(0xFF0A1F1A),
    tertiary = Color(0xFF41617A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC6E7FF),
    onTertiaryContainer = Color(0xFF001E30),
    background = Color(0xFFF5FAF7),
    onBackground = Color(0xFF171D1B),
    surface = Color(0xFFFBFDFB),
    onSurface = Color(0xFF171D1B),
    surfaceVariant = Color(0xFFDCE5E0),
    onSurfaceVariant = Color(0xFF404944),
    outline = Color(0xFF707974),
    outlineVariant = Color(0xFFBFC9C3),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF0F6F3),
    surfaceContainer = Color(0xFFEAF1EE),
    surfaceContainerHigh = Color(0xFFE4ECE8),
    surfaceContainerHighest = Color(0xFFDEE7E3),
    surfaceBright = Color(0xFFFBFDFB),
    surfaceDim = Color(0xFFD6DFDB),
    inverseSurface = Color(0xFF2B322F),
    inverseOnSurface = Color(0xFFECF2EE),
    inversePrimary = Color(0xFF7ADBC4),
    scrim = Color(0xFF000000)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7ADBC4),
    onPrimary = Color(0xFF00382C),
    primaryContainer = Color(0xFF00513F),
    onPrimaryContainer = Color(0xFF9EF7DF),
    secondary = Color(0xFFB3CCC3),
    onSecondary = Color(0xFF1E352F),
    secondaryContainer = Color(0xFF344B44),
    onSecondaryContainer = Color(0xFFCFE9DF),
    tertiary = Color(0xFFA9CBE7),
    onTertiary = Color(0xFF0E344B),
    tertiaryContainer = Color(0xFF274B63),
    onTertiaryContainer = Color(0xFFC6E7FF),
    background = Color(0xFF0E1513),
    onBackground = Color(0xFFDDE4E0),
    surface = Color(0xFF0E1513),
    onSurface = Color(0xFFDDE4E0),
    surfaceVariant = Color(0xFF3F4945),
    onSurfaceVariant = Color(0xFFBFC9C3),
    outline = Color(0xFF89938D),
    outlineVariant = Color(0xFF3F4945),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    surfaceContainerLowest = Color(0xFF090F0D),
    surfaceContainerLow = Color(0xFF161D1B),
    surfaceContainer = Color(0xFF1A211F),
    surfaceContainerHigh = Color(0xFF252C2A),
    surfaceContainerHighest = Color(0xFF2F3634),
    surfaceBright = Color(0xFF343B39),
    surfaceDim = Color(0xFF0E1513),
    inverseSurface = Color(0xFFDDE4E0),
    inverseOnSurface = Color(0xFF2B322F),
    inversePrimary = Color(0xFF0B6E5B),
    scrim = Color(0xFF000000)
)

@Composable
fun OpenDialTheme(themeMode: String, content: @Composable () -> Unit) {
    val darkTheme = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
