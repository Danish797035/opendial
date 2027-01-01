package com.danish.opendial.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VCardBuilderTest {

    @Test
    fun buildVCardFormatsStandardContactWithEmail() {
        val vcard = VCardBuilder.buildVCard(
            name = "Rahul Sharma",
            phone = "+91 98765 43210",
            email = "rahul@example.com"
        )
        val expected = listOf(
            "BEGIN:VCARD",
            "VERSION:3.0",
            "FN:Rahul Sharma",
            "N:Rahul Sharma;;;;",
            "TEL;TYPE=CELL:+91 98765 43210",
            "EMAIL:rahul@example.com",
            "END:VCARD"
        ).joinToString("\r\n")
        assertEquals(expected, vcard)
    }

    @Test
    fun buildVCardOmitsEmailWhenNullOrBlank() {
        val noEmail = VCardBuilder.buildVCard("Anita", "9876543210")
        val blankEmail = VCardBuilder.buildVCard("Anita", "9876543210", "   \u200E\t  ")

        assertFalse(noEmail.contains("EMAIL:"))
        assertFalse(blankEmail.contains("EMAIL:"))
        assertEquals(noEmail, blankEmail)
    }

    @Test
    fun buildVCardEscapesSpecialCharactersAndNewlines() {
        val vcard = VCardBuilder.buildVCard(
            name = "A\\B;C,D\r\nE\nF\rG",
            phone = "+919876543210\r\nEMAIL:evil@example.com",
            email = "a;b,c\\d@example.com\nNOTE:x"
        )
        val lines = vcard.split("\r\n")
        assertEquals("BEGIN:VCARD", lines[0])
        assertEquals("VERSION:3.0", lines[1])
        assertEquals("FN:A\\\\B\\;C\\,D\\nE\\nF\\nG", lines[2])
        assertEquals("N:A\\\\B\\;C\\,D\\nE\\nF\\nG;;;;", lines[3])
        assertEquals("TEL;TYPE=CELL:+919876543210\\nEMAIL:evil@example.com", lines[4])
        assertEquals("EMAIL:a\\;b\\,c\\\\d@example.com\\nNOTE:x", lines[5])
        assertEquals("END:VCARD", lines[6])
        assertEquals(7, lines.size)
    }

    @Test
    fun buildVCardStripsControlAndBidiCharacters() {
        val dirtyName = "\u202ERahul\u0000\u0007\t\u007F\u200E\u200F\u202A\u202B\u202C\u202D\u2066\u2067\u2068\u2069"
        val dirtyPhone = "\u2066+91 98765\u0008 43210\u202E"
        val dirtyEmail = "\u200Frahul@example.com\u001B"

        val vcard = VCardBuilder.buildVCard(dirtyName, dirtyPhone, dirtyEmail)
        assertTrue(vcard.contains("FN:Rahul\r\n"))
        assertTrue(vcard.contains("N:Rahul;;;;\r\n"))
        assertTrue(vcard.contains("TEL;TYPE=CELL:+91 98765 43210\r\n"))
        assertTrue(vcard.contains("EMAIL:rahul@example.com\r\n"))
        for (forbidden in listOf('\u0000', '\u0007', '\u0008', '\t', '\u001B', '\u007F', '\u200E', '\u200F', '\u202A', '\u202B', '\u202C', '\u202D', '\u202E', '\u2066', '\u2067', '\u2068', '\u2069')) {
            assertFalse("Unexpected char U+${forbidden.code.toString(16)}", vcard.contains(forbidden))
        }
    }

    @Test
    fun buildVCardHandlesBlankFallbacks() {
        val allBlank = VCardBuilder.buildVCard(" \u200E\r\n\u0007 ", "   ", null)
        assertTrue(allBlank.contains("FN:Unknown\r\n"))
        assertTrue(allBlank.contains("N:Unknown;;;;\r\n"))
        assertFalse(allBlank.contains("TEL;"))
        assertFalse(allBlank.contains("EMAIL:"))

        val phoneOnly = VCardBuilder.buildVCard("  ", "+91 98765 43210")
        assertTrue(phoneOnly.contains("FN:+91 98765 43210\r\n"))
        assertTrue(phoneOnly.contains("N:+91 98765 43210;;;;\r\n"))
        assertTrue(phoneOnly.contains("TEL;TYPE=CELL:+91 98765 43210\r\n"))
    }

    @Test
    fun buildShareTextFormatsSanitizedCard() {
        val full = VCardBuilder.buildShareText(
            name = "Rahul\u202E\nSharma",
            phone = "+91\u200E 98765\r\n43210",
            email = "rahul@example.com\u0007"
        )
        assertEquals("Rahul Sharma\nPhone: +91 98765 43210\nEmail: rahul@example.com", full)

        val noEmail = VCardBuilder.buildShareText("Anita", "98765 43210", "   ")
        assertEquals("Anita\nPhone: 98765 43210", noEmail)

        val phoneOnly = VCardBuilder.buildShareText("", "98765 43210", null)
        assertEquals("Phone: 98765 43210", phoneOnly)

        val allBlank = VCardBuilder.buildShareText("\u200F  ", "\u0000", "\n")
        assertEquals("Unknown", allBlank)
    }
}
