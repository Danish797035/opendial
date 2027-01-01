package com.danish.opendial.util

data class AnimatedThemeSpec(
    val id: String,
    val label: String,
    val tag: String,
    val baseHex: Long,
    val accent1Hex: Long,
    val accent2Hex: Long,
    val accent3Hex: Long
)

object AnimatedThemeCatalog {
    const val PREFIX = "anim:"

    val themes: List<AnimatedThemeSpec> = listOf(
        AnimatedThemeSpec(
            id = "anim:aurora_flow",
            label = "Aurora Flow",
            tag = "Live",
            baseHex = 0xFF040D12L,
            accent1Hex = 0xFF10B981L,
            accent2Hex = 0xFF06B6D4L,
            accent3Hex = 0xFF4F46E5L
        ),
        AnimatedThemeSpec(
            id = "anim:neon_pulse",
            label = "Neon Pulse",
            tag = "Live",
            baseHex = 0xFF090312L,
            accent1Hex = 0xFFEC4899L,
            accent2Hex = 0xFF9333EAL,
            accent3Hex = 0xFF6366F1L
        ),
        AnimatedThemeSpec(
            id = "anim:liquid_ocean",
            label = "Liquid Ocean",
            tag = "Live",
            baseHex = 0xFF02101FL,
            accent1Hex = 0xFF0D9488L,
            accent2Hex = 0xFF0284C7L,
            accent3Hex = 0xFF1D4ED8L
        ),
        AnimatedThemeSpec(
            id = "anim:sunset_silk",
            label = "Sunset Silk",
            tag = "Live",
            baseHex = 0xFF1B0A18L,
            accent1Hex = 0xFFFF6B6BL,
            accent2Hex = 0xFFF59E0BL,
            accent3Hex = 0xFFDB2777L
        ),
        AnimatedThemeSpec(
            id = "anim:midnight_gold",
            label = "Midnight Gold",
            tag = "Luxury",
            baseHex = 0xFF08080AL,
            accent1Hex = 0xFFD4AF37L,
            accent2Hex = 0xFFF3E5ABL,
            accent3Hex = 0xFF8C6B20L
        ),
        AnimatedThemeSpec(
            id = "anim:oled_orbit",
            label = "OLED Orbit",
            tag = "AMOLED",
            baseHex = 0xFF000000L,
            accent1Hex = 0xFF38BDF8L,
            accent2Hex = 0xFFA78BFAL,
            accent3Hex = 0xFFE2E8F0L
        ),
        AnimatedThemeSpec(
            id = "anim:cyber_glow",
            label = "Cyber Glow",
            tag = "Live",
            baseHex = 0xFF030714L,
            accent1Hex = 0xFF00F0FFL,
            accent2Hex = 0xFF2563EBL,
            accent3Hex = 0xFF7C3AEDL
        ),
        AnimatedThemeSpec(
            id = "anim:pastel_glass",
            label = "Pastel Glass",
            tag = "Glass",
            baseHex = 0xFF28304CL,
            accent1Hex = 0xFFFBCFE8L,
            accent2Hex = 0xFFA5F3FCL,
            accent3Hex = 0xFFDDD6FEL
        )
    )

    private val byIdMap: Map<String, AnimatedThemeSpec> = themes.associateBy { it.id }

    fun isAnimated(id: String?): Boolean =
        id != null && byIdMap.containsKey(id.trim())

    fun byId(id: String?): AnimatedThemeSpec? =
        id?.trim()?.let { byIdMap[it] }

    fun labelFor(id: String?): String? = byId(id)?.label
}
