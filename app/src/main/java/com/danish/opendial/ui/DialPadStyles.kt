package com.danish.opendial.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** Dial pad background presets (Settings › Dial Pad › Background). */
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
        "accent" -> light(
            "accent",
            lerp(Color.White, accent, 0.07f),
            lerp(Color.White, accent, 0.20f),
            lerp(Color.White, accent, 0.16f)
        )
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
