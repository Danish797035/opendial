package com.danish.opendial.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.telecom.TelecomManager
import androidx.core.content.ContextCompat
import com.danish.opendial.InCallActivity
import com.danish.opendial.call.InCallManager
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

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
                    val labels = sims.map { "SIM ${it.slotNumber} · ${it.label}" }.toTypedArray()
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

    fun sendEmail(context: Context, address: String) {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${Uri.encode(address)}"))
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

    fun formatCallDate(timestamp: Long): String {
        if (timestamp <= 0) return ""
        val now = Calendar.getInstance()
        val then = Calendar.getInstance().apply { timeInMillis = timestamp }
        val time = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(timestamp))
        val sameYear = now.get(Calendar.YEAR) == then.get(Calendar.YEAR)
        val dayDiff = now.get(Calendar.DAY_OF_YEAR) - then.get(Calendar.DAY_OF_YEAR)
        return when {
            sameYear && dayDiff == 0 -> "Today, $time"
            sameYear && dayDiff == 1 -> "Yesterday, $time"
            sameYear -> SimpleDateFormat("dd MMM, h:mm a", Locale.getDefault()).format(Date(timestamp))
            else -> SimpleDateFormat("dd MMM yyyy, h:mm a", Locale.getDefault()).format(Date(timestamp))
        }
    }

    fun formatCallTimeOnly(timestamp: Long): String {
        if (timestamp <= 0) return ""
        val now = Calendar.getInstance()
        val then = Calendar.getInstance().apply { timeInMillis = timestamp }
        val sameYear = now.get(Calendar.YEAR) == then.get(Calendar.YEAR)
        val dayDiff = now.get(Calendar.DAY_OF_YEAR) - then.get(Calendar.DAY_OF_YEAR)
        return when {
            sameYear && dayDiff == 0 -> SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(timestamp))
            sameYear && dayDiff == 1 -> "Yesterday"
            sameYear -> SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(timestamp))
            else -> SimpleDateFormat("dd/MM/yy", Locale.getDefault()).format(Date(timestamp))
        }
    }

    fun formatDay(timestamp: Long): String {
        if (timestamp <= 0) return ""
        val now = Calendar.getInstance()
        val then = Calendar.getInstance().apply { timeInMillis = timestamp }
        val sameYear = now.get(Calendar.YEAR) == then.get(Calendar.YEAR)
        val dayDiff = now.get(Calendar.DAY_OF_YEAR) - then.get(Calendar.DAY_OF_YEAR)
        return when {
            sameYear && dayDiff == 0 -> "Today"
            sameYear && dayDiff == 1 -> "Yesterday"
            sameYear -> SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(timestamp))
            else -> SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(timestamp))
        }
    }

    fun formatTime(timestamp: Long): String =
        if (timestamp <= 0) "" else SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(timestamp))

    fun formatShortDateTime(timestamp: Long): String =
        if (timestamp <= 0) "" else SimpleDateFormat("dd MMM, h:mm a", Locale.getDefault()).format(Date(timestamp))

    fun formatNoteDate(timestamp: Long): String =
        SimpleDateFormat("dd MMM yyyy, h:mm a", Locale.getDefault()).format(Date(timestamp))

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
}
