package com.danish.opendial.util

import android.provider.CallLog
import com.danish.opendial.data.CallLogItem
import org.junit.Assert.assertEquals
import org.junit.Test

class CallStatsTest {

    @Test
    fun computesCountsAndDurationAndFormatsSummary() {
        val now = 1_767_000_000_000L
        val todayStart = CallStats.startOfTodayMillis(now)
        val items = listOf(
            CallLogItem(1, "9876543210", "Mom", todayStart + 10_000L, 125L, CallLog.Calls.INCOMING_TYPE, null),
            CallLogItem(2, "9123456789", "Danish", todayStart + 20_000L, 55L, CallLog.Calls.OUTGOING_TYPE, null),
            CallLogItem(3, "8888812345", null, todayStart + 30_000L, 0L, CallLog.Calls.MISSED_TYPE, null),
            CallLogItem(4, "7777777777", null, todayStart - 2 * 86_400_000L, 60L, CallLog.Calls.REJECTED_TYPE, null)
        )

        val today = CallStats.today(items, now)
        assertEquals(3, today.totalCalls)
        assertEquals(1, today.incoming)
        assertEquals(1, today.outgoing)
        assertEquals(1, today.missed)
        assertEquals(180L, today.totalDurationSec)
        assertEquals("Today: 3 calls · 3m · 1 missed", CallStats.formatSummary("Today", today))

        val week = CallStats.lastSevenDays(items, now)
        assertEquals(4, week.totalCalls)
        assertEquals(2, week.missed)
        assertEquals(240L, week.totalDurationSec)
    }

    @Test
    fun handlesEmptyLogCleanly() {
        val today = CallStats.today(emptyList(), System.currentTimeMillis())
        assertEquals(0, today.totalCalls)
        assertEquals("Today: No calls", CallStats.formatSummary("Today", today))
        val emptyDetailed = CallStats.detailed(emptyList(), 0L)
        assertEquals(0, emptyDetailed.answeredPercent)
        assertEquals(null, emptyDetailed.peakHour)
        assertEquals(24, emptyDetailed.hourlyCounts.size)
        assertEquals(0, emptyDetailed.topCallers.size)
    }

    @Test
    fun detailedComputesTopCallersPeakHourAndAnsweredPercent() {
        val now = 1_767_000_000_000L
        val todayStart = CallStats.startOfTodayMillis(now)
        val items = listOf(
            CallLogItem(1, "9876543210", "Mom", todayStart + 10 * 3_600_000L, 120L, CallLog.Calls.INCOMING_TYPE, null),
            CallLogItem(2, "+91 98765 43210", "Mom", todayStart + 10 * 3_600_000L + 60_000L, 60L, CallLog.Calls.OUTGOING_TYPE, null),
            CallLogItem(3, "9123456789", "Danish", todayStart + 14 * 3_600_000L, 0L, CallLog.Calls.OUTGOING_TYPE, null),
            CallLogItem(4, "8888812345", null, todayStart + 10 * 3_600_000L + 120_000L, 0L, CallLog.Calls.MISSED_TYPE, null)
        )
        val d = CallStats.detailed(items, todayStart)
        assertEquals(4, d.snapshot.totalCalls)
        assertEquals(50, d.answeredPercent) // 2 of 4 answered with duration > 0
        assertEquals(10, d.peakHour)
        assertEquals(3, d.hourlyCounts[10])
        assertEquals("Mom", d.topCallers.first().label)
        assertEquals(2, d.topCallers.first().calls)
        assertEquals(180L, d.topCallers.first().totalDurationSec)
        assertEquals("10 am", CallStats.formatHourLabel(10))
        assertEquals(4, CallStats.lastThirtyDays(items, now).totalCalls)
    }
}
