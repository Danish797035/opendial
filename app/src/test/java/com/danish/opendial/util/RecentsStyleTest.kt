package com.danish.opendial.util

import android.provider.CallLog
import org.junit.Assert.assertEquals
import org.junit.Test

class RecentsStyleTest {

    @Test
    fun outgoingAndIncomingLabels() {
        assertEquals("Outgoing call", RecentsStyle.callTypeLabel(CallLog.Calls.OUTGOING_TYPE))
        assertEquals("Incoming call", RecentsStyle.callTypeLabel(CallLog.Calls.INCOMING_TYPE))
    }

    @Test
    fun missedRejectedAndBlockedLabels() {
        assertEquals("Missed call", RecentsStyle.callTypeLabel(CallLog.Calls.MISSED_TYPE))
        assertEquals("Rejected call", RecentsStyle.callTypeLabel(CallLog.Calls.REJECTED_TYPE))
        assertEquals("Blocked call", RecentsStyle.callTypeLabel(CallLog.Calls.BLOCKED_TYPE))
    }

    @Test
    fun voicemailAndUnknownLabels() {
        assertEquals("Voicemail", RecentsStyle.callTypeLabel(CallLog.Calls.VOICEMAIL_TYPE))
        assertEquals("Call", RecentsStyle.callTypeLabel(0))
    }

    @Test
    fun groupedCallTypeSummaryAddsCountOnlyForRepeats() {
        assertEquals("Missed call", RecentsStyle.callTypeSummary(CallLog.Calls.MISSED_TYPE, 1))
        assertEquals("Missed call · 3 calls", RecentsStyle.callTypeSummary(CallLog.Calls.MISSED_TYPE, 3))
        assertEquals("Outgoing call · 2 calls", RecentsStyle.callTypeSummary(CallLog.Calls.OUTGOING_TYPE, 2))
    }

    @Test
    fun digitInitialsUseBlueGradient() {
        assertEquals("blue", RecentsStyle.avatarGradient("1"))
        assertEquals("blue", RecentsStyle.avatarGradient("198"))
    }

    @Test
    fun letterInitialsUsePinkGradient() {
        assertEquals("pink", RecentsStyle.avatarGradient("J"))
        assertEquals("pink", RecentsStyle.avatarGradient("T"))
        assertEquals("pink", RecentsStyle.avatarGradient(""))
    }
}
