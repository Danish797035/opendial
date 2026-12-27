package com.danish.opendial.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DialPadResizeTest {

    @Test
    fun draggingUpGrowsKeysAndScalesDigits() {
        val sizes = DialPadResize.resize(68, 24, 10, dragYDp = -40f)
        assertEquals(80, sizes.keySize)
        assertTrue(sizes.digitSize > 24)
        assertTrue(sizes.letterSize > 10)
    }

    @Test
    fun draggingDownShrinksKeysAndScalesDigits() {
        val sizes = DialPadResize.resize(80, 28, 12, dragYDp = 60f)
        assertEquals(62, sizes.keySize)
        assertTrue(sizes.digitSize < 28)
        assertTrue(sizes.letterSize < 12)
    }

    @Test
    fun zeroDragKeepsSizes() {
        val sizes = DialPadResize.resize(68, 24, 10, 0f)
        assertEquals(DialPadSizes(68, 24, 10), sizes)
    }

    @Test
    fun sizesAreClampedToSupportedRanges() {
        val huge = DialPadResize.resize(68, 24, 10, dragYDp = -5000f)
        assertEquals(92, huge.keySize)
        assertTrue(huge.digitSize in 12..40)
        assertTrue(huge.letterSize in 6..18)

        val tiny = DialPadResize.resize(68, 24, 10, dragYDp = 5000f)
        assertEquals(28, tiny.keySize)
        assertTrue(tiny.digitSize in 12..40)
        assertTrue(tiny.letterSize in 6..18)
        assertEquals(12, tiny.digitSize)
        assertEquals(6, tiny.letterSize)
    }

    @Test
    fun dialPadLayoutKeepsPhonePopupCompactAndFitsGrid() {
        val normal = DialPadLayout.metrics(requestedKey = 56, screenWidthDp = 360, sidePad = 16, columnGap = 6)
        assertEquals(56, normal.keySize)
        assertEquals(276f, normal.widthDp)
        assertTrue(normal.widthDp < 360f)

        val wide = DialPadLayout.metrics(requestedKey = 56, screenWidthDp = 800, sidePad = 16, columnGap = 6)
        assertTrue(wide.widthDp <= DialPadLayout.MAX_CARD_WIDTH_DP)

        val huge = DialPadLayout.metrics(requestedKey = 92, screenWidthDp = 360, sidePad = 40, columnGap = 24)
        assertEquals(61, huge.keySize)
        assertTrue(huge.gridWidthDp <= 360f - DialPadLayout.CARD_MARGIN_DP * 2f)

        val tiny = DialPadLayout.metrics(requestedKey = 28, screenWidthDp = 360, sidePad = 14, columnGap = 3)
        assertEquals(28, tiny.keySize)
        assertEquals(276f, tiny.widthDp)
    }

    @Test
    fun startingValuesOutsideRangeAreNormalised() {
        val sizes = DialPadResize.resize(500, 1, 99, 0f)
        assertEquals(92, sizes.keySize)
        assertEquals(12, sizes.digitSize)
        assertEquals(18, sizes.letterSize)
    }
}
