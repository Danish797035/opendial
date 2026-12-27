package com.danish.opendial.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsSearchTest {

    @Test
    fun blankQueryMatchesEverything() {
        assertTrue(SettingsSearch.matches("", "Dial pad", "Dock or Classic"))
        assertTrue(SettingsSearch.matches("   ", "Theme"))
        assertTrue(SettingsSearch.matches("\t\n", null, null))
    }

    @Test
    fun matchingIsCaseInsensitiveAcrossAllFields() {
        assertTrue(SettingsSearch.matches("THEME", "Theme", "Dark", "Appearance", "dark light"))
        assertTrue(SettingsSearch.matches("dock", "Dial pad look", "Dock or Classic", "Dial pad"))
        assertTrue(SettingsSearch.matches("appearance", "Theme", null, "Appearance"))
        assertTrue(SettingsSearch.matches("dtmf", "Dial pad tone", "On", "Dial pad", "dtmf beep"))
    }

    @Test
    fun everyWordMustMatch() {
        assertTrue(SettingsSearch.matches("dial pad tone", "Dial pad tone", "On", "Dial pad", "dtmf beep"))
        assertFalse(SettingsSearch.matches("dial pad tone", "Dial pad look", "Dock or Classic", "Dial pad"))
        assertFalse(SettingsSearch.matches("theme backup", "Theme", "Dark", "Appearance"))
    }

    @Test
    fun synonymsAndDialpadKeywordsMatch() {
        val title = "Dial pad"
        val keywords = "dialpad dial pad keypad keys numbers tones sound vibration haptic letters digit font " +
            "size spacing padding background colour color shape style corner roundness dock classic look " +
            "vertical position top bottom drag number card suggestion operator sim pixel material " +
            "tonal borderless glass outline mini compact normal large xl preset inter"
        assertTrue(SettingsSearch.matches("dialpad", title, null, "Dial pad", keywords))
        assertTrue(SettingsSearch.matches("keypad", title, null, "Dial pad", keywords))
        assertTrue(SettingsSearch.matches("colour", title, null, "Dial pad", keywords))
        assertTrue(SettingsSearch.matches("pixel", title, null, "Dial pad", keywords))
        assertTrue(SettingsSearch.matches("drag", title, null, "Dial pad", keywords))
        assertTrue(SettingsSearch.matches("material", title, null, "Dial pad", keywords))
        assertTrue(SettingsSearch.matches("borderless mini", title, null, "Dial pad", keywords))
        assertFalse(SettingsSearch.matches("bluetooth", title, null, "Dial pad", keywords))
    }

    @Test
    fun nullFieldsAreTreatedAsEmpty() {
        assertFalse(SettingsSearch.matches("anything", null, null, null))
        assertTrue(SettingsSearch.matches("anything", null, "Anything here", null))
    }
}
