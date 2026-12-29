package com.danish.opendial.util

import android.provider.CallLog

/** Copy and avatar rules for the Recents call cards. */
object RecentsStyle {
    /** Call-type subtitle shown under the caller name, e.g. "Outgoing call". */
    fun callTypeLabel(type: Int): String = when (type) {
        CallLog.Calls.INCOMING_TYPE -> "Incoming call"
        CallLog.Calls.OUTGOING_TYPE -> "Outgoing call"
        CallLog.Calls.MISSED_TYPE -> "Missed call"
        CallLog.Calls.REJECTED_TYPE -> "Rejected call"
        CallLog.Calls.VOICEMAIL_TYPE -> "Voicemail"
        CallLog.Calls.BLOCKED_TYPE -> "Blocked call"
        else -> "Call"
    }

    /** Subtitle for a grouped Recents row: "Missed call" for one call, "Missed call · 3 calls" for many. */
    fun callTypeSummary(type: Int, count: Int): String {
        val label = callTypeLabel(type)
        return if (count > 1) "$label · $count calls" else label
    }

    /** Digits (unsaved numbers) use the blue gradient avatar; letters (named callers) use pink. */
    fun avatarGradient(initial: String): String =
        if (initial.firstOrNull()?.isDigit() == true) "blue" else "pink"
}
