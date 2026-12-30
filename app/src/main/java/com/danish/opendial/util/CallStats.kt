package com.danish.opendial.util

import android.provider.CallLog
import com.danish.opendial.data.CallLogItem
import java.util.Calendar

/**
 * Pure-Kotlin call log analytics summary (Today / Last 7 days) computed 100% locally.
 */
object CallStats {

    data class Snapshot(
        val totalCalls: Int,
        val incoming: Int,
        val outgoing: Int,
        val missed: Int,
        val totalDurationSec: Long
    )

    private const val DAY_MS = 24L * 60L * 60L * 1000L

    fun startOfTodayMillis(nowMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun compute(items: List<CallLogItem>, sinceMillis: Long): Snapshot {
        var total = 0
        var incoming = 0
        var outgoing = 0
        var missed = 0
        var duration = 0L

        for (item in items) {
            if (item.date < sinceMillis) continue
            total++
            duration += item.durationSec.coerceAtLeast(0L)
            when (item.type) {
                CallLog.Calls.INCOMING_TYPE -> incoming++
                CallLog.Calls.OUTGOING_TYPE -> outgoing++
                CallLog.Calls.MISSED_TYPE, CallLog.Calls.REJECTED_TYPE -> missed++
            }
        }
        return Snapshot(
            totalCalls = total,
            incoming = incoming,
            outgoing = outgoing,
            missed = missed,
            totalDurationSec = duration
        )
    }

    fun today(items: List<CallLogItem>, nowMillis: Long): Snapshot =
        compute(items, startOfTodayMillis(nowMillis))

    fun lastSevenDays(items: List<CallLogItem>, nowMillis: Long): Snapshot =
        compute(items, startOfTodayMillis(nowMillis) - 6L * DAY_MS)

    fun formatCompactDuration(seconds: Long): String {
        val s = seconds.coerceAtLeast(0L)
        val hours = s / 3600L
        val mins = (s % 3600L) / 60L
        return when {
            hours > 0L -> "${hours}h ${mins}m"
            mins > 0L -> "${mins}m"
            else -> "${s}s"
        }
    }

    fun formatSummary(label: String, snapshot: Snapshot): String {
        if (snapshot.totalCalls == 0) return "$label: No calls"
        val parts = mutableListOf<String>()
        val word = if (snapshot.totalCalls == 1) "call" else "calls"
        parts.add("${snapshot.totalCalls} $word")
        if (snapshot.totalDurationSec > 0L) {
            parts.add(formatCompactDuration(snapshot.totalDurationSec))
        }
        if (snapshot.missed > 0) {
            parts.add("${snapshot.missed} missed")
        }
        return "$label: " + parts.joinToString(" · ")
    }
}
