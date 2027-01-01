package com.danish.opendial.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TabConfigTest {

    @Test
    fun normalizeRestoresMissingAndPreventsAllHidden() {
        val cfg = TabConfig.normalize(
            rawOrder = listOf("CONTACTS", "UNKNOWN"),
            rawHidden = TabConfig.DEFAULT_ORDER.toSet(),
            rawDefault = "NOTES"
        )
        assertEquals(listOf("CONTACTS", "FAVOURITES", "RECENTS", "NOTES"), cfg.order)
        assertFalse("RECENTS" in cfg.hidden)
        assertEquals("RECENTS", cfg.effectiveDefaultTab)
    }

    @Test
    fun moveAndToggleVisibilityRespectConstraints() {
        var cfg = TabConfig.Config()
        cfg = TabConfig.moveUp(cfg, "RECENTS")
        assertEquals("RECENTS", cfg.order.first())

        cfg = TabConfig.moveDown(cfg, "RECENTS")
        assertEquals(1, cfg.order.indexOf("RECENTS"))

        cfg = TabConfig.toggleVisibility(cfg, "NOTES")
        cfg = TabConfig.toggleVisibility(cfg, "CONTACTS")
        cfg = TabConfig.toggleVisibility(cfg, "FAVOURITES")
        assertEquals(listOf("RECENTS"), cfg.visible)

        // Cannot hide the last remaining tab.
        val blocked = TabConfig.toggleVisibility(cfg, "RECENTS")
        assertEquals(listOf("RECENTS"), blocked.visible)
        assertTrue(blocked.effectiveDefaultTab == "RECENTS")
    }
}
