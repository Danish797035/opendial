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

    data class TopCaller(
        val number: String,
        val label: String,
        val calls: Int,
        val totalDurationSec: Long
    )

    data class DetailedStats(
        val snapshot: Snapshot,
        val answeredPercent: Int,
        val peakHour: Int?,
        val hourlyCounts: List<Int>,
        val topCallers: List<TopCaller>
    )

    private fun startOfDaysAgoMillis(nowMillis: Long, daysAgo: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -daysAgo)
        }
        return cal.timeInMillis
    }

    fun startOfTodayMillis(nowMillis: Long): Long = startOfDaysAgoMillis(nowMillis, 0)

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
                CallLog.Calls.MISSED_TYPE,
                CallLog.Calls.REJECTED_TYPE,
                CallLog.Calls.BLOCKED_TYPE -> missed++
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
        compute(items, startOfDaysAgoMillis(nowMillis, 6))

    fun lastThirtyDays(items: List<CallLogItem>, nowMillis: Long): Snapshot =
        compute(items, startOfDaysAgoMillis(nowMillis, 29))

    fun detailed(items: List<CallLogItem>, sinceMillis: Long, topLimit: Int = 5): DetailedStats {
        val safeLimit = topLimit.coerceAtLeast(0)
        val subset = items.filter { it.date >= sinceMillis }
        val snap = compute(subset, sinceMillis)
        val answered = subset.count {
            (it.type == CallLog.Calls.INCOMING_TYPE || it.type == CallLog.Calls.OUTGOING_TYPE) &&
                it.durationSec > 0L
        }
        val eligible = subset.count {
            it.type == CallLog.Calls.INCOMING_TYPE ||
                it.type == CallLog.Calls.OUTGOING_TYPE ||
                it.type == CallLog.Calls.MISSED_TYPE ||
                it.type == CallLog.Calls.REJECTED_TYPE
        }
        val answeredPct = if (eligible == 0) 0 else ((answered * 100) / eligible).coerceIn(0, 100)
        val hours = IntArray(24)
        val cal = Calendar.getInstance()
        subset.forEach { item ->
            cal.timeInMillis = item.date
            val h = cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)
            hours[h]++
        }
        val peak = if (subset.isEmpty()) null else hours.indices.maxByOrNull { hours[it] }
        val top = subset
            .filter { it.number.isNotBlank() }
            .groupBy { PhoneUtils.normalize(it.number).ifEmpty { it.number.trim() } }
            .map { (_, group) ->
                val latest = group.maxByOrNull { it.date } ?: group.first()
                val label = latest.cachedName?.takeIf { it.isNotBlank() } ?: latest.number
                TopCaller(
                    number = latest.number,
                    label = label,
                    calls = group.size,
                    totalDurationSec = group.sumOf { it.durationSec.coerceAtLeast(0L) }
                )
            }
            .sortedWith(compareByDescending<TopCaller> { it.calls }.thenByDescending { it.totalDurationSec })
            .take(safeLimit)
        return DetailedStats(
            snapshot = snap,
            answeredPercent = answeredPct,
            peakHour = peak,
            hourlyCounts = hours.toList(),
            topCallers = top
        )
    }

    fun formatHourLabel(hour: Int): String = when (val h = hour.coerceIn(0, 23)) {
        0 -> "12 am"
        12 -> "12 pm"
        in 1..11 -> "$h am"
        else -> "${h - 12} pm"
    }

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
