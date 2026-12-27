package com.danish.opendial.util

/** Effective key size and compact popup width for the dial pad over Home. */
data class DialPadPopupMetrics(
    val keySize: Int,
    val widthDp: Float,
    val gridWidthDp: Float
)

/**
 * Pure layout maths for the phone-sized popup dial pad (Dock and Classic).
 *
 * The popup card is sized from the 3-column key grid plus compact side margins, has a
 * phone-friendly minimum width, and is capped so it never stretches edge-to-edge like a
 * desktop / tablet panel. If the requested key size or padding would not fit the card
 * width, the keys shrink just enough to keep three columns on screen.
 */
object DialPadLayout {
    /** Outer horizontal margin of the popup overlay (each side). */
    const val CARD_MARGIN_DP = 10f
    /** Smallest comfortable card width for the number row + shortcuts. */
    const val MIN_CARD_WIDTH_DP = 276f
    /** Largest card width so the pad stays a floating phone popup on big screens. */
    const val MAX_CARD_WIDTH_DP = 360f
    /** Extra horizontal room around the key grid (card inset + breathing room). */
    const val GRID_EXTRA_DP = 28f

    fun metrics(
        requestedKey: Int,
        screenWidthDp: Int,
        sidePad: Int,
        columnGap: Int,
        minCardWidthDp: Float = MIN_CARD_WIDTH_DP,
        maxCardWidthDp: Float = MAX_CARD_WIDTH_DP
    ): DialPadPopupMetrics {
        val available = (screenWidthDp - CARD_MARGIN_DP * 2f).coerceAtLeast(220f)
        val cardCap = minOf(available, maxCardWidthDp).coerceAtLeast(minOf(minCardWidthDp, available))
        val usableGrid = (cardCap - GRID_EXTRA_DP - sidePad * 2f - columnGap * 2f).coerceAtLeast(0f)
        val maxKeyForWidth = (usableGrid / 3f).toInt().coerceAtLeast(DialPadResize.MIN_KEY)
        val key = requestedKey
            .coerceIn(DialPadResize.MIN_KEY, DialPadResize.MAX_KEY)
            .coerceAtMost(maxKeyForWidth)
        val grid = key * 3f + columnGap * 2f + sidePad * 2f
        val width = (grid + GRID_EXTRA_DP)
            .coerceAtMost(maxOf(cardCap, grid + 8f))
            .coerceAtLeast(minOf(minCardWidthDp, cardCap))
        return DialPadPopupMetrics(keySize = key, widthDp = width, gridWidthDp = grid)
    }
}
