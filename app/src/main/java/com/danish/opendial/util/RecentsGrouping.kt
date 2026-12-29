package com.danish.opendial.util

import com.danish.opendial.data.CallLogItem

/** One Recents row: all calls from the same number collapsed under the latest call. */
data class RecentCallGroup(
    val key: String,
    val number: String,
    val items: List<CallLogItem>
) {
    val latest: CallLogItem get() = items.first()
    val count: Int get() = items.size
}

/**
 * Groups call-log entries Google-Dialer style: repeated incoming / missed / outgoing
 * calls from the same number share a single row with a count badge instead of filling
 * the page with duplicate rows. Order follows the latest call in each group.
 */
object RecentsGrouping {
    fun group(items: List<CallLogItem>): List<RecentCallGroup> {
        if (items.isEmpty()) return emptyList()
        val buckets = LinkedHashMap<String, MutableList<CallLogItem>>()
        for (item in items) {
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
}
