package com.danish.opendial.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class CallbackReminder(
    val id: Long,
    val number: String,
    val normalizedNumber: String,
    val name: String,
    val remindAt: Long,
    val status: String,
    val missedCount: Int,
    val createdAt: Long
) {
    companion object {
        const val STATUS_PENDING = "PENDING"
        const val STATUS_DONE = "DONE"
    }
}

data class ReturnCallEntry(
    val number: String,
    val normalizedNumber: String,
    val displayName: String,
    val latestMissedAt: Long,
    val missedCount: Int,
    val reminder: CallbackReminder?
)

data class CallEvent(
    val number: String,
    val type: Int,
    val date: Long,
    val durationSec: Long,
    val cachedName: String?
)

/**
 * Pure-Kotlin logic for unreturned missed calls and callback reminder scheduling.
 * Uses integer CallLog type constants so JVM unit tests never touch Android framework stubs.
 */
object CallbackReminderLogic {

    const val TYPE_INCOMING = 1
    const val TYPE_OUTGOING = 2
    const val TYPE_MISSED = 3
    const val TYPE_REJECTED = 5

    const val DEFAULT_WINDOW_DAYS = 7
    const val DAY_MILLIS = 86_400_000L
    const val MINUTE_MILLIS = 60_000L
    const val HOUR_MILLIS = 3_600_000L

    /**
     * Produces a canonical phone-number identity that preserves explicit international country
     * codes (e.g. `+44 20 7946 0123` and `+91 20 7946 0123` stay distinct) and unifies `00` IDD
     * prefixes with `+`, while normalizing single-leading-`0` 11-digit trunk forms.
     */
    fun normalizeNumber(number: String): String {
        val trimmed = number.trim()
        val digits = trimmed.filter { it.isDigit() }
        if (digits.isEmpty()) return ""
        return when {
            trimmed.startsWith("+") -> "+$digits"
            digits.startsWith("00") && digits.length > 10 -> "+${digits.substring(2)}"
            digits.length == 11 && digits.startsWith("0") -> digits.substring(1)
            else -> digits
        }
    }

    /**
     * Computes unreturned missed and rejected calls inside the trailing [windowDays] window.
     * A missed/rejected call is cleared by any newer OUTGOING call or answered INCOMING call
     * (`durationSec > 0`) for the same normalized number, or by a DONE reminder whose
     * `createdAt >= latestMissedAt`.
     *
     * Results are sorted with due/overdue reminders first (oldest due first), then newest missed call.
     */
    fun computeUnreturnedMissed(
        callLog: List<CallEvent>,
        reminders: List<CallbackReminder>,
        now: Long,
        windowDays: Int = DEFAULT_WINDOW_DAYS
    ): List<ReturnCallEntry> {
        if (callLog.isEmpty()) return emptyList()
        val cutoff = now - windowDays.coerceAtLeast(1) * DAY_MILLIS

        val eventsByNumber = LinkedHashMap<String, MutableList<CallEvent>>()
        for (event in callLog) {
            if (event.date < cutoff) continue
            val clean = event.number.trim()
            if (clean.isEmpty() || clean.equals("Unknown", ignoreCase = true)) continue
            val normalized = normalizeNumber(clean)
            if (normalized.isEmpty()) continue
            eventsByNumber.getOrPut(normalized) { mutableListOf() }.add(event)
        }
        if (eventsByNumber.isEmpty()) return emptyList()

        val remindersByNumber = HashMap<String, MutableList<CallbackReminder>>()
        for (reminder in reminders) {
            val key = reminder.normalizedNumber.ifBlank { normalizeNumber(reminder.number) }
            if (key.isEmpty()) continue
            remindersByNumber.getOrPut(key) { mutableListOf() }.add(reminder)
        }

        val result = ArrayList<ReturnCallEntry>(eventsByNumber.size)
        for ((normalized, events) in eventsByNumber) {
            val missedEvents = events.filter { it.type == TYPE_MISSED || it.type == TYPE_REJECTED }
            if (missedEvents.isEmpty()) continue

            val latestMissed = missedEvents.maxByOrNull { it.date } ?: continue
            val latestMissedAt = latestMissed.date

            val lastReturnAt = events
                .filter { it.type == TYPE_OUTGOING || (it.type == TYPE_INCOMING && it.durationSec > 0L) }
                .maxOfOrNull { it.date }

            if (lastReturnAt != null && lastReturnAt > latestMissedAt) continue

            val matchingReminders = remindersByNumber[normalized].orEmpty()
            val suppressedByDone = matchingReminders.any {
                it.status == CallbackReminder.STATUS_DONE && it.createdAt >= latestMissedAt
            }
            if (suppressedByDone) continue

            val pendingReminder = matchingReminders
                .filter { it.status == CallbackReminder.STATUS_PENDING }
                .minByOrNull { it.remindAt }

            val unreturnedCount = if (lastReturnAt == null) {
                missedEvents.size
            } else {
                missedEvents.count { it.date >= lastReturnAt }.coerceAtLeast(1)
            }

            val latestCallNumber = events.maxByOrNull { it.date }?.number?.trim().orEmpty()
            val displayNumber = latestMissed.number.trim().ifBlank { latestCallNumber }
            val resolvedName = events
                .sortedByDescending { it.date }
                .firstNotNullOfOrNull { it.cachedName?.trim()?.takeIf(String::isNotEmpty) }
                ?: pendingReminder?.name?.trim()?.takeIf(String::isNotEmpty)
                ?: matchingReminders.firstNotNullOfOrNull { it.name.trim().takeIf(String::isNotEmpty) }
                ?: displayNumber

            result.add(
                ReturnCallEntry(
                    number = displayNumber,
                    normalizedNumber = normalized,
                    displayName = resolvedName,
                    latestMissedAt = latestMissedAt,
                    missedCount = unreturnedCount,
                    reminder = pendingReminder
                )
            )
        }

        return result.sortedWith(
            compareBy<ReturnCallEntry>(
                { entry -> if (entry.reminder != null && entry.reminder.remindAt <= now) 0 else 1 },
                { entry ->
                    if (entry.reminder != null && entry.reminder.remindAt <= now) {
                        entry.reminder.remindAt
                    } else {
                        Long.MAX_VALUE
                    }
                }
            ).thenByDescending { it.latestMissedAt }
        )
    }

    /** Formats a compact due label such as "Overdue", "In 15m", "In 1h", "Today, 8:00 PM", or "Tomorrow, 9:00 AM". */
    fun formatDueLabel(
        remindAt: Long,
        now: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
        locale: Locale = Locale.US
    ): String {
        if (remindAt <= 0L) return ""
        val diff = remindAt - now
        if (diff <= 0L) return "Overdue"
        if (diff < MINUTE_MILLIS) return "In <1m"
        val minutes = diff / MINUTE_MILLIS
        if (minutes < 60L) return "In ${minutes}m"
        val hours = diff / HOUR_MILLIS
        if (hours < 3L) return "In ${hours}h"

        val nowCal = Calendar.getInstance(timeZone).apply { timeInMillis = now }
        val targetCal = Calendar.getInstance(timeZone).apply { timeInMillis = remindAt }
        val clockFormat = SimpleDateFormat("h:mm a", locale).apply { this.timeZone = timeZone }
        val clock = clockFormat.format(Date(remindAt))

        if (isSameDay(nowCal, targetCal)) return "Today, $clock"
        val tomorrowCal = (nowCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        if (isSameDay(tomorrowCal, targetCal)) return "Tomorrow, $clock"

        val dateClockFormat = SimpleDateFormat("dd MMM, h:mm a", locale).apply {
            this.timeZone = timeZone
        }
        return dateClockFormat.format(Date(remindAt))
    }

    /**
     * Returns today at 20:00 if local time is strictly before 19:30,
     * otherwise tomorrow at 09:00.
     */
    fun nextTonightMillis(
        now: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = now }
        val minutesOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        if (minutesOfDay < 19 * 60 + 30) {
            cal.set(Calendar.HOUR_OF_DAY, 20)
            cal.set(Calendar.MINUTE, 0)
        } else {
            cal.add(Calendar.DAY_OF_YEAR, 1)
            cal.set(Calendar.HOUR_OF_DAY, 9)
            cal.set(Calendar.MINUTE, 0)
        }
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun isSameDay(a: Calendar, b: Calendar): Boolean =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
}
