package com.danish.opendial.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordingNamingTest {

    @Test
    fun numberLabelsAreKeptReadableInFileNames() {
        val stamp = "20261228_143015_123"
        assertEquals(
            "call_+91_98765_43210_20261228_143015_123.m4a",
            RecordingNaming.fileName("+91 98765 43210", stamp)
        )
        assertEquals(
            "+91 98765 43210",
            RecordingNaming.labelFromFileName("call_+91_98765_43210_20261228_143015_123.m4a")
        )
    }

    @Test
    fun lettersAndPunctuationAreSanitized() {
        assertEquals("Mom", RecordingNaming.sanitizeLabel("  Mom  "))
        assertEquals("Dr_Rao", RecordingNaming.sanitizeLabel("Dr. Rao"))
        assertEquals("unknown", RecordingNaming.sanitizeLabel(""))
        assertEquals("unknown", RecordingNaming.sanitizeLabel("   "))
    }

    @Test
    fun missingTimestampStillReturnsAReadableLabel() {
        assertEquals("198", RecordingNaming.labelFromFileName("call_198.m4a"))
        assertEquals("Unknown", RecordingNaming.labelFromFileName(".m4a"))
    }

    @Test
    fun numberLabelsMatchTheSameNumberInAnyFormat() {
        assertTrue(RecordingNaming.matchesNumber("+91 98765 43210", "9876543210"))
        assertTrue(RecordingNaming.matchesNumber("9876543210", "+91 98765 43210"))
        assertTrue(RecordingNaming.matchesNumber("198", "198"))
    }

    @Test
    fun contactNameLabelsMatchTheirContact() {
        assertTrue(RecordingNaming.matchesNumber("Mohan Kumar", "9876543210", "Mohan Kumar"))
        assertTrue(RecordingNaming.matchesNumber("Dr Rao", "9876543210", "Dr. Rao"))
        assertTrue(RecordingNaming.matchesNumber("O Brien", "9876543210", "O'Brien"))
    }

    @Test
    fun unrelatedLabelsDoNotMatchANumber() {
        assertFalse(RecordingNaming.matchesNumber("Mohan Kumar", "9876543210", "Sohan Kumar"))
        assertFalse(RecordingNaming.matchesNumber("198", "199"))
        assertFalse(RecordingNaming.matchesNumber("123 Mohan", "123"))
        assertFalse(RecordingNaming.matchesNumber("", "9876543210"))
    }
}
