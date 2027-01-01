package com.danish.opendial.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneUtilsTest {

    @Test
    fun normalizeKeepsNumbersUpToTenDigits() {
        assertEquals("12345", PhoneUtils.normalize("12345"))
        assertEquals("9876543210", PhoneUtils.normalize("98765 43210"))
    }

    @Test
    fun normalizeStripsFormattingCharacters() {
        assertEquals("9876543210", PhoneUtils.normalize("(987) 654-3210"))
        assertEquals("123", PhoneUtils.normalize("+1 (2) 3"))
        assertEquals("12345", PhoneUtils.normalize("12.34.5"))
    }

    @Test
    fun normalizeKeepsLastTenDigitsOfLongNumbers() {
        // Country codes (+, 00, leading 0) must not prevent local contact matching.
        assertEquals("9876543210", PhoneUtils.normalize("+91 98765 43210"))
        assertEquals("9876543210", PhoneUtils.normalize("0091-9876543210"))
        assertEquals("9876543210", PhoneUtils.normalize("09876543210"))
        assertEquals("9876543210", PhoneUtils.normalize("9876543210"))
    }

    @Test
    fun normalizeReturnsEmptyWhenThereAreNoDigits() {
        assertEquals("", PhoneUtils.normalize(""))
        assertEquals("", PhoneUtils.normalize("abc-xyz"))
        assertEquals("", PhoneUtils.normalize("   "))
    }

    @Test
    fun looksLikeNumberNeedsAtLeastThreeDigits() {
        assertFalse(PhoneUtils.looksLikeNumber(""))
        assertFalse(PhoneUtils.looksLikeNumber("12"))
        assertFalse(PhoneUtils.looksLikeNumber("abc"))
        assertTrue(PhoneUtils.looksLikeNumber("123"))
        assertTrue(PhoneUtils.looksLikeNumber("Call 12-34"))
        assertTrue(PhoneUtils.looksLikeNumber("+91 98765 43210"))
    }

    @Test
    fun formatDurationHandlesMinutesHoursAndNegatives() {
        assertEquals("0:00", PhoneUtils.formatDuration(0))
        assertEquals("0:00", PhoneUtils.formatDuration(-15))
        assertEquals("0:09", PhoneUtils.formatDuration(9))
        assertEquals("1:05", PhoneUtils.formatDuration(65))
        assertEquals("1:01:01", PhoneUtils.formatDuration(3661))
        assertEquals("12:00:00", PhoneUtils.formatDuration(43_200))
    }

    @Test
    fun hourLabelUsesTweleveHourClock() {
        assertEquals("12:00 AM", PhoneUtils.hourLabel(0))
        assertEquals("1:00 AM", PhoneUtils.hourLabel(1))
        assertEquals("12:00 PM", PhoneUtils.hourLabel(12))
        assertEquals("1:00 PM", PhoneUtils.hourLabel(13))
        assertEquals("11:00 PM", PhoneUtils.hourLabel(23))
        // Out-of-range hours are clamped.
        assertEquals("12:00 AM", PhoneUtils.hourLabel(-3))
        assertEquals("11:00 PM", PhoneUtils.hourLabel(99))
    }

    @Test
    fun defaultDialerWithCallPermissionUsesTelecomPlaceCall() {
        assertEquals(OutgoingCallRoute.TELECOM, outgoingCallRoute(canCall = true, isDefaultDialer = true))
    }

    @Test
    fun nonDefaultDialerWithCallPermissionUsesActionCall() {
        assertEquals(OutgoingCallRoute.CALL, outgoingCallRoute(canCall = true, isDefaultDialer = false))
    }

    @Test
    fun missingCallPermissionFallsBackToDial() {
        assertEquals(OutgoingCallRoute.DIAL, outgoingCallRoute(canCall = false, isDefaultDialer = true))
        assertEquals(OutgoingCallRoute.DIAL, outgoingCallRoute(canCall = false, isDefaultDialer = false))
    }

    @Test
    fun daysSummaryDescribesCommonMasks() {
        assertEquals("Every day", PhoneUtils.daysSummary(0x7F))
        assertEquals("No day", PhoneUtils.daysSummary(0))
        assertEquals("Weekdays", PhoneUtils.daysSummary(0b0011111))
        assertEquals("Weekends", PhoneUtils.daysSummary(0b1100000))
        assertEquals("Mon", PhoneUtils.daysSummary(0b0000001))
        assertEquals("Mon, Wed, Sun", PhoneUtils.daysSummary(0b1000101))
    }

    @Test
    fun formatDisplayNumberFormatsIndianNumbersAndPreservesOthers() {
        assertEquals("+91 92793 81223", PhoneUtils.formatDisplayNumber("+919279381223"))
        assertEquals("+91 92793 81223", PhoneUtils.formatDisplayNumber("919279381223"))
        assertEquals("92793 81223", PhoneUtils.formatDisplayNumber("9279381223"))
        assertEquals("Bobby", PhoneUtils.formatDisplayNumber("Bobby"))
        assertEquals("+1 415 555 1234", PhoneUtils.formatDisplayNumber("+1 415 555 1234"))
        assertEquals("+14155551234", PhoneUtils.formatDisplayNumber("+14155551234"))
        assertEquals("", PhoneUtils.formatDisplayNumber("   "))
    }
}
