package com.danish.opendial.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.danish.opendial.R

/** Accent colour currently selected in Appearance; section headings use it. */
val LocalAccentColor = staticCompositionLocalOf { Color(0xFF2979FF) }

/** Selectable accent palettes (Appearance › Accent colour). Rose is the default pink theme. */
data class AccentSpec(
    val id: String,
    val label: String,
    val accent: Color,
    val lightPrimary: Color,
    val lightOnPrimary: Color,
    val lightPrimaryContainer: Color,
    val lightOnPrimaryContainer: Color,
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkPrimaryContainer: Color,
    val darkOnPrimaryContainer: Color
)

val AccentPalettes: List<AccentSpec> = listOf(
    AccentSpec(
        "rose", "Rose",
        Color(0xFFFF365A),
        Color(0xFFBC0049), Color(0xFFFFFFFF), Color(0xFFFFD9DF), Color(0xFF400013),
        Color(0xFFFFB2C0), Color(0xFF670024), Color(0xFF900036), Color(0xFFFFD9DF)
    ),
    AccentSpec(
        "blue", "Blue",
        Color(0xFF2F7DF6),
        Color(0xFF2F7DF6), Color(0xFFFFFFFF), Color(0xFFDCE9FF), Color(0xFF001B3E),
        Color(0xFF9FC4FF), Color(0xFF00315F), Color(0xFF0D4EA6), Color(0xFFD7E6FF)
    ),
    AccentSpec(
        "green", "Green",
        Color(0xFF43A047),
        Color(0xFF2E7D32), Color(0xFFFFFFFF), Color(0xFFC8E6C9), Color(0xFF002105),
        Color(0xFFA5D6A7), Color(0xFF00390F), Color(0xFF005313), Color(0xFFC8E6C9)
    ),
    AccentSpec(
        "purple", "Purple",
        Color(0xFF8E24AA),
        Color(0xFF6A1B9A), Color(0xFFFFFFFF), Color(0xFFEFDDFF), Color(0xFF310056),
        Color(0xFFE1BEE7), Color(0xFF4A0072), Color(0xFF6A1B9A), Color(0xFFF3D5FF)
    ),
    AccentSpec(
        "orange", "Orange",
        Color(0xFFF4511E),
        Color(0xFFBF360C), Color(0xFFFFFFFF), Color(0xFFFFDBD0), Color(0xFF3D0A00),
        Color(0xFFFFB59A), Color(0xFF5E1600), Color(0xFF842800), Color(0xFFFFDAD0)
    ),
    AccentSpec(
        "teal", "Teal",
        Color(0xFF00897B),
        Color(0xFF00695C), Color(0xFFFFFFFF), Color(0xFFB2DFDB), Color(0xFF00201C),
        Color(0xFF4DD0C4), Color(0xFF00332C), Color(0xFF00504A), Color(0xFFA7F2E7)
    ),
    AccentSpec(
        "red", "Red",
        Color(0xFFE53935),
        Color(0xFFB71C1C), Color(0xFFFFFFFF), Color(0xFFFFDAD6), Color(0xFF410001),
        Color(0xFFFFB4AB), Color(0xFF690005), Color(0xFF93000A), Color(0xFFFFDAD6)
    ),
    AccentSpec(
        "graphite", "Graphite",
        Color(0xFF616161),
        Color(0xFF424242), Color(0xFFFFFFFF), Color(0xFFE0E0E0), Color(0xFF1B1B1B),
        Color(0xFFE0E0E0), Color(0xFF2C2C2C), Color(0xFF3D3D3D), Color(0xFFE0E0E0)
    )
)

fun normalizeAccent(id: String?): String = AccentPalettes.firstOrNull { it.id == id }?.id ?: "blue"

fun accentLabel(id: String?): String = AccentPalettes.firstOrNull { it.id == id }?.label ?: "Blue"

// Legacy accent colours used by the call screen controls.
val CallGreen = Color(0xFF439546)
val CallRed = Color(0xFFE53935)
val StarAmber = Color(0xFFF59E0B)
val BrandPink = Color(0xFFFF365A)
val MissedRed = Color(0xFFE0230E)
val OutgoingGreen = Color(0xFF2E9E5B)

// Colours taken from the reference pink Material 3 palette.
val AccentPink = Color(0xFFFF365A) // colorAccent (preference category headings, highlights)
val ArrowIncoming = Color(0xFF2196F3)
val ArrowOutgoing = Color(0xFF33D627)
val ArrowMissed = Color(0xFFE0230E)
val CallButtonGreen = Color(0xFF359523)
val DialpadLight = Color(0xFFF4F4F4)
val DialpadDark = Color(0xFF1C1C1C)
val BottomNavLight = Color(0xFFFFFFFF)
val BottomNavDark = Color(0xFF1E1E1E)
val TextGrey = Color(0xFF757575)

private val LightColors = lightColorScheme(
    primary = Color(0xFFBC0049),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFD9DF),
    onPrimaryContainer = Color(0xFF400013),
    secondary = Color(0xFF76565B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFD9DE),
    onSecondaryContainer = Color(0xFF2B1519),
    tertiary = Color(0xFF795831),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDDB8),
    onTertiaryContainer = Color(0xFF2C1700),
    error = Color(0xFFBA1B1B),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD4),
    onErrorContainer = Color(0xFF410001),
    background = Color(0xFFFCFCFC),
    onBackground = Color(0xFF201A1B),
    surface = Color(0xFFFCFCFC),
    onSurface = Color(0xFF201A1B),
    surfaceVariant = Color(0xFFF4DDDF),
    onSurfaceVariant = Color(0xFF524345),
    outline = Color(0xFF79747E),
    outlineVariant = Color(0xFFCAC4D0),
    inverseSurface = Color(0xFF362F30),
    inverseOnSurface = Color(0xFFFAEEEE),
    inversePrimary = Color(0xFFFFB2C0),
    surfaceTint = Color(0xFFBC0049),
    scrim = Color(0xFF000000),
    // Baseline Material 3 containers (the reference theme leaves these untouched).
    surfaceBright = Color(0xFFFEF7FF),
    surfaceDim = Color(0xFFDED8E1),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F2FA),
    surfaceContainer = Color(0xFFF3EDF7),
    surfaceContainerHigh = Color(0xFFECE6F0),
    surfaceContainerHighest = Color(0xFFE6E0E9)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB2C0),
    onPrimary = Color(0xFF670024),
    primaryContainer = Color(0xFF900036),
    onPrimaryContainer = Color(0xFFFFD9DF),
    secondary = Color(0xFFE5BDC2),
    onSecondary = Color(0xFF43292D),
    secondaryContainer = Color(0xFF5C3F43),
    onSecondaryContainer = Color(0xFFFFD9DE),
    tertiary = Color(0xFFEBBF90),
    onTertiary = Color(0xFF452B08),
    tertiaryContainer = Color(0xFF5F411C),
    onTertiaryContainer = Color(0xFFFFDDB8),
    error = Color(0xFFFFB4A9),
    onError = Color(0xFF680003),
    errorContainer = Color(0xFF930006),
    onErrorContainer = Color(0xFFFFDAD4),
    background = Color(0xFF201A1B),
    onBackground = Color(0xFFECE0E0),
    surface = Color(0xFF201A1B),
    onSurface = Color(0xFFECE0E0),
    surfaceVariant = Color(0xFF524345),
    onSurfaceVariant = Color(0xFFD6C1C3),
    outline = Color(0xFF938F99),
    outlineVariant = Color(0xFF49454F),
    inverseSurface = Color(0xFFECE0E0),
    inverseOnSurface = Color(0xFF352F2F),
    inversePrimary = Color(0xFFBC0049),
    surfaceTint = Color(0xFFFFB2C0),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF3B383E),
    surfaceDim = Color(0xFF141218),
    surfaceContainerLowest = Color(0xFF141218),
    surfaceContainerLow = Color(0xFF1D1B20),
    surfaceContainer = Color(0xFF211F26),
    surfaceContainerHigh = Color(0xFF2B2930),
    surfaceContainerHighest = Color(0xFF36343B)
)

/** Pure black variant of the dark scheme (Black theme switch). */
private val BlackColors = DarkColors.copy(
    background = Color(0xFF000000),
    surface = Color(0xFF000000),
    surfaceBright = Color(0xFF1C1B1F),
    surfaceDim = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0A0A0A),
    surfaceContainer = Color(0xFF101010),
    surfaceContainerHigh = Color(0xFF161616),
    surfaceContainerHighest = Color(0xFF1E1E1E)
)

private val InterFamily = FontFamily(
    Font(R.font.inter, weight = FontWeight.Normal),
    Font(R.font.inter, weight = FontWeight.Light),
    Font(R.font.inter_medium, weight = FontWeight.Medium),
    Font(R.font.inter_medium, weight = FontWeight.SemiBold),
    Font(R.font.inter_medium, weight = FontWeight.Bold)
)

private fun TextStyle.jolt(weight: FontWeight = FontWeight.Normal): TextStyle =
    copy(fontFamily = InterFamily, fontWeight = weight)

private val BaseTypography = Typography()

private val JoltTypography = Typography(
    displayLarge = BaseTypography.displayLarge.jolt(FontWeight.Bold),
    displayMedium = BaseTypography.displayMedium.jolt(FontWeight.Bold),
    displaySmall = BaseTypography.displaySmall.jolt(FontWeight.Bold),
    headlineLarge = BaseTypography.headlineLarge.jolt(FontWeight.Bold),
    headlineMedium = BaseTypography.headlineMedium.jolt(FontWeight.Bold),
    headlineSmall = BaseTypography.headlineSmall.jolt(FontWeight.Bold),
    titleLarge = BaseTypography.titleLarge.jolt(FontWeight.Bold),
    titleMedium = BaseTypography.titleMedium.jolt(FontWeight.Medium),
    titleSmall = BaseTypography.titleSmall.jolt(FontWeight.Medium),
    bodyLarge = BaseTypography.bodyLarge.jolt(),
    bodyMedium = BaseTypography.bodyMedium.jolt(),
    bodySmall = BaseTypography.bodySmall.jolt(),
    labelLarge = BaseTypography.labelLarge.jolt(FontWeight.Bold),
    labelMedium = BaseTypography.labelMedium.jolt(FontWeight.Medium),
    labelSmall = BaseTypography.labelSmall.jolt(FontWeight.Medium)
)

@Composable
fun OpenDialTheme(
    themeMode: String,
    blackTheme: Boolean = false,
    accentColor: String = "blue",
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val accent = AccentPalettes.firstOrNull { it.id == accentColor }
        ?: AccentPalettes.firstOrNull { it.id == "blue" }
        ?: AccentPalettes.first()
    val light = LightColors.copy(
        primary = accent.lightPrimary,
        onPrimary = accent.lightOnPrimary,
        primaryContainer = accent.lightPrimaryContainer,
        onPrimaryContainer = accent.lightOnPrimaryContainer,
        surfaceTint = accent.lightPrimary,
        inversePrimary = accent.darkPrimary
    )
    val dark = DarkColors.copy(
        primary = accent.darkPrimary,
        onPrimary = accent.darkOnPrimary,
        primaryContainer = accent.darkPrimaryContainer,
        onPrimaryContainer = accent.darkOnPrimaryContainer,
        surfaceTint = accent.darkPrimary,
        inversePrimary = accent.lightPrimary
    )
    val black = BlackColors.copy(
        primary = accent.darkPrimary,
        onPrimary = accent.darkOnPrimary,
        primaryContainer = accent.darkPrimaryContainer,
        onPrimaryContainer = accent.darkOnPrimaryContainer,
        surfaceTint = accent.darkPrimary,
        inversePrimary = accent.lightPrimary
    )
    CompositionLocalProvider(LocalAccentColor provides accent.accent) {
        MaterialTheme(
            colorScheme = when {
                darkTheme && blackTheme -> black
                darkTheme -> dark
                else -> light
            },
            typography = JoltTypography,
            content = content
        )
    }
}
