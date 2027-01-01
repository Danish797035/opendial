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

    /**
     * Groups calls the exact Google Phone way: only CONSECUTIVE calls from the same
     * number AND same direction bucket (missed/rejected/blocked vs outgoing vs incoming
     * vs other) collapse together. This guarantees a callback never hides a missed call
     * and preserves true chronological order when callers alternate.
     */
    fun groupConsecutive(items: List<CallLogItem>): List<RecentCallGroup> {
        if (items.isEmpty()) return emptyList()
        val seenIds = HashSet<Long>()
        val sorted = items.sortedByDescending { it.date }.filter { item ->
            if (item.id > 0) seenIds.add(item.id) else true
        }
        val result = mutableListOf<RecentCallGroup>()
        var currentKey: String? = null
        var currentBucket = -1
        var currentItems = mutableListOf<CallLogItem>()

        fun flush() {
            val key = currentKey ?: return
            if (currentItems.isEmpty()) return
            result.add(
                RecentCallGroup(
                    key = "${key}:b$currentBucket:${currentItems.first().id}",
                    number = currentItems.first().number,
                    items = currentItems.toList()
                )
            )
            currentItems = mutableListOf()
        }

        for (item in sorted) {
            val normalized = PhoneUtils.normalize(item.number)
            val key = when {
                normalized.isNotEmpty() -> "num:$normalized"
                item.number.isNotBlank() -> "raw:${item.number.trim()}"
                else -> "unknown:${item.id}"
            }
            val bucket = directionBucket(item.type)
            val canMerge = currentKey == key &&
                currentBucket == bucket &&
                !key.startsWith("unknown:")
            if (canMerge) {
                currentItems.add(item)
            } else {
                flush()
                currentKey = key
                currentBucket = bucket
                currentItems.add(item)
            }
        }
        flush()
        return result
    }

    /** Separates missed/rejected/blocked, outgoing, incoming, and other calls into distinct visual rows. */
    fun directionBucket(type: Int): Int = when (type) {
        CallLog.Calls.MISSED_TYPE, CallLog.Calls.REJECTED_TYPE, CallLog.Calls.BLOCKED_TYPE -> 1
        CallLog.Calls.OUTGOING_TYPE -> 2
        CallLog.Calls.INCOMING_TYPE -> 3
        else -> 4
    }

    /** Counts each call type using unique records. Rejected and blocked calls count as missed, matching RecentsStyle.isMissedType. */
    fun counts(items: List<CallLogItem>): RecentCallCounts {
        var incoming = 0
        var outgoing = 0
        var missed = 0
        for (item in items) {
            when (item.type) {
                CallLog.Calls.INCOMING_TYPE -> incoming++
                CallLog.Calls.OUTGOING_TYPE -> outgoing++
                CallLog.Calls.MISSED_TYPE,
                CallLog.Calls.REJECTED_TYPE,
                CallLog.Calls.BLOCKED_TYPE -> missed++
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
