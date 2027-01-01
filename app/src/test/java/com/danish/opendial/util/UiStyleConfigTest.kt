package com.danish.opendial.util

import org.junit.Assert.assertEquals
import org.junit.Test

class UiStyleConfigTest {

    @Test
    fun normalizesValidAndInvalidValues() {
        assertEquals("compact", UiStyleConfig.normalizeDensity(" COMPACT "))
        assertEquals("comfortable", UiStyleConfig.normalizeDensity("unknown"))
        assertEquals("comfortable", UiStyleConfig.normalizeDensity(null))

        assertEquals("glass", UiStyleConfig.normalizeCardStyle("Glass"))
        assertEquals("cards", UiStyleConfig.normalizeCardStyle("flat"))

        assertEquals("large", UiStyleConfig.normalizeFontScale("LARGE"))
        assertEquals("normal", UiStyleConfig.normalizeFontScale("huge"))

        assertEquals("pill", UiStyleConfig.normalizeCornerStyle("pill"))
        assertEquals("rounded", UiStyleConfig.normalizeCornerStyle(""))

        assertEquals("standard", UiStyleConfig.normalizeBottomBar("Standard"))
        assertEquals("floating", UiStyleConfig.normalizeBottomBar("dock"))
    }

    @Test
    fun returnsExpectedMetricsAndLabels() {
        assertEquals(0.92f, UiStyleConfig.fontScaleMultiplier("small"), 0.001f)
        assertEquals(1.0f, UiStyleConfig.fontScaleMultiplier("normal"), 0.001f)
        assertEquals(1.10f, UiStyleConfig.fontScaleMultiplier("large"), 0.001f)

        assertEquals(40, UiStyleConfig.avatarSizeDp("compact"))
        assertEquals(46, UiStyleConfig.avatarSizeDp("comfortable"))
        assertEquals(52, UiStyleConfig.avatarSizeDp("spacious"))

        assertEquals(7, UiStyleConfig.rowVerticalPaddingDp("compact"))
        assertEquals(11, UiStyleConfig.rowVerticalPaddingDp("comfortable"))
        assertEquals(15, UiStyleConfig.rowVerticalPaddingDp("spacious"))

        assertEquals(10, UiStyleConfig.cornerRadiusDp("subtle"))
        assertEquals(18, UiStyleConfig.cornerRadiusDp("rounded"))
        assertEquals(24, UiStyleConfig.cornerRadiusDp("pill"))

        assertEquals("Minimal", UiStyleConfig.cardStyleLabel("hairline"))
        assertEquals("Cards", UiStyleConfig.cardStyleLabel("cards"))
        assertEquals("Glass", UiStyleConfig.cardStyleLabel("glass"))
        assertEquals("Floating", UiStyleConfig.bottomBarLabel("floating"))
        assertEquals("Standard", UiStyleConfig.bottomBarLabel("standard"))
    }
}
