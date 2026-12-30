package com.danish.opendial.util

import android.provider.CallLog
import com.danish.opendial.data.CallLogItem

/** Direction breakdown for one grouped Recents row. */
data class RecentCallCounts(
    val total: Int,
    val incoming: Int,
    val outgoing: Int,
    val missed: Int
) {
    /** Voicemail, blocked or other call types outside the three main buckets. */
    val other: Int get() = (total - incoming - outgoing - missed).coerceAtLeast(0)
}

/** One Recents row: all calls from the same number collapsed under the latest call. */
data class RecentCallGroup(
    val key: String,
    val number: String,
    val items: List<CallLogItem>
) {
    val latest: CallLogItem get() = items.first()
    val counts: RecentCallCounts = RecentsGrouping.counts(items)
    val count: Int get() = counts.total
}

/**
 * Groups call-log entries Google-Dialer style: repeated incoming / missed / outgoing
 * calls from the same number share a single row with a count badge instead of filling
 * the page with duplicate rows. Order follows the latest call in each group.
 *
 * Duplicate entries carrying the same call-log id are ignored so an overlapping refresh
 * can never inflate total or direction counts; each remaining record keeps its original
 * timestamp and order.
 */
object RecentsGrouping {
    fun group(items: List<CallLogItem>): List<RecentCallGroup> {
        if (items.isEmpty()) return emptyList()
        val buckets = LinkedHashMap<String, MutableList<CallLogItem>>()
        val seenIds = HashSet<Long>()
        for (item in items) {
            if (item.id > 0 && !seenIds.add(item.id)) continue
            val normalized = PhoneUtils.normalize(item.number)
            val key = when {
                normalized.isNotEmpty() -> "num:$normalized"
                item.number.isNotBlank() -> "raw:${item.number.trim()}"
                // Unknown / withheld callers stay separate instead of merging into one row.
                else -> "unknown:${item.id}"
            }
            buckets.getOrPut(key) { mutableListOf() }.add(item)
        }
        return buckets.map { (key, calls) ->
            val sorted = calls.sortedByDescending { it.date }
            RecentCallGroup(key = key, number = sorted.first().number, items = sorted)
        }.sortedByDescending { it.latest.date }
    }

    /** Counts each call type using unique records. Rejected calls count as missed, matching the Missed filter. */
    fun counts(items: List<CallLogItem>): RecentCallCounts {
        var incoming = 0
        var outgoing = 0
        var missed = 0
        for (item in items) {
            when (item.type) {
                CallLog.Calls.INCOMING_TYPE -> incoming++
                CallLog.Calls.OUTGOING_TYPE -> outgoing++
                CallLog.Calls.MISSED_TYPE, CallLog.Calls.REJECTED_TYPE -> missed++
            }
        }
        return RecentCallCounts(
            total = items.size,
            incoming = incoming,
            outgoing = outgoing,
            missed = missed
        )
    }
}
