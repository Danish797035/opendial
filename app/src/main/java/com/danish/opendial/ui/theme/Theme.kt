package com.danish.opendial.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val CallGreen = Color(0xFF439546)
val CallRed = Color(0xFFE53935)
val StarAmber = Color(0xFFF59E0B)
val BrandPink = Color(0xFFFF365A)
val MissedRed = Color(0xFFE0230E)
val OutgoingGreen = Color(0xFF2E9E5B)

private val LightColors = lightColorScheme(
    primary = Color(0xFFFF365A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFD6DE),
    onPrimaryContainer = Color(0xFF3F0012),
    secondary = Color(0xFF8E4B5B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDCE3),
    onSecondaryContainer = Color(0xFF3A0715),
    tertiary = Color(0xFF6C5CA8),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE8DEFF),
    onTertiaryContainer = Color(0xFF23105B),
    background = Color(0xFFFBFBFB),
    onBackground = Color(0xFF111111),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111111),
    surfaceVariant = Color(0xFFF5F5F5),
    onSurfaceVariant = Color(0xFF757575),
    outline = Color(0xFFBDBDBD),
    outlineVariant = Color(0xFFEEEEEE),
    error = Color(0xFFD32F2F),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFAFA),
    surfaceContainer = Color(0xFFF5F5F5),
    surfaceContainerHigh = Color(0xFFF1F1F1),
    surfaceContainerHighest = Color(0xFFECECEC),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE0E0E0),
    inverseSurface = Color(0xFF2B2B2B),
    inverseOnSurface = Color(0xFFF2F2F2),
    inversePrimary = Color(0xFFFFB1C1),
    scrim = Color(0xFF000000)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF6B85),
    onPrimary = Color(0xFF4F0018),
    primaryContainer = Color(0xFF7A1730),
    onPrimaryContainer = Color(0xFFFFD6DE),
    secondary = Color(0xFFFFB2C1),
    onSecondary = Color(0xFF571D2C),
    secondaryContainer = Color(0xFF713342),
    onSecondaryContainer = Color(0xFFFFDCE3),
    tertiary = Color(0xFFCFBDFF),
    onTertiary = Color(0xFF3B2975),
    tertiaryContainer = Color(0xFF53418E),
    onTertiaryContainer = Color(0xFFE8DEFF),
    background = Color(0xFF121212),
    onBackground = Color(0xFFEDEDED),
    surface = Color(0xFF1A1A1A),
    onSurface = Color(0xFFEDEDED),
    surfaceVariant = Color(0xFF2A2A2A),
    onSurfaceVariant = Color(0xFFB0B0B0),
    outline = Color(0xFF7A7A7A),
    outlineVariant = Color(0xFF333333),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    surfaceContainerLowest = Color(0xFF0E0E0E),
    surfaceContainerLow = Color(0xFF191919),
    surfaceContainer = Color(0xFF1F1F1F),
    surfaceContainerHigh = Color(0xFF272727),
    surfaceContainerHighest = Color(0xFF303030),
    surfaceBright = Color(0xFF3A3A3A),
    surfaceDim = Color(0xFF121212),
    inverseSurface = Color(0xFFEDEDED),
    inverseOnSurface = Color(0xFF2B2B2B),
    inversePrimary = Color(0xFFFF365A),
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
