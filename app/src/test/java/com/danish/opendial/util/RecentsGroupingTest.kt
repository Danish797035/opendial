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
}
