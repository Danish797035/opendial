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

    @Test
    fun individualCallSummaryShowsDirectionAndDuration() {
        assertEquals("Incoming · 2:15", RecentsStyle.callRecordSummary(CallLog.Calls.INCOMING_TYPE, 135))
        assertEquals("Outgoing · 0:07", RecentsStyle.callRecordSummary(CallLog.Calls.OUTGOING_TYPE, 7))
        assertEquals("Outgoing", RecentsStyle.callRecordSummary(CallLog.Calls.OUTGOING_TYPE, 0))
        assertEquals("Missed call", RecentsStyle.callRecordSummary(CallLog.Calls.MISSED_TYPE, 0))
        assertEquals("Rejected", RecentsStyle.callRecordSummary(CallLog.Calls.REJECTED_TYPE, 0))
    }

    @Test
    fun fullHistorySubtitleShowsCallTypeAndDuration() {
        assertEquals("Incoming call · 2:15", RecentsStyle.callTypeWithDuration(CallLog.Calls.INCOMING_TYPE, 135))
        assertEquals("Missed call · 0:00", RecentsStyle.callTypeWithDuration(CallLog.Calls.MISSED_TYPE, 0))
    }

    @Test
    fun countsSummaryListsAllThreeDirectionsAndOtherWhenPresent() {
        val counts = RecentCallCounts(total = 4, incoming = 1, outgoing = 1, missed = 2)
        assertEquals("Incoming 1 · Outgoing 1 · Missed 2", RecentsStyle.countsSummary(counts))
        val withOther = counts.copy(total = 5)
        assertEquals("Incoming 1 · Outgoing 1 · Missed 2 · Other 1", RecentsStyle.countsSummary(withOther))
    }

    @Test
    fun missedBadgeLabelShowsMissedCount() {
        assertEquals("1 missed", RecentsStyle.missedBadgeLabel(1))
        assertEquals("3 missed", RecentsStyle.missedBadgeLabel(3))
    }

    @Test
    fun googleSubtitleShowsMissedAndOutgoingClearly() {
        assertEquals("Missed · 4:01 pm", RecentsStyle.googleRowSubtitle(CallLog.Calls.MISSED_TYPE, 0, "4:01 pm"))
        assertEquals("Rejected · 3:50 pm", RecentsStyle.googleRowSubtitle(CallLog.Calls.REJECTED_TYPE, 0, "3:50 pm"))
        assertEquals("Blocked · 2:10 pm", RecentsStyle.googleRowSubtitle(CallLog.Calls.BLOCKED_TYPE, 0, "2:10 pm"))
        assertEquals("Outgoing · 1:25 · 5:39 pm", RecentsStyle.googleRowSubtitle(CallLog.Calls.OUTGOING_TYPE, 85, "5:39 pm"))
        assertEquals("Outgoing · No answer · 5:39 pm", RecentsStyle.googleRowSubtitle(CallLog.Calls.OUTGOING_TYPE, 0, "5:39 pm"))
        assertEquals("Incoming · 2:10 · 4:15 pm", RecentsStyle.googleRowSubtitle(CallLog.Calls.INCOMING_TYPE, 130, "4:15 pm"))
        assertEquals("Incoming · 4:15 pm", RecentsStyle.googleRowSubtitle(CallLog.Calls.INCOMING_TYPE, 0, "4:15 pm"))
    }
}
