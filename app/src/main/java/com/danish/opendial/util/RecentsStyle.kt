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

    /** Single-word direction label used in the expanded history, e.g. "Incoming". */
    fun callDirectionLabel(type: Int): String = when (type) {
        CallLog.Calls.INCOMING_TYPE -> "Incoming"
        CallLog.Calls.OUTGOING_TYPE -> "Outgoing"
        CallLog.Calls.MISSED_TYPE -> "Missed"
        CallLog.Calls.REJECTED_TYPE -> "Rejected"
        CallLog.Calls.VOICEMAIL_TYPE -> "Voicemail"
        CallLog.Calls.BLOCKED_TYPE -> "Blocked"
        else -> "Call"
    }

    /** Subtitle for a grouped Recents row: "Missed call" for one call, "Missed call · 3 calls" for many. */
    fun callTypeSummary(type: Int, count: Int): String {
        val label = callTypeLabel(type)
        return if (count > 1) "$label · $count calls" else label
    }

    /** Call type plus duration, e.g. "Incoming call · 2:15". */
    fun callTypeWithDuration(type: Int, durationSec: Long): String =
        "${callTypeLabel(type)} · ${PhoneUtils.formatDuration(durationSec)}"

    /** One individual call in an expanded group or row, omitting noisy "0:00" on unanswered/missed calls. */
    fun callRecordSummary(type: Int, durationSec: Long): String = when {
        type == CallLog.Calls.MISSED_TYPE -> "Missed call"
        type == CallLog.Calls.REJECTED_TYPE -> "Rejected"
        durationSec <= 0L -> callDirectionLabel(type)
        else -> "${callDirectionLabel(type)} · ${PhoneUtils.formatDuration(durationSec)}"
    }

    /** Direction breakdown shown at the top of an expanded group. */
    fun countsSummary(counts: RecentCallCounts): String {
        val base = "Incoming ${counts.incoming} · Outgoing ${counts.outgoing} · Missed ${counts.missed}"
        return if (counts.other > 0) "$base · Other ${counts.other}" else base
    }

    /** True for call types highlighted in red (missed, rejected, blocked). */
    fun isMissedType(type: Int): Boolean =
        type == CallLog.Calls.MISSED_TYPE ||
            type == CallLog.Calls.REJECTED_TYPE ||
            type == CallLog.Calls.BLOCKED_TYPE

    /**
     * Google Phone style single-line subtitle with inline timestamp:
     * - Missed: "Missed · 4:01 pm"
     * - Outgoing (answered): "Outgoing · 1:25 · 5:39 pm"
     * - Outgoing (unanswered): "Outgoing · No answer · 5:39 pm"
     * - Incoming (answered): "Incoming · 2:10 · 4:15 pm"
     */
    fun googleRowSubtitle(type: Int, durationSec: Long, timeText: String): String =
        "${googleRecordSummary(type, durationSec)} · $timeText"

    /** Clear Google Phone summary for expanded history rows and detail screens. */
    fun googleRecordSummary(type: Int, durationSec: Long): String = when (type) {
        CallLog.Calls.MISSED_TYPE -> "Missed"
        CallLog.Calls.REJECTED_TYPE -> "Rejected"
        CallLog.Calls.BLOCKED_TYPE -> "Blocked"
        CallLog.Calls.OUTGOING_TYPE ->
            if (durationSec > 0L) "Outgoing · ${PhoneUtils.formatDuration(durationSec)}"
            else "Outgoing · No answer"
        CallLog.Calls.INCOMING_TYPE ->
            if (durationSec > 0L) "Incoming · ${PhoneUtils.formatDuration(durationSec)}"
            else "Incoming"
        CallLog.Calls.VOICEMAIL_TYPE -> "Voicemail"
        else -> "Call"
    }

    /** Compact missed-call badge label, e.g. "2 missed". */
    fun missedBadgeLabel(count: Int): String = "$count missed"

    /** Digits (unsaved numbers) use the blue gradient avatar; letters (named callers) use pink. */
    fun avatarGradient(initial: String): String =
        if (initial.firstOrNull()?.isDigit() == true) "blue" else "pink"
}
