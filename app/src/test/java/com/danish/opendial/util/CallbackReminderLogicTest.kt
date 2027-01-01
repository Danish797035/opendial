package com.danish.opendial.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class CallbackReminderLogicTest {

    private val tz: TimeZone = TimeZone.getTimeZone("Asia/Kolkata")
    private val day = CallbackReminderLogic.DAY_MILLIS
    private val hour = CallbackReminderLogic.HOUR_MILLIS
    private val min = CallbackReminderLogic.MINUTE_MILLIS

    private fun at(year: Int, month: Int, dayOfMonth: Int, hourOfDay: Int, minute: Int, second: Int = 0): Long {
        return Calendar.getInstance(tz).apply {
            set(year, month, dayOfMonth, hourOfDay, minute, second)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun unreturnedMissedFiltersAndNormalizesNumbers() {
        val now = at(2027, Calendar.JANUARY, 10, 14, 0)
        val events = listOf(
            CallEvent("+91 98765 43210", CallbackReminderLogic.TYPE_MISSED, now - 3 * hour, 0L, null),
            CallEvent("00919876543210", CallbackReminderLogic.TYPE_MISSED, now - 1 * hour, 0L, "Mom"),
            CallEvent("9123456789", CallbackReminderLogic.TYPE_INCOMING, now - 2 * hour, 45L, "Danish")
        )

        val entries = CallbackReminderLogic.computeUnreturnedMissed(events, emptyList(), now)
        assertEquals(1, entries.size)
        val mom = entries.first()
        assertEquals("+919876543210", mom.normalizedNumber)
        assertEquals("Mom", mom.displayName)
        assertEquals(2, mom.missedCount)
        assertEquals(now - 1 * hour, mom.latestMissedAt)
        assertEquals(null, mom.reminder)
    }

    @Test
    fun distinctInternationalCountryCodesRemainSeparate() {
        val now = at(2027, Calendar.JANUARY, 10, 14, 0)
        val events = listOf(
            CallEvent("+44 20 7946 0123", CallbackReminderLogic.TYPE_MISSED, now - 3 * hour, 0L, "UK"),
            CallEvent("+91 20 7946 0123", CallbackReminderLogic.TYPE_MISSED, now - 2 * hour, 0L, "IN"),
            CallEvent("+442079460123", CallbackReminderLogic.TYPE_OUTGOING, now - 1 * hour, 30L, "UK")
        )

        val entries = CallbackReminderLogic.computeUnreturnedMissed(events, emptyList(), now)
        assertEquals(listOf("+912079460123"), entries.map { it.normalizedNumber })
        assertEquals("IN", entries.first().displayName)
    }

    @Test
    fun callbackAndAnsweredIncomingClearMissedButUnansweredIncomingDoesNot() {
        val now = at(2027, Calendar.JANUARY, 10, 14, 0)
        val events = listOf(
            // Cleared by newer outgoing call (even with 0s duration)
            CallEvent("+91 98765 43210", CallbackReminderLogic.TYPE_MISSED, now - 4 * hour, 0L, "A"),
            CallEvent("00919876543210", CallbackReminderLogic.TYPE_OUTGOING, now - 3 * hour, 0L, "A"),
            // Cleared by newer answered incoming call
            CallEvent("9111111111", CallbackReminderLogic.TYPE_MISSED, now - 4 * hour, 0L, "B"),
            CallEvent("9111111111", CallbackReminderLogic.TYPE_INCOMING, now - 2 * hour, 20L, "B"),
            // NOT cleared by unanswered incoming call (duration == 0)
            CallEvent("9222222222", CallbackReminderLogic.TYPE_MISSED, now - 4 * hour, 0L, "C"),
            CallEvent("9222222222", CallbackReminderLogic.TYPE_INCOMING, now - 2 * hour, 0L, "C")
        )

        val entries = CallbackReminderLogic.computeUnreturnedMissed(events, emptyList(), now)
        assertEquals(listOf("9222222222"), entries.map { it.normalizedNumber })
    }

    @Test
    fun rejectedCallsCountAsMissedAndAggregateWithMissed() {
        val now = at(2027, Calendar.JANUARY, 10, 14, 0)
        val events = listOf(
            CallEvent("9333333333", CallbackReminderLogic.TYPE_REJECTED, now - 3 * hour, 0L, "Recruiter"),
            CallEvent("09333333333", CallbackReminderLogic.TYPE_MISSED, now - 30 * min, 0L, null)
        )

        val entries = CallbackReminderLogic.computeUnreturnedMissed(events, emptyList(), now)
        assertEquals(1, entries.size)
        assertEquals(2, entries.first().missedCount)
        assertEquals("Recruiter", entries.first().displayName)
    }

    @Test
    fun respectsSevenDayWindowCutoff() {
        val now = at(2027, Calendar.JANUARY, 10, 14, 0)
        val events = listOf(
            CallEvent("9444444444", CallbackReminderLogic.TYPE_MISSED, now - 7 * day - 1L, 0L, "Old"),
            CallEvent("9555555555", CallbackReminderLogic.TYPE_MISSED, now - 7 * day + 60_000L, 0L, "Recent")
        )

        val entries = CallbackReminderLogic.computeUnreturnedMissed(events, emptyList(), now, windowDays = 7)
        assertEquals(listOf("9555555555"), entries.map { it.normalizedNumber })
    }

    @Test
    fun missedAfterOlderOutgoingReappearsWithFreshCount() {
        val now = at(2027, Calendar.JANUARY, 10, 14, 0)
        val events = listOf(
            CallEvent("9666666666", CallbackReminderLogic.TYPE_MISSED, now - 6 * hour, 0L, "Alex"),
            CallEvent("9666666666", CallbackReminderLogic.TYPE_OUTGOING, now - 5 * hour, 30L, "Alex"),
            CallEvent("9666666666", CallbackReminderLogic.TYPE_MISSED, now - 2 * hour, 0L, "Alex"),
            CallEvent("9666666666", CallbackReminderLogic.TYPE_MISSED, now - 1 * hour, 0L, "Alex")
        )

        val entries = CallbackReminderLogic.computeUnreturnedMissed(events, emptyList(), now)
        assertEquals(1, entries.size)
        assertEquals(2, entries.first().missedCount)
        assertEquals(now - 1 * hour, entries.first().latestMissedAt)
    }

    @Test
    fun doneReminderSuppressesOnlyCallsAtOrBeforeCreatedAt() {
        val now = at(2027, Calendar.JANUARY, 10, 14, 0)
        val events = listOf(
            CallEvent("9777777777", CallbackReminderLogic.TYPE_MISSED, now - 3 * hour, 0L, "OldDone"),
            CallEvent("9888888888", CallbackReminderLogic.TYPE_MISSED, now - 30 * min, 0L, "NewMissed")
        )
        val reminders = listOf(
            CallbackReminder(
                id = 1L,
                number = "9777777777",
                normalizedNumber = "9777777777",
                name = "OldDone",
                remindAt = now - 2 * hour,
                status = CallbackReminder.STATUS_DONE,
                missedCount = 1,
                createdAt = now - 2 * hour
            ),
            CallbackReminder(
                id = 2L,
                number = "9888888888",
                normalizedNumber = "9888888888",
                name = "NewMissed",
                remindAt = now + 2 * hour,
                status = CallbackReminder.STATUS_DONE,
                missedCount = 1,
                createdAt = now - 1 * hour
            )
        )

        val entries = CallbackReminderLogic.computeUnreturnedMissed(events, reminders, now)
        assertEquals(listOf("9888888888"), entries.map { it.normalizedNumber })
    }

    @Test
    fun pendingReminderAttachesAndSortsDueOverdueFirst() {
        val now = at(2027, Calendar.JANUARY, 10, 14, 0)
        val events = listOf(
            CallEvent("9000000001", CallbackReminderLogic.TYPE_MISSED, now - 10 * min, 0L, "NewestUnscheduled"),
            CallEvent("9000000002", CallbackReminderLogic.TYPE_MISSED, now - 3 * hour, 0L, "OverdueLater"),
            CallEvent("9000000003", CallbackReminderLogic.TYPE_MISSED, now - 5 * hour, 0L, "OverdueEarliest"),
            CallEvent("9000000004", CallbackReminderLogic.TYPE_MISSED, now - 20 * min, 0L, "FutureReminder")
        )
        val reminders = listOf(
            CallbackReminder(10L, "9000000002", "9000000002", "OverdueLater", now - 5 * min, CallbackReminder.STATUS_PENDING, 1, now - 2 * hour),
            CallbackReminder(11L, "9000000003", "9000000003", "OverdueEarliest", now - 30 * min, CallbackReminder.STATUS_PENDING, 1, now - 4 * hour),
            CallbackReminder(12L, "9000000004", "9000000004", "FutureReminder", now + 30 * min, CallbackReminder.STATUS_PENDING, 1, now - 15 * min)
        )

        val entries = CallbackReminderLogic.computeUnreturnedMissed(events, reminders, now)
        assertEquals(
            listOf("9000000003", "9000000002", "9000000001", "9000000004"),
            entries.map { it.normalizedNumber }
        )
        assertEquals(11L, entries[0].reminder?.id)
        assertEquals(12L, entries[3].reminder?.id)
    }

    @Test
    fun formatDueLabelCoversAllBuckets() {
        val now = at(2027, Calendar.JANUARY, 10, 14, 0)
        assertEquals("Overdue", CallbackReminderLogic.formatDueLabel(now - 1_000L, now, tz, Locale.US))
        assertEquals("Overdue", CallbackReminderLogic.formatDueLabel(now, now, tz, Locale.US))
        assertEquals("In <1m", CallbackReminderLogic.formatDueLabel(now + 30_000L, now, tz, Locale.US))
        assertEquals("In 15m", CallbackReminderLogic.formatDueLabel(now + 15 * min, now, tz, Locale.US))
        assertEquals("In 1h", CallbackReminderLogic.formatDueLabel(now + 60 * min, now, tz, Locale.US))

        val tonight = at(2027, Calendar.JANUARY, 10, 20, 0)
        val tonightLabel = CallbackReminderLogic.formatDueLabel(tonight, now, tz, Locale.US)
        assertTrue("Expected Today label, got $tonightLabel", tonightLabel.startsWith("Today,"))

        val tomorrowMorning = at(2027, Calendar.JANUARY, 11, 9, 0)
        val tomorrowLabel = CallbackReminderLogic.formatDueLabel(tomorrowMorning, now, tz, Locale.US)
        assertTrue("Expected Tomorrow label, got $tomorrowLabel", tomorrowLabel.startsWith("Tomorrow,"))

        val nextWeek = at(2027, Calendar.JANUARY, 16, 10, 30)
        val nextWeekLabel = CallbackReminderLogic.formatDueLabel(nextWeek, now, tz, Locale.US)
        assertTrue("Expected date label, got $nextWeekLabel", nextWeekLabel.contains("16 Jan"))
    }

    @Test
    fun nextTonightMillisSwitchesAt1930() {
        val morning = at(2027, Calendar.JANUARY, 10, 8, 15)
        assertEquals(at(2027, Calendar.JANUARY, 10, 20, 0), CallbackReminderLogic.nextTonightMillis(morning, tz))

        val justBeforeCutoff = at(2027, Calendar.JANUARY, 10, 19, 29, 59)
        assertEquals(at(2027, Calendar.JANUARY, 10, 20, 0), CallbackReminderLogic.nextTonightMillis(justBeforeCutoff, tz))

        val atCutoff = at(2027, Calendar.JANUARY, 10, 19, 30, 0)
        assertEquals(at(2027, Calendar.JANUARY, 11, 9, 0), CallbackReminderLogic.nextTonightMillis(atCutoff, tz))

        val lateNight = at(2027, Calendar.JANUARY, 10, 23, 45)
        assertEquals(at(2027, Calendar.JANUARY, 11, 9, 0), CallbackReminderLogic.nextTonightMillis(lateNight, tz))
    }

    @Test
    fun skipsBlankAndUnknownNumbers() {
        val now = at(2027, Calendar.JANUARY, 10, 14, 0)
        val events = listOf(
            CallEvent("", CallbackReminderLogic.TYPE_MISSED, now - min, 0L, null),
            CallEvent("   ", CallbackReminderLogic.TYPE_REJECTED, now - min, 0L, null),
            CallEvent("Unknown", CallbackReminderLogic.TYPE_MISSED, now - min, 0L, null)
        )
        assertTrue(CallbackReminderLogic.computeUnreturnedMissed(events, emptyList(), now).isEmpty())
    }
}
