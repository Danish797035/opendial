package com.danish.opendial.util

/**
 * Pure-Kotlin customization config and safe normalizers for OpenDial v3.0 Look & Feel.
 * Zero Android dependencies so every option can be unit-tested on the JVM.
 */
object UiStyleConfig {

    val DENSITY_OPTIONS: List<String> = listOf("compact", "comfortable", "spacious")
    val CARD_STYLE_OPTIONS: List<String> = listOf("hairline", "cards", "glass")
    val FONT_SCALE_OPTIONS: List<String> = listOf("small", "normal", "large")
    val CORNER_STYLE_OPTIONS: List<String> = listOf("subtle", "rounded", "pill")
    val BOTTOM_BAR_OPTIONS: List<String> = listOf("floating", "standard")

    const val DEFAULT_DENSITY = "comfortable"
    const val DEFAULT_CARD_STYLE = "cards"
    const val DEFAULT_FONT_SCALE = "normal"
    const val DEFAULT_CORNER_STYLE = "rounded"
    const val DEFAULT_BOTTOM_BAR = "floating"

    fun normalizeDensity(value: String?): String =
        value?.trim()?.lowercase()?.takeIf { it in DENSITY_OPTIONS } ?: DEFAULT_DENSITY

    fun normalizeCardStyle(value: String?): String =
        value?.trim()?.lowercase()?.takeIf { it in CARD_STYLE_OPTIONS } ?: DEFAULT_CARD_STYLE

    fun normalizeFontScale(value: String?): String =
        value?.trim()?.lowercase()?.takeIf { it in FONT_SCALE_OPTIONS } ?: DEFAULT_FONT_SCALE

    fun normalizeCornerStyle(value: String?): String =
        value?.trim()?.lowercase()?.takeIf { it in CORNER_STYLE_OPTIONS } ?: DEFAULT_CORNER_STYLE

    fun normalizeBottomBar(value: String?): String =
        value?.trim()?.lowercase()?.takeIf { it in BOTTOM_BAR_OPTIONS } ?: DEFAULT_BOTTOM_BAR

    fun fontScaleMultiplier(value: String?): Float = when (normalizeFontScale(value)) {
        "small" -> 0.92f
        "large" -> 1.10f
        else -> 1.0f
    }

    fun rowVerticalPaddingDp(value: String?): Int = when (normalizeDensity(value)) {
        "compact" -> 7
        "spacious" -> 15
        else -> 11
    }

    fun avatarSizeDp(value: String?): Int = when (normalizeDensity(value)) {
        "compact" -> 40
        "spacious" -> 52
        else -> 46
    }

    fun cardGapDp(value: String?): Int = when (normalizeDensity(value)) {
        "compact" -> 4
        "spacious" -> 10
        else -> 7
    }

    fun cornerRadiusDp(value: String?): Int = when (normalizeCornerStyle(value)) {
        "subtle" -> 10
        "pill" -> 24
        else -> 18
    }

    fun densityLabel(value: String?): String = when (normalizeDensity(value)) {
        "compact" -> "Compact"
        "spacious" -> "Spacious"
        else -> "Comfortable"
    }

    fun cardStyleLabel(value: String?): String = when (normalizeCardStyle(value)) {
        "hairline" -> "Minimal"
        "glass" -> "Glass"
        else -> "Cards"
    }

    fun fontScaleLabel(value: String?): String = when (normalizeFontScale(value)) {
        "small" -> "Small"
        "large" -> "Large"
        else -> "Normal"
    }

    fun cornerStyleLabel(value: String?): String = when (normalizeCornerStyle(value)) {
        "subtle" -> "Subtle"
        "pill" -> "Pill"
        else -> "Rounded"
    }

    fun bottomBarLabel(value: String?): String = when (normalizeBottomBar(value)) {
        "standard" -> "Standard"
        else -> "Floating"
    }
}
