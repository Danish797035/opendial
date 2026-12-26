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
        assertTrue(huge.digitSize in 16..40)
        assertTrue(huge.letterSize in 8..18)

        val tiny = DialPadResize.resize(68, 24, 10, dragYDp = 5000f)
        assertEquals(44, tiny.keySize)
        assertTrue(tiny.digitSize in 16..40)
        assertTrue(tiny.letterSize in 8..18)
    }

    @Test
    fun startingValuesOutsideRangeAreNormalised() {
        val sizes = DialPadResize.resize(500, 1, 99, 0f)
        assertEquals(92, sizes.keySize)
        assertEquals(16, sizes.digitSize)
        assertEquals(18, sizes.letterSize)
    }
}
