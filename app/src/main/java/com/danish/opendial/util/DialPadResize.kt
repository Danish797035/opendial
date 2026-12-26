package com.danish.opendial.util

import kotlin.math.roundToInt

/** Key / digit / letter sizes produced by dragging the top edge of the dial pad. */
data class DialPadSizes(
    val keySize: Int,
    val digitSize: Int,
    val letterSize: Int
)

/**
 * Pure resize maths for the drag-from-top gesture on the Dial pad. Dragging up
 * (negative dragYDp) grows the keys; dragging down shrinks them. Digit and letter
 * sizes scale proportionally and stay inside their supported ranges.
 */
object DialPadResize {
    const val MIN_KEY = 44
    const val MAX_KEY = 92
    const val MIN_DIGIT = 16
    const val MAX_DIGIT = 40
    const val MIN_LETTER = 8
    const val MAX_LETTER = 18

    /** How many key dp are added per dp of vertical drag. */
    const val SENSITIVITY = 0.30f

    fun resize(startKey: Int, startDigit: Int, startLetter: Int, dragYDp: Float): DialPadSizes {
        val key0 = startKey.coerceIn(MIN_KEY, MAX_KEY).toFloat()
        val digit0 = startDigit.coerceIn(MIN_DIGIT, MAX_DIGIT).toFloat()
        val letter0 = startLetter.coerceIn(MIN_LETTER, MAX_LETTER).toFloat()
        val key = (key0 - dragYDp * SENSITIVITY).coerceIn(MIN_KEY.toFloat(), MAX_KEY.toFloat())
        val ratio = key / key0
        val digit = (digit0 * ratio).coerceIn(MIN_DIGIT.toFloat(), MAX_DIGIT.toFloat()).roundToInt()
        val letter = (letter0 * ratio).coerceIn(MIN_LETTER.toFloat(), MAX_LETTER.toFloat()).roundToInt()
        return DialPadSizes(
            keySize = key.roundToInt().coerceIn(MIN_KEY, MAX_KEY),
            digitSize = digit.coerceIn(MIN_DIGIT, MAX_DIGIT),
            letterSize = letter.coerceIn(MIN_LETTER, MAX_LETTER)
        )
    }
}
