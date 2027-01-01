package com.danish.opendial.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WhatsAppLookupTest {

    @Test
    fun matchesSavedWhatsAppJidAcrossLocalAndIntlFormats() {
        val index = WhatsAppLookup.buildIndex(
            rows = listOf(
                1L to "919876543210@s.whatsapp.net",
                2L to "14155551234@s.whatsapp.net"
            ),
            contactsById = emptyMap()
        )
        assertEquals("919876543210", WhatsAppLookup.resolvePhone("919876543210", index))
        assertEquals("919876543210", WhatsAppLookup.resolvePhone("+91 98765-43210", index))
        assertEquals("919876543210", WhatsAppLookup.resolvePhone("9876543210", index))
        assertEquals("919876543210", WhatsAppLookup.resolvePhone("09876543210", index))
        assertEquals("919876543210", WhatsAppLookup.resolvePhone("00919876543210", index))
        // Preserves exact US country code instead of defaulting to 91.
        assertEquals("14155551234", WhatsAppLookup.resolvePhone("4155551234", index))
    }

    @Test
    fun rejectsUnknownAndLongRandomNumbers() {
        val index = WhatsAppLookup.buildIndex(
            rows = listOf(
                1L to "919876543210@s.whatsapp.net",
                2L to "915788888888@s.whatsapp.net"
            ),
            contactsById = emptyMap()
        )
        assertNull(WhatsAppLookup.resolvePhone("985553578888888", index))
        assertNull(WhatsAppLookup.resolvePhone("9876500001", index))
        assertNull(WhatsAppLookup.resolvePhone("12345", index))
        assertNull(WhatsAppLookup.resolvePhone("9876543210", WhatsAppIndex.EMPTY))
        // Explicit foreign country code must NOT collide with a saved Indian number sharing the last 10 digits.
        assertNull(WhatsAppLookup.resolvePhone("+449876543210", index))
        assertNull(WhatsAppLookup.resolvePhone("00449876543210", index))
        // 10-digit explicit international input must NOT hit the bare 10-digit local shortcut.
        val germanCollisionIndex = WhatsAppLookup.buildIndex(
            rows = listOf(1L to "914930123456@s.whatsapp.net"),
            contactsById = emptyMap()
        )
        assertNull(WhatsAppLookup.resolvePhone("+4930123456", germanCollisionIndex))
        assertNull(WhatsAppLookup.resolvePhone("004930123456", germanCollisionIndex))
    }

    @Test
    fun rejectsLidAndFreeTextData1() {
        assertNull(WhatsAppLookup.extractDigitsFromData1("12345678901234@lid"))
        assertNull(WhatsAppLookup.extractDigitsFromData1("Message +91 98765 43210"))
        assertNull(WhatsAppLookup.extractDigitsFromData1(""))
        assertEquals("919876543210", WhatsAppLookup.extractDigitsFromData1("+91 98765 43210"))
        assertEquals("919876543210", WhatsAppLookup.extractDigitsFromData1("919876543210@S.WHATSAPP.NET"))
    }

    @Test
    fun doesNotLightUpNonWhatsAppSecondNumberOnSameContact() {
        val index = WhatsAppLookup.buildIndex(
            rows = listOf(
                10L to "919811111111@s.whatsapp.net",
                20L to null,
                30L to null
            ),
            contactsById = mapOf(
                10L to listOf("+91 98111 11111", "+91 98222 22222"),
                20L to listOf("+91 98333 33333"),
                30L to listOf("+91 98444 44444", "+91 98555 55555")
            )
        )
        assertEquals("919811111111", WhatsAppLookup.resolvePhone("9811111111", index))
        assertNull(WhatsAppLookup.resolvePhone("9822222222", index))
        // Fallback succeeds only for single-number contact with unparseable DATA1.
        assertEquals("919833333333", WhatsAppLookup.resolvePhone("9833333333", index))
        // Ambiguous multi-number contact without DATA1 is not guessed.
        assertNull(WhatsAppLookup.resolvePhone("9844444444", index))
        assertNull(WhatsAppLookup.resolvePhone("9855555555", index))
    }

    @Test
    fun prefersFullIntlDigitsOverBareTenDigitWhenBothExist() {
        val index = WhatsAppLookup.buildIndex(
            rows = listOf(
                1L to "9876543210",
                1L to "919876543210@s.whatsapp.net"
            ),
            contactsById = emptyMap()
        )
        assertEquals("919876543210", WhatsAppLookup.resolvePhone("9876543210", index))
    }
}
