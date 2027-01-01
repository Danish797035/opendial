package com.danish.opendial.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import com.danish.opendial.R
import com.danish.opendial.util.UiStyleConfig

/** Resolved layout and visual style tokens controlled from Appearance. */
@Immutable
data class UiStyle(
    val density: String = UiStyleConfig.DEFAULT_DENSITY,
    val cardStyle: String = UiStyleConfig.DEFAULT_CARD_STYLE,
    val fontScale: String = UiStyleConfig.DEFAULT_FONT_SCALE,
    val cornerStyle: String = UiStyleConfig.DEFAULT_CORNER_STYLE,
    val bottomBarStyle: String = UiStyleConfig.DEFAULT_BOTTOM_BAR,
    val dynamicColor: Boolean = false,
    val blackTheme: Boolean = false
) {
    val rowVerticalPadding: Dp get() = UiStyleConfig.rowVerticalPaddingDp(density).dp
    val avatarSize: Dp get() = UiStyleConfig.avatarSizeDp(density).dp
    val cardGap: Dp get() = UiStyleConfig.cardGapDp(density).dp
    val cardCorner: Dp get() = UiStyleConfig.cornerRadiusDp(cornerStyle).dp
    val fontMultiplier: Float get() = UiStyleConfig.fontScaleMultiplier(fontScale)
    val floatingNav: Boolean get() = bottomBarStyle == "floating"
    val isGlass: Boolean get() = cardStyle == "glass"
    val isCards: Boolean get() = cardStyle == "cards"
    val isHairline: Boolean get() = cardStyle == "hairline"
    val listBottomPadding: Dp get() = if (floatingNav) 168.dp else 140.dp
    // Extra clearance keeps the FAB above FloatingPillNavBar at large font scales.
    val fabBottomPadding: Dp get() = if (floatingNav) 108.dp else 16.dp
}

/** Accent colour currently selected in Appearance; section headings use it. */
val LocalAccentColor = staticCompositionLocalOf { Color(0xFF2F7DF6) }

/** Active OpenDial v3.0 Look & Feel tokens. */
val LocalUiStyle = staticCompositionLocalOf { UiStyle() }

/** Selectable accent palettes (Appearance › Accent colour). Blue is the default. */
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

// Material 3 pickup-gesture palette (beta v2.1.30-beta.5): brighter, higher-contrast
// green/red used by the swipe-to-answer gesture panel, its knob and the live preview.
val PickupAnswerGreen = Color(0xFF22C55E)
val PickupAnswerLight = Color(0xFF4ADE80)
val PickupAnswerDeep = Color(0xFF15803D)
val PickupDeclineRed = Color(0xFFEF4444)
val PickupDeclineLight = Color(0xFFF87171)
val PickupDeclineDeep = Color(0xFFB91C1C)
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
    primary = Color(0xFF2F7DF6),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE9FF),
    onPrimaryContainer = Color(0xFF0A2A5E),
    secondary = Color(0xFF55647F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCE7FA),
    onSecondaryContainer = Color(0xFF0E2A55),
    tertiary = Color(0xFF3F6488),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD6E7FF),
    onTertiaryContainer = Color(0xFF0A2A4A),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF8FAFE),
    onBackground = Color(0xFF111827),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFE8EEF9),
    onSurfaceVariant = Color(0xFF5B677C),
    outline = Color(0xFF8A94A6),
    outlineVariant = Color(0xFFD9E2F1),
    inverseSurface = Color(0xFF2A303C),
    inverseOnSurface = Color(0xFFEFF2F8),
    inversePrimary = Color(0xFF9FC4FF),
    surfaceTint = Color(0xFF2F7DF6),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFD8E0EE),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF4F7FD),
    surfaceContainer = Color(0xFFF0F4FB),
    surfaceContainerHigh = Color(0xFFE9EFF8),
    surfaceContainerHighest = Color(0xFFE2E9F4)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9FC4FF),
    onPrimary = Color(0xFF00315F),
    primaryContainer = Color(0xFF0D4EA6),
    onPrimaryContainer = Color(0xFFD7E6FF),
    secondary = Color(0xFFA9B9D4),
    onSecondary = Color(0xFF1B2A42),
    secondaryContainer = Color(0xFF2A3A55),
    onSecondaryContainer = Color(0xFFDCE7FA),
    tertiary = Color(0xFF9CC7F5),
    onTertiary = Color(0xFF003258),
    tertiaryContainer = Color(0xFF0D4A7A),
    onTertiaryContainer = Color(0xFFD3E7FF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0F131A),
    onBackground = Color(0xFFE9EDF5),
    surface = Color(0xFF0F131A),
    onSurface = Color(0xFFE9EDF5),
    surfaceVariant = Color(0xFF273040),
    onSurfaceVariant = Color(0xFFA8B4C8),
    outline = Color(0xFF7C8799),
    outlineVariant = Color(0xFF364152),
    inverseSurface = Color(0xFFE2E6EE),
    inverseOnSurface = Color(0xFF2A303C),
    inversePrimary = Color(0xFF2F7DF6),
    surfaceTint = Color(0xFF9FC4FF),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF323B4A),
    surfaceDim = Color(0xFF0B0F15),
    surfaceContainerLowest = Color(0xFF0B0F15),
    surfaceContainerLow = Color(0xFF141A23),
    surfaceContainer = Color(0xFF181F2A),
    surfaceContainerHigh = Color(0xFF202838),
    surfaceContainerHighest = Color(0xFF293345)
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

internal val InterFamily = FontFamily(
    Font(R.font.inter, weight = FontWeight.Normal),
    Font(R.font.inter, weight = FontWeight.Light),
    Font(R.font.inter_medium, weight = FontWeight.Medium),
    Font(R.font.inter_medium, weight = FontWeight.SemiBold),
    Font(R.font.inter_medium, weight = FontWeight.Bold)
)

private fun TextStyle.styled(weight: FontWeight = FontWeight.Normal): TextStyle =
    copy(fontFamily = InterFamily, fontWeight = weight)

private val BaseTypography = Typography()

private val AppTypography = Typography(
    displayLarge = BaseTypography.displayLarge.styled(FontWeight.Bold),
    displayMedium = BaseTypography.displayMedium.styled(FontWeight.Bold),
    displaySmall = BaseTypography.displaySmall.styled(FontWeight.Bold),
    headlineLarge = BaseTypography.headlineLarge.styled(FontWeight.Bold),
    headlineMedium = BaseTypography.headlineMedium.styled(FontWeight.Bold),
    headlineSmall = BaseTypography.headlineSmall.styled(FontWeight.Bold),
    titleLarge = BaseTypography.titleLarge.styled(FontWeight.Bold),
    titleMedium = BaseTypography.titleMedium.styled(FontWeight.Medium),
    titleSmall = BaseTypography.titleSmall.styled(FontWeight.Medium),
    bodyLarge = BaseTypography.bodyLarge.styled(),
    bodyMedium = BaseTypography.bodyMedium.styled(),
    bodySmall = BaseTypography.bodySmall.styled(),
    labelLarge = BaseTypography.labelLarge.styled(FontWeight.Bold),
    labelMedium = BaseTypography.labelMedium.styled(FontWeight.Medium),
    labelSmall = BaseTypography.labelSmall.styled(FontWeight.Medium)
)

private fun TextStyle.scaled(multiplier: Float): TextStyle =
    if (multiplier == 1.0f) this else copy(
        fontSize = if (fontSize.isSpecified) fontSize * multiplier else fontSize,
        lineHeight = if (lineHeight.isSpecified) lineHeight * multiplier else lineHeight
    )

private fun scaledTypography(multiplier: Float): Typography =
    if (multiplier == 1.0f) AppTypography else Typography(
        displayLarge = AppTypography.displayLarge.scaled(multiplier),
        displayMedium = AppTypography.displayMedium.scaled(multiplier),
        displaySmall = AppTypography.displaySmall.scaled(multiplier),
        headlineLarge = AppTypography.headlineLarge.scaled(multiplier),
        headlineMedium = AppTypography.headlineMedium.scaled(multiplier),
        headlineSmall = AppTypography.headlineSmall.scaled(multiplier),
        titleLarge = AppTypography.titleLarge.scaled(multiplier),
        titleMedium = AppTypography.titleMedium.scaled(multiplier),
        titleSmall = AppTypography.titleSmall.scaled(multiplier),
        bodyLarge = AppTypography.bodyLarge.scaled(multiplier),
        bodyMedium = AppTypography.bodyMedium.scaled(multiplier),
        bodySmall = AppTypography.bodySmall.scaled(multiplier),
        labelLarge = AppTypography.labelLarge.scaled(multiplier),
        labelMedium = AppTypography.labelMedium.scaled(multiplier),
        labelSmall = AppTypography.labelSmall.scaled(multiplier)
    )

@Composable
fun OpenDialTheme(
    themeMode: String,
    blackTheme: Boolean = false,
    accentColor: String = "blue",
    dynamicColor: Boolean = false,
    uiDensity: String = UiStyleConfig.DEFAULT_DENSITY,
    listCardStyle: String = UiStyleConfig.DEFAULT_CARD_STYLE,
    uiFontScale: String = UiStyleConfig.DEFAULT_FONT_SCALE,
    uiCornerStyle: String = UiStyleConfig.DEFAULT_CORNER_STYLE,
    bottomBarStyle: String = UiStyleConfig.DEFAULT_BOTTOM_BAR,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val darkTheme = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val useDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val accent = AccentPalettes.firstOrNull { it.id == accentColor }
        ?: AccentPalettes.firstOrNull { it.id == "blue" }
        ?: AccentPalettes.first()
    val scheme = if (useDynamic) {
        val base = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        if (darkTheme && blackTheme) {
            base.copy(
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
        } else {
            base
        }
    } else {
        when {
            darkTheme && blackTheme -> BlackColors.copy(
                primary = accent.darkPrimary,
                onPrimary = accent.darkOnPrimary,
                primaryContainer = accent.darkPrimaryContainer,
                onPrimaryContainer = accent.darkOnPrimaryContainer,
                surfaceTint = accent.darkPrimary,
                inversePrimary = accent.lightPrimary
            )
            darkTheme -> DarkColors.copy(
                primary = accent.darkPrimary,
                onPrimary = accent.darkOnPrimary,
                primaryContainer = accent.darkPrimaryContainer,
                onPrimaryContainer = accent.darkOnPrimaryContainer,
                surfaceTint = accent.darkPrimary,
                inversePrimary = accent.lightPrimary
            )
            else -> LightColors.copy(
                primary = accent.lightPrimary,
                onPrimary = accent.lightOnPrimary,
                primaryContainer = accent.lightPrimaryContainer,
                onPrimaryContainer = accent.lightOnPrimaryContainer,
                surfaceTint = accent.lightPrimary,
                inversePrimary = accent.darkPrimary
            )
        }
    }
    val uiStyle = remember(
        uiDensity, listCardStyle, uiFontScale, uiCornerStyle, bottomBarStyle, useDynamic, blackTheme
    ) {
        UiStyle(
            density = UiStyleConfig.normalizeDensity(uiDensity),
            cardStyle = UiStyleConfig.normalizeCardStyle(listCardStyle),
            fontScale = UiStyleConfig.normalizeFontScale(uiFontScale),
            cornerStyle = UiStyleConfig.normalizeCornerStyle(uiCornerStyle),
            bottomBarStyle = UiStyleConfig.normalizeBottomBar(bottomBarStyle),
            dynamicColor = useDynamic,
            blackTheme = blackTheme
        )
    }
    val typography = remember(uiStyle.fontMultiplier) { scaledTypography(uiStyle.fontMultiplier) }
    val resolvedAccent = if (useDynamic) scheme.primary else accent.accent
    CompositionLocalProvider(
        LocalAccentColor provides resolvedAccent,
        LocalUiStyle provides uiStyle
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = typography,
            content = content
        )
    }
}
