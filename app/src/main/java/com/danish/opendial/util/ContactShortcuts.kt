package com.danish.opendial.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.danish.opendial.MainActivity
import com.danish.opendial.R

/**
 * Pins a contact shortcut to the Android home screen using a safe ACTION_DIAL intent
 * (prefills OpenDial without exposing any silent arbitrary-call trigger).
 */
object ContactShortcuts {

    fun pinContact(context: Context, name: String, rawNumber: String) {
        val number = rawNumber.trim()
        if (number.isEmpty()) return
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            Toast.makeText(context, "Launcher does not support pinned shortcuts", Toast.LENGTH_SHORT).show()
            return
        }
        val dialIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_DIAL
            data = Uri.fromParts("tel", number, null)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val label = name.trim().ifBlank { number }
        val digits = number.filter { it.isDigit() }
        val idPart = digits.ifEmpty { (number.hashCode() and 0x7FFF_FFFF).toString() }
        val shortcut = ShortcutInfoCompat.Builder(context, "opendial_contact_$idPart")
            .setShortLabel(label.take(24))
            .setLongLabel(label.take(40))
            .setIcon(IconCompat.createWithResource(context, R.drawable.ic_call))
            .setIntent(dialIntent)
            .build()
        val ok = try {
            ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
        } catch (_: SecurityException) {
            false
        }
        if (!ok) {
            Toast.makeText(context, "Could not pin shortcut", Toast.LENGTH_SHORT).show()
        }
    }
}
