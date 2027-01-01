package com.danish.opendial.util

import android.provider.CallLog
import com.danish.opendial.data.CallLogItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecentsGroupingTest {

    private fun call(
        id: Long,
        number: String,
        date: Long,
        type: Int = CallLog.Calls.MISSED_TYPE,
        name: String? = null
    ) = CallLogItem(
        id = id,
        number = number,
        cachedName = name,
        date = date,
        durationSec = 0,
        type = type,
        location = null
    )

    @Test
    fun repeatedCallsFromSameNumberBecomeOneGroupWithCount() {
        val items = listOf(
            call(3, "+91 98765 43210", 3000, CallLog.Calls.MISSED_TYPE),
            call(2, "+91 98765 43210", 2000, CallLog.Calls.MISSED_TYPE),
            call(1, "+91 98765 43210", 1000, CallLog.Calls.INCOMING_TYPE)
        )
        val groups = RecentsGrouping.group(items)
        assertEquals(1, groups.size)
        assertEquals(3, groups.first().count)
        assertEquals(3L, groups.first().latest.id)
        assertEquals(listOf(3L, 2L, 1L), groups.first().items.map { it.id })
    }

    @Test
    fun differentlyFormattedCopiesOfTheSameNumberGroupTogether() {
        val items = listOf(
            call(2, "9876543210", 2000),
            call(1, "+91 98765 43210", 1000),
            call(3, "098765-43210", 1500)
        )
        val groups = RecentsGrouping.group(items)
        assertEquals(1, groups.size)
        assertEquals(3, groups.first().count)
        assertEquals(2L, groups.first().latest.id)
        assertEquals("9876543210", groups.first().number)
    }

    @Test
    fun differentNumbersStaySeparateAndSortByLatestCall() {
        val items = listOf(
            call(1, "1111111111", 1000, CallLog.Calls.OUTGOING_TYPE),
            call(2, "2222222222", 3000, CallLog.Calls.INCOMING_TYPE),
            call(3, "1111111111", 2000, CallLog.Calls.MISSED_TYPE)
        )
        val groups = RecentsGrouping.group(items)
        assertEquals(2, groups.size)
        assertEquals("num:2222222222", groups[0].key)
        assertEquals(1, groups[0].count)
        assertEquals("num:1111111111", groups[1].key)
        assertEquals(2, groups[1].count)
        assertEquals(3L, groups[1].latest.id)
        assertEquals(CallLog.Calls.MISSED_TYPE, groups[1].latest.type)
    }

    @Test
    fun unknownOrWithheldNumbersAreNotMergedOrDropped() {
        val items = listOf(
            call(1, "", 3000),
            call(2, "   ", 2500),
            call(3, "Private", 2000),
            call(4, "Private", 1500)
        )
        val groups = RecentsGrouping.group(items)
        // Three groups: two separate blank callers and one explicit "Private" group.
        assertEquals(3, groups.size)
        assertEquals(2, groups.first { it.number == "Private" }.count)
        assertTrue(groups.count { it.number.isBlank() } == 2)
    }

    @Test
    fun emptyInputProducesNoGroups() {
        assertTrue(RecentsGrouping.group(emptyList()).isEmpty())
    }

    @Test
    fun groupCountsIncomingOutgoingAndMissedSeparately() {
        val items = listOf(
            call(6, "9876543210", 6000, CallLog.Calls.MISSED_TYPE),
            call(5, "9876543210", 5000, CallLog.Calls.REJECTED_TYPE),
            call(4, "9876543210", 4000, CallLog.Calls.OUTGOING_TYPE),
            call(3, "9876543210", 3000, CallLog.Calls.INCOMING_TYPE),
            call(2, "9876543210", 2000, CallLog.Calls.INCOMING_TYPE),
            call(1, "9876543210", 1000, CallLog.Calls.VOICEMAIL_TYPE)
        )
        val group = RecentsGrouping.group(items).single()
        assertEquals(6, group.count)
        assertEquals(6, group.counts.total)
        assertEquals(2, group.counts.incoming)
        assertEquals(1, group.counts.outgoing)
        assertEquals(2, group.counts.missed)
        assertEquals(1, group.counts.other)
        assertEquals(listOf(6L, 5L, 4L, 3L, 2L, 1L), group.items.map { it.id })
        assertEquals(listOf(6000L, 5000L, 4000L, 3000L, 2000L, 1000L), group.items.map { it.date })
    }

    @Test
    fun duplicateCallRecordsWithSameIdAreNotCountedTwice() {
        val latest = call(2, "+91 98765 43210", 2000, CallLog.Calls.MISSED_TYPE)
        val older = call(1, "9876543210", 1000, CallLog.Calls.INCOMING_TYPE)
        val groups = RecentsGrouping.group(listOf(latest, latest.copy(), older, older.copy()))
        val group = groups.single()
        assertEquals(2, group.count)
        assertEquals(1, group.counts.incoming)
        assertEquals(1, group.counts.missed)
        assertEquals(listOf(2L, 1L), group.items.map { it.id })
    }

    @Test
    fun duplicateLookingContactsWithDifferentNumbersStaySeparate() {
        val items = listOf(
            call(1, "+91 98765 43210", 1000, CallLog.Calls.INCOMING_TYPE, name = "Amit"),
            call(2, "+91 98765 43211", 2000, CallLog.Calls.MISSED_TYPE, name = "Amit"),
            call(3, "9876543210", 3000, CallLog.Calls.OUTGOING_TYPE, name = "Amit")
        )
        val groups = RecentsGrouping.group(items)
        assertEquals(2, groups.size)
        val merged = groups.first { it.key == "num:9876543210" }
        assertEquals(2, merged.count)
        assertEquals(1, merged.counts.outgoing)
        assertEquals(1, merged.counts.incoming)
        val other = groups.first { it.key == "num:9876543211" }
        assertEquals(1, other.count)
        assertEquals(1, other.counts.missed)
    }

    @Test
    fun deletingCallRecordsUpdatesGroupCountsAndRemovesEmptyGroups() {
        val items = listOf(
            call(3, "1111111111", 3000, CallLog.Calls.MISSED_TYPE),
            call(2, "2222222222", 2500, CallLog.Calls.INCOMING_TYPE),
            call(1, "1111111111", 1000, CallLog.Calls.OUTGOING_TYPE)
        )
        // Delete the latest missed call for 1111111111: group still exists with updated latest/counts.
        val afterDeleteOne = RecentsGrouping.group(items.filter { it.id != 3L })
        assertEquals(2, afterDeleteOne.size)
        assertEquals("num:2222222222", afterDeleteOne[0].key)
        val remaining = afterDeleteOne.first { it.key == "num:1111111111" }
        assertEquals(1, remaining.count)
        assertEquals(0, remaining.counts.missed)
        assertEquals(1, remaining.counts.outgoing)
        assertEquals(1L, remaining.latest.id)
        assertEquals(1000L, remaining.latest.date)

        // Delete every call for 2222222222 so the whole group disappears.
        val afterDeleteGroup = RecentsGrouping.group(items.filter { it.id != 3L && it.id != 2L })
        assertEquals(1, afterDeleteGroup.size)
        assertEquals("num:1111111111", afterDeleteGroup.single().key)
        assertTrue(RecentsGrouping.group(emptyList()).isEmpty())
    }

    @Test
    fun liveRefreshWithNewCallUpdatesExistingGroupAndOrder() {
        // Simulates the list re-queried after a ContentObserver change notification.
        val beforeRefresh = listOf(
            call(1, "1111111111", 1000, CallLog.Calls.INCOMING_TYPE),
            call(2, "2222222222", 2000, CallLog.Calls.OUTGOING_TYPE)
        )
        val before = RecentsGrouping.group(beforeRefresh)
        assertEquals("num:2222222222", before.first().key)

        val afterRefresh = listOf(
            call(3, "1111111111", 3000, CallLog.Calls.MISSED_TYPE),
            call(2, "2222222222", 2000, CallLog.Calls.OUTGOING_TYPE),
            call(1, "1111111111", 1000, CallLog.Calls.INCOMING_TYPE)
        )
        val after = RecentsGrouping.group(afterRefresh)
        assertEquals(2, after.size)
        val updated = after.first()
        assertEquals("num:1111111111", updated.key)
        assertEquals(2, updated.count)
        assertEquals(1, updated.counts.incoming)
        assertEquals(1, updated.counts.missed)
        assertEquals(3L, updated.latest.id)
        assertEquals(listOf(3L, 1L), updated.items.map { it.id })
        assertEquals(1, after[1].count)
    }

    @Test
    fun consecutiveGroupingSplitsMissedFromCallbackAndPreservesChronology() {
        val items = listOf(
            call(1, "9876543210", 1000, CallLog.Calls.MISSED_TYPE),
            call(2, "9876543210", 2000, CallLog.Calls.MISSED_TYPE),
            call(3, "9876543210", 3000, CallLog.Calls.OUTGOING_TYPE),
            call(4, "1111111111", 4000, CallLog.Calls.INCOMING_TYPE),
            call(5, "9876543210", 5000, CallLog.Calls.OUTGOING_TYPE),
            call(6, "9876543210", 6000, CallLog.Calls.OUTGOING_TYPE)
        )
        val groups = RecentsGrouping.groupConsecutive(items)
        // Newest to oldest: Outgoing(2) to 9876, Incoming(1) from 1111, Outgoing(1) to 9876, Missed(2) from 9876.
        assertEquals(4, groups.size)
        assertEquals(2, groups[0].count)
        assertEquals(CallLog.Calls.OUTGOING_TYPE, groups[0].latest.type)
        assertEquals("1111111111", groups[1].number)
        assertEquals(1, groups[2].count)
        assertEquals(CallLog.Calls.OUTGOING_TYPE, groups[2].latest.type)
        assertEquals(2, groups[3].count)
        assertEquals(CallLog.Calls.MISSED_TYPE, groups[3].latest.type)
    }

    @Test
    fun consecutiveGroupingDeduplicatesIdsAndKeepsUnknownsSeparate() {
        val a = call(10, "9876543210", 2000, CallLog.Calls.MISSED_TYPE)
        val u1 = call(11, "", 3000, CallLog.Calls.MISSED_TYPE)
        val u2 = call(12, "", 4000, CallLog.Calls.MISSED_TYPE)
        val groups = RecentsGrouping.groupConsecutive(listOf(a, a.copy(), u1, u2))
        assertEquals(3, groups.size)
        assertEquals(1, groups.first { it.number == "9876543210" }.count)
    }
}
