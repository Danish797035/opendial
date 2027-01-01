package com.danish.opendial.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** Dial pad look: the default Dock panel or the fully customisable Classic grid. */
val DialPadLooks: List<String> = listOf("dock", "classic")

fun dialPadLookLabel(id: String?): String = when (id) {
    "classic" -> "Classic"
    else -> "Dock"
}

/** Human-readable names for the seven dial pad digit fonts. */
fun dialPadFontLabel(id: String?): String = when (id) {
    "inter" -> "Inter"
    "regular" -> "Regular"
    "bold" -> "Bold"
    "mono" -> "Mono"
    "serif" -> "Serif"
    "sans" -> "Sans"
    "pixel" -> "Pixel"
    else -> "Inter"
}

/** Key styles shared by the Dock and Classic looks, from flat to raised. */
val DialPadKeyStyles: List<String> = listOf("borderless", "tonal", "elevated", "outline", "glass")

fun dialPadKeyStyleLabel(id: String?): String = when (id) {
    "borderless" -> "Borderless"
    "elevated" -> "Elevated"
    "outline" -> "Outline"
    "glass" -> "Glass"
    else -> "Tonal"
}

/** Dial pad background presets (Settings › Dial pad › Background). */
data class DialPadBgPreset(val id: String, val label: String)

val DialPadBgPresets: List<DialPadBgPreset> = listOf(
    DialPadBgPreset("auto", "Default"),
    DialPadBgPreset("white", "White"),
    DialPadBgPreset("sky", "Sky"),
    DialPadBgPreset("azure", "Azure"),
    DialPadBgPreset("mint", "Mint"),
    DialPadBgPreset("lavender", "Lavender"),
    DialPadBgPreset("warm", "Warm"),
    DialPadBgPreset("accent", "Accent"),
    DialPadBgPreset("midnight", "Midnight")
)

val DialPadBgIds: List<String> = DialPadBgPresets.map { it.id }

fun dialPadBgLabel(id: String?): String =
    DialPadBgPresets.firstOrNull { it.id == id }?.label ?: "Default"

/** Resolved colour set for one dial pad background preset. */
data class DialPadPalette(
    val id: String,
    val dark: Boolean,
    val top: Color,
    val bottom: Color,
    val card: Color,
    val cardBorder: Color,
    val digit: Color,
    val letter: Color,
    val subtle: Color,
    val topButtonBg: Color,
    val callDisabled: Color,
    val suggestionChip: Color,
    val scrimSheet: Color
)

fun dialPadPalette(preset: String?, systemDark: Boolean, accent: Color): DialPadPalette {
    fun light(
        id: String,
        top: Color,
        bottom: Color,
        chip: Color
    ) = DialPadPalette(
        id = id,
        dark = false,
        top = top,
        bottom = bottom,
        card = Color.White,
        cardBorder = Color(0xFFE4ECF9),
        digit = Color(0xFF111827),
        letter = Color(0xFF97A2B4),
        subtle = Color(0xFF6B7688),
        topButtonBg = Color.White,
        callDisabled = Color(0xFFD8E6FC),
        suggestionChip = chip,
        scrimSheet = Color(0xFF0B1D3A)
    )

    return when (preset) {
        "white" -> light("white", Color(0xFFFFFFFF), Color(0xFFF3F6FC), Color(0xFFEAF1FC))
        "sky" -> light("sky", Color(0xFFF8FBFF), Color(0xFFDCE9FF), Color(0xFFDDE9FB))
        "azure" -> light("azure", Color(0xFFE7F1FF), Color(0xFFC3DCFF), Color(0xFFCFE0FA))
        "mint" -> light("mint", Color(0xFFF5FCF9), Color(0xFFD5F2E8), Color(0xFFCBEADF))
        "lavender" -> light("lavender", Color(0xFFF8F6FF), Color(0xFFE4DCFF), Color(0xFFDCD2F7))
        "warm" -> light("warm", Color(0xFFFFFAF3), Color(0xFFFFE5CC), Color(0xFFFBE2CB))
        "accent" -> if (systemDark) {
            val top = lerp(Color(0xFF0F131A), accent, 0.14f)
            val bottom = lerp(Color(0xFF151C28), accent, 0.24f)
            val card = lerp(Color(0xFF1B2230), accent, 0.18f)
            DialPadPalette(
                id = "accent",
                dark = true,
                top = top,
                bottom = bottom,
                card = card,
                cardBorder = Color.White.copy(alpha = 0.09f),
                digit = Color(0xFFF3F5F9),
                letter = Color(0xFF9FB0C8),
                subtle = Color(0xFF9FB0C8),
                topButtonBg = lerp(card, Color.White, 0.06f),
                callDisabled = lerp(card, accent, 0.16f),
                suggestionChip = lerp(card, accent, 0.22f),
                scrimSheet = Color.Black
            )
        } else {
            light(
                "accent",
                lerp(Color.White, accent, 0.07f),
                lerp(Color.White, accent, 0.20f),
                lerp(Color.White, accent, 0.16f)
            )
        }
        "midnight" -> DialPadPalette(
            id = "midnight",
            dark = true,
            top = Color(0xFF0D1524),
            bottom = Color(0xFF1A2A47),
            card = Color(0xFF16233A),
            cardBorder = Color.White.copy(alpha = 0.08f),
            digit = Color(0xFFF4F7FC),
            letter = Color(0xFF9DB0CE),
            subtle = Color(0xFF9DB0CE),
            topButtonBg = Color(0xFF1E2E4A),
            callDisabled = Color(0xFF27395A),
            suggestionChip = Color(0xFF223354),
            scrimSheet = Color.Black
        )
        else -> if (systemDark) {
            DialPadPalette(
                id = "auto",
                dark = true,
                top = Color(0xFF0F131A),
                bottom = Color(0xFF151C28),
                card = Color(0xFF1B2230),
                cardBorder = Color.White.copy(alpha = 0.07f),
                digit = Color(0xFFF3F5F9),
                letter = Color(0xFF9AA6BA),
                subtle = Color(0xFF9AA6BA),
                topButtonBg = Color(0xFF202938),
                callDisabled = Color(0xFF27324A),
                suggestionChip = Color(0xFF22304A),
                scrimSheet = Color.Black
            )
        } else {
            light("auto", Color(0xFFFDFDFF), Color(0xFFEAF1FF), Color(0xFFE3EDFC))
        }
    }
}

/** Quick vertical position presets: 0 % = top (default), 100 % = bottom above the action bar. */
val DialPadVerticalPresets: List<Pair<String, Int>> = listOf(
    "Top" to 0,
    "Upper" to 25,
    "Center" to 50,
    "Lower" to 75,
    "Bottom" to 100
)

/**
 * Colours for the Dock look: a dark (or white) rounded panel docked over the page
 * background, borderless digits, a red backspace key and a green circular call button.
 */
data class DockPalette(
    val dark: Boolean = false,
    val pageTop: Color,
    val pageBottom: Color,
    val panel: Color,
    val panelBorder: Color,
    val digit: Color,
    val letter: Color,
    val subtle: Color,
    val backspace: Color,
    val callEnabled: Color,
    val callDisabled: Color,
    val callIcon: Color,
    val callDisabledIcon: Color
)

fun dockPalette(preset: String?, systemDark: Boolean, accent: Color): DockPalette {
    val base = dialPadPalette(preset, systemDark, accent)
    val neutral = preset.isNullOrBlank() || preset == "auto" || preset == "white"
    val neutralPage = preset.isNullOrBlank() || preset == "auto"
    // Background presets tint the Dock panel too, so every preset is clearly visible.
    val panel = when {
        !neutral -> lerp(base.card, base.bottom, if (base.dark) 0.55f else 0.62f)
        base.dark -> Color(0xFF1C1C1E)
        else -> Color.White
    }
    val panelBorder = when {
        base.dark -> Color.White.copy(alpha = if (neutral) 0.06f else 0.10f)
        neutral -> Color(0xFFE3E7EE)
        else -> lerp(panel, base.digit, 0.10f)
    }
    return if (base.dark) {
        DockPalette(
            dark = true,
            pageTop = if (neutralPage) Color(0xFF000000) else base.top,
            pageBottom = if (neutralPage) Color(0xFF090A0C) else base.bottom,
            panel = panel,
            panelBorder = panelBorder,
            digit = base.digit,
            letter = base.letter,
            subtle = base.subtle,
            backspace = Color(0xFFFF453A),
            callEnabled = Color(0xFF22B24C),
            callDisabled = if (neutral) Color(0xFF2C2C2E) else lerp(panel, base.digit, 0.12f),
            callIcon = Color.White,
            callDisabledIcon = base.letter
        )
    } else {
        DockPalette(
            dark = false,
            pageTop = base.top,
            pageBottom = base.bottom,
            panel = panel,
            panelBorder = panelBorder,
            digit = base.digit,
            letter = base.letter,
            subtle = base.subtle,
            backspace = Color(0xFFD92D20),
            callEnabled = Color(0xFF1FA64A),
            callDisabled = lerp(panel, base.digit, 0.10f),
            callIcon = Color.White,
            callDisabledIcon = base.letter
        )
    }
}

/**
 * Rounded panel outline with a semicircular notch cut out of the bottom edge so the
 * circular call button sits inside the curve over the page background.
 */
class DockPadShape(
    private val cornerDp: Float = 32f,
    private val notchRadiusDp: Float = 54f
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val corner = with(density) { cornerDp.dp.toPx() }
        val notch = with(density) { notchRadiusDp.dp.toPx() }
        val body = Path().apply {
            addRoundRect(
                RoundRect(
                    left = 0f,
                    top = 0f,
                    right = size.width,
                    bottom = size.height,
                    cornerRadius = CornerRadius(corner, corner)
                )
            )
        }
        val cutout = Path().apply {
            addOval(
                Rect(
                    left = size.width / 2f - notch,
                    top = size.height - notch,
                    right = size.width / 2f + notch,
                    bottom = size.height + notch
                )
            )
        }
        val result = Path()
        result.op(body, cutout, PathOperation.Difference)
        return Outline.Generic(result)
    }
}

/** Operator / SIM name shown on the dial pad, with a neutral preview fallback. */
@Composable
fun rememberOperatorLabel(fallback: String = "Operator"): String {
    val context = LocalContext.current
    val name = remember {
        try {
            val tm = context.getSystemService(android.telephony.TelephonyManager::class.java)
            tm?.networkOperatorName.orEmpty().ifBlank { tm?.simOperatorName.orEmpty() }
        } catch (_: Exception) {
            ""
        }
    }
    return name.ifBlank { fallback }
}
