package com.danish.opendial.util

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.telecom.TelecomManager
import android.telephony.TelephonyManager
import android.view.WindowManager
import androidx.core.content.ContextCompat
import com.danish.opendial.InCallActivity
import com.danish.opendial.call.InCallManager
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** How an outgoing call should be started. */
internal enum class OutgoingCallRoute { TELECOM, CALL, DIAL }

/**
 * Default dialer + CALL_PHONE places the call directly through Telecom (documented API for
 * the ROLE_DIALER holder); other apps use ACTION_CALL with the permission, otherwise ACTION_DIAL.
 */
internal fun outgoingCallRoute(canCall: Boolean, isDefaultDialer: Boolean): OutgoingCallRoute = when {
    canCall && isDefaultDialer -> OutgoingCallRoute.TELECOM
    canCall -> OutgoingCallRoute.CALL
    else -> OutgoingCallRoute.DIAL
}

object PhoneUtils {

    /**
     * Normalises a phone number for local matching only.
     * Keeps digits and compares the last 10 digits when the number is longer,
     * which handles country-code prefixes (+91, 0, etc.) without touching the real number.
     */
    fun normalize(number: String): String {
        val digits = number.filter { it.isDigit() }
        return if (digits.length > 10) digits.takeLast(10) else digits
    }

    fun looksLikeNumber(value: String): Boolean = value.count { it.isDigit() } >= 3

    /**
     * Places a call when CALL_PHONE is granted, otherwise opens the system dialer
     * with the number prefilled. When OpenDial holds the default dialer role, the call
     * is placed directly through Telecom (`TelecomManager.placeCall`, the API Android
     * documents for the default phone app) and our full-screen call page is opened from
     * the foreground UI right away. Using ACTION_CALL from the default dialer launched
     * another dialer activity and left outgoing calls unplaced on some OEM ROMs; and
     * starting the call page from InCallService is blocked by background-activity limits.
     * Calls dialled from OpenDial always open the call page; the "Show full-screen call
     * screen" switch still controls automatic full-screen opening for incoming calls.
     * Never throws to the UI.
     */
    fun call(context: Context, rawNumber: String) {
        val number = rawNumber.trim()
        if (number.isEmpty()) return
        val uri = Uri.fromParts("tel", number, null)
        val canCall = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED
        val route = outgoingCallRoute(canCall, SystemState.isDefaultDialer(context))
        if (route == OutgoingCallRoute.TELECOM) {
            val checkSim = try {
                com.danish.opendial.data.PrefsStore(context).getUiPrefs().callbackSimCheck
            } catch (_: Exception) {
                false
            }
            if (checkSim && context is android.app.Activity) {
                val sims = SimUtils.listSimAccounts(context)
                if (sims.size >= 2) {
                    if (context.isFinishing || context.isDestroyed) return
                    val labels = sims.map { "SIM ${it.slotNumber} · ${it.label}" }.toTypedArray()
                    try {
                        android.app.AlertDialog.Builder(context)
                            .setTitle("Call using")
                            .setItems(labels) { _, which ->
                                val picked = sims.getOrNull(which) ?: return@setItems
                                if (SimUtils.placeCallWithSim(context, number, picked.handle)) {
                                    preOpenCallScreen(context, number)
                                }
                            }
                            .setNegativeButton("Cancel", null)
                            .show()
                    } catch (_: WindowManager.BadTokenException) {
                        // Activity window went away before the picker could be shown.
                    }
                    return
                }
            }
            if (placeCallViaTelecom(context, uri)) {
                preOpenCallScreen(context, number)
                return
            }
        }
        val primary = when (route) {
            OutgoingCallRoute.DIAL -> Intent(Intent.ACTION_DIAL, uri)
            else -> Intent(Intent.ACTION_CALL, uri)
        }
        primary.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(primary)
        } catch (_: Exception) {
            try {
                val fallback = Intent(Intent.ACTION_DIAL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(fallback)
            } catch (_: Exception) {
                // No dialer available on this device.
            }
        }
    }

    private fun placeCallViaTelecom(context: Context, uri: Uri): Boolean = try {
        val telecom = context.applicationContext.getSystemService(TelecomManager::class.java)
        if (telecom == null) {
            false
        } else {
            telecom.placeCall(uri, Bundle())
            true
        }
    } catch (_: Exception) {
        false
    }

    private fun preOpenCallScreen(context: Context, number: String) {
        InCallManager.setPendingOutgoing(number)
        try {
            val intent = Intent(context, InCallActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            InCallManager.clearPending()
        }
    }

    fun sendSms(context: Context, rawNumber: String, body: String = "") {
        val number = rawNumber.trim()
        if (number.isEmpty()) return
        val uri = Uri.fromParts("smsto", number, null)
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (body.isNotBlank()) putExtra("sms_body", body)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    /**
     * Opens a WhatsApp chat for [rawNumber] without saving the contact first.
     * Targets WhatsApp / WhatsApp Business packages directly (zero INTERNET permission required)
     * so missing WhatsApp shows a Toast instead of leaking the number to a browser.
     */
    fun openWhatsApp(context: Context, rawNumber: String, preferredDigits: String? = null) {
        val preferred = preferredDigits?.filter { it.isDigit() }?.takeIf { it.length in 7..15 }
        val trimmed = rawNumber.trimStart()
        val digits = preferred ?: trimmed.filter { it.isDigit() }
        if (digits.length < 7) return
        val intl = when {
            preferred != null -> preferred
            trimmed.startsWith("+") -> digits
            digits.length > 10 && digits.startsWith("00") -> digits.substring(2)
            digits.length == 10 && isIndianDevice(context) -> "91$digits"
            else -> digits
        }
        val uri = Uri.parse("https://api.whatsapp.com/send?phone=$intl")
        for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b")) {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                setPackage(pkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(intent)
                return
            } catch (_: ActivityNotFoundException) {
                // Try next WhatsApp package.
            } catch (_: Exception) {
                // Try next WhatsApp package.
            }
        }
        android.widget.Toast.makeText(
            context,
            "WhatsApp is not installed on this phone",
            android.widget.Toast.LENGTH_SHORT
        ).show()
    }

    private fun isIndianDevice(context: Context): Boolean {
        val tm = try {
            context.applicationContext.getSystemService(TelephonyManager::class.java)
        } catch (_: Exception) {
            null
        }
        val iso = sequenceOf(
            tm?.simCountryIso,
            tm?.networkCountryIso,
            Locale.getDefault().country
        )
            .mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) }
            .firstOrNull()
        return iso.equals("IN", ignoreCase = true)
    }

    fun sendEmail(context: Context, address: String) {
        val trimmed = address.trim()
        if (trimmed.isEmpty()) return
        val intent = Intent(Intent.ACTION_SENDTO, Uri.fromParts("mailto", trimmed, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun addToContacts(context: Context, rawNumber: String) {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            type = ContactsContract.Contacts.CONTENT_TYPE
            putExtra(ContactsContract.Intents.Insert.PHONE, rawNumber)
        }
        try {
            context.startActivity(Intent.createChooser(intent, "Add to contacts").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
        }
    }

    fun viewContact(context: Context, contactId: Long) {
        if (contactId <= 0) return
        val uri = android.content.ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId)
        val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun formatDuration(seconds: Long): String {
        val s = seconds.coerceAtLeast(0)
        val h = s / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, sec)
        else String.format(Locale.US, "%d:%02d", m, sec)
    }

    private class CachedDateFormat(private val pattern: String) {
        private val local = ThreadLocal<Pair<String, SimpleDateFormat>>()

        fun format(timestamp: Long): String {
            val locale = Locale.getDefault()
            val tz = TimeZone.getDefault()
            val key = "${locale.toLanguageTag()}|${tz.id}"
            val cached = local.get()
            val sdf = if (cached != null && cached.first == key) {
                cached.second
            } else {
                SimpleDateFormat(pattern, locale).apply { timeZone = tz }.also {
                    local.set(key to it)
                }
            }
            return sdf.format(Date(timestamp))
        }
    }

    private val timeFormat = CachedDateFormat("h:mm a")
    private val dayMonthFormat = CachedDateFormat("dd MMM")
    private val dayMonthTimeFormat = CachedDateFormat("dd MMM, h:mm a")
    private val fullDateFormat = CachedDateFormat("dd MMM yyyy")
    private val fullDateTimeFormat = CachedDateFormat("dd MMM yyyy, h:mm a")
    private val shortDateFormat = CachedDateFormat("dd/MM/yy")

    private enum class DayRelation { TODAY, YESTERDAY, SAME_YEAR, OTHER_YEAR, FUTURE }

    private fun dayRelation(timestamp: Long, nowMillis: Long = System.currentTimeMillis()): DayRelation {
        val now = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val then = Calendar.getInstance().apply { timeInMillis = timestamp }
        val sameYear = now.get(Calendar.YEAR) == then.get(Calendar.YEAR)
        if (sameYear && now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)) {
            return DayRelation.TODAY
        }
        val yesterday = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
        if (yesterday.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
            yesterday.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
        ) {
            return DayRelation.YESTERDAY
        }
        if (timestamp > nowMillis) return DayRelation.FUTURE
        return if (sameYear) DayRelation.SAME_YEAR else DayRelation.OTHER_YEAR
    }

    fun formatCallDate(timestamp: Long): String {
        if (timestamp <= 0) return ""
        return when (dayRelation(timestamp)) {
            DayRelation.TODAY -> "Today, ${timeFormat.format(timestamp)}"
            DayRelation.YESTERDAY -> "Yesterday, ${timeFormat.format(timestamp)}"
            DayRelation.SAME_YEAR, DayRelation.FUTURE -> dayMonthTimeFormat.format(timestamp)
            DayRelation.OTHER_YEAR -> fullDateTimeFormat.format(timestamp)
        }
    }

    fun formatCallTimeOnly(timestamp: Long): String {
        if (timestamp <= 0) return ""
        return when (dayRelation(timestamp)) {
            DayRelation.TODAY -> timeFormat.format(timestamp)
            DayRelation.YESTERDAY -> "Yesterday"
            DayRelation.SAME_YEAR, DayRelation.FUTURE -> dayMonthFormat.format(timestamp)
            DayRelation.OTHER_YEAR -> shortDateFormat.format(timestamp)
        }
    }

    fun formatDay(timestamp: Long): String {
        if (timestamp <= 0) return ""
        return when (dayRelation(timestamp)) {
            DayRelation.TODAY -> "Today"
            DayRelation.YESTERDAY -> "Yesterday"
            DayRelation.SAME_YEAR, DayRelation.FUTURE -> dayMonthFormat.format(timestamp)
            DayRelation.OTHER_YEAR -> fullDateFormat.format(timestamp)
        }
    }

    fun formatTime(timestamp: Long): String =
        if (timestamp <= 0) "" else timeFormat.format(timestamp)

    fun formatShortDateTime(timestamp: Long): String =
        if (timestamp <= 0) "" else dayMonthTimeFormat.format(timestamp)

    fun formatNoteDate(timestamp: Long): String =
        fullDateTimeFormat.format(timestamp)

    fun hourLabel(hour: Int): String {
        val h = hour.coerceIn(0, 23)
        val ampm = if (h < 12) "AM" else "PM"
        val display = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return "$display:00 $ampm"
    }

    fun daysSummary(mask: Int): String {
        val bits = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val selected = bits.filterIndexed { index, _ -> (mask shr index) and 1 == 1 }
        return when {
            mask and 0x7F == 0x7F -> "Every day"
            selected.isEmpty() -> "No day"
            selected.size == 5 && selected == listOf("Mon", "Tue", "Wed", "Thu", "Fri") -> "Weekdays"
            selected.size == 2 && selected == listOf("Sat", "Sun") -> "Weekends"
            else -> selected.joinToString(", ")
        }
    }

    fun initials(name: String?, fallback: String): String {
        val source = name?.trim().orEmpty().ifEmpty { fallback.trim() }
        if (source.isEmpty()) return "#"
        val first = source.firstOrNull { it.isLetterOrDigit() } ?: return "#"
        return first.uppercase(Locale.getDefault())
    }

    /** Formats raw Indian/10-digit phone numbers for cleaner display without touching dial strings. */
    fun formatDisplayNumber(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.any { it.isLetter() || it == ' ' || it == '-' || it == '(' }) return trimmed
        val digits = trimmed.filter { it.isDigit() }
        return when {
            digits.length == 12 && digits.startsWith("91") ->
                "+91 ${digits.substring(2, 7)} ${digits.substring(7)}"
            digits.length == 10 && digits[0] in '6'..'9' && !trimmed.startsWith("+") ->
                "${digits.substring(0, 5)} ${digits.substring(5)}"
            else -> trimmed
        }
    }
}
