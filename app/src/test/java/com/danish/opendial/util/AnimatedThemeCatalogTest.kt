package com.danish.opendial.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnimatedThemeCatalogTest {

    @Test
    fun containsEightUniqueAnimPrefixedThemesWithSafeLengths() {
        val themes = AnimatedThemeCatalog.themes
        assertEquals(8, themes.size)
        assertEquals(8, themes.map { it.id }.toSet().size)

        val expectedIds = listOf(
            "anim:aurora_flow",
            "anim:neon_pulse",
            "anim:liquid_ocean",
            "anim:sunset_silk",
            "anim:midnight_gold",
            "anim:oled_orbit",
            "anim:cyber_glow",
            "anim:pastel_glass"
        )
        assertEquals(expectedIds, themes.map { it.id })

        themes.forEach { spec ->
            assertTrue("id must start with anim:", spec.id.startsWith("anim:"))
            assertTrue("id length safe", spec.id.length in 6..40)
            assertTrue("label non-blank and safe", spec.label.isNotBlank() && spec.label.length <= 40)
            assertTrue("tag non-blank and safe", spec.tag.isNotBlank() && spec.tag.length <= 40)
            assertEquals(0xFFL, spec.baseHex ushr 24)
            assertEquals(0xFFL, spec.accent1Hex ushr 24)
            assertEquals(0xFFL, spec.accent2Hex ushr 24)
            assertEquals(0xFFL, spec.accent3Hex ushr 24)
        }
        assertEquals(0xFF000000L, AnimatedThemeCatalog.byId("anim:oled_orbit")?.baseHex)
    }

    @Test
    fun lookupsAndIsAnimatedHandleValidAndInvalidInputs() {
        AnimatedThemeCatalog.themes.forEach { spec ->
            assertTrue(AnimatedThemeCatalog.isAnimated(spec.id))
            assertTrue(AnimatedThemeCatalog.isAnimated(" ${spec.id} "))
            assertEquals(spec, AnimatedThemeCatalog.byId(spec.id))
            assertEquals(spec.label, AnimatedThemeCatalog.labelFor(spec.id))
            assertNotNull(AnimatedThemeCatalog.labelFor(" ${spec.id} "))
        }

        val invalidIds = listOf(null, "", "   ", "rose", "midnight", "anim:", "anim:unknown")
        invalidIds.forEach { bad ->
            assertFalse("expected false for $bad", AnimatedThemeCatalog.isAnimated(bad))
            assertNull("expected null byId for $bad", AnimatedThemeCatalog.byId(bad))
            assertNull("expected null labelFor for $bad", AnimatedThemeCatalog.labelFor(bad))
        }
    }
}
