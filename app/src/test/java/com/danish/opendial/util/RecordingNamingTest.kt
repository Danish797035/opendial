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

    @Test
    fun recordingsStoppedDuringOrAtTheEndOfACallAttachToThatCall() {
        val call = RecordingNaming.CallWindow(id = 7L, startMillis = 1_000_000L, endMillis = 1_030_000L)
        val recordings = listOf(
            RecordingNaming.RecordingStamp("mid", 1_015_000L),
            RecordingNaming.RecordingStamp("end", 1_030_000L),
            RecordingNaming.RecordingStamp("just-after", 1_050_000L)
        )
        val assigned = RecordingNaming.assignRecordingsToCalls(recordings, listOf(call))
        assertEquals(listOf("mid", "end", "just-after"), assigned[7L])
        assertFalse(assigned.containsKey(null))
    }

    @Test
    fun recordingsWithNoNearbyCallAreUnmatched() {
        val call = RecordingNaming.CallWindow(id = 7L, startMillis = 1_000_000L, endMillis = 1_030_000L)
        val recordings = listOf(
            RecordingNaming.RecordingStamp("today", 5_000_000L),
            RecordingNaming.RecordingStamp("too-early", 800_000L)
        )
        val assigned = RecordingNaming.assignRecordingsToCalls(recordings, listOf(call))
        assertEquals(listOf("today", "too-early"), assigned[null])
        assertFalse(assigned.containsKey(7L))
    }

    @Test
    fun nearestCallWinsAndRecordingsKeepTheirOrder() {
        val older = RecordingNaming.CallWindow(id = 1L, startMillis = 1_000_000L, endMillis = 1_060_000L)
        val newer = RecordingNaming.CallWindow(id = 2L, startMillis = 1_200_000L, endMillis = 1_260_000L)
        val recordings = listOf(
            RecordingNaming.RecordingStamp("first", 1_205_000L),
            RecordingNaming.RecordingStamp("second", 1_250_000L),
            RecordingNaming.RecordingStamp("older", 1_010_000L)
        )
        val assigned = RecordingNaming.assignRecordingsToCalls(recordings, listOf(newer, older))
        assertEquals(listOf("first", "second"), assigned[2L])
        assertEquals(listOf("older"), assigned[1L])
    }
}
