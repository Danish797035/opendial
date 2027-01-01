package com.danish.opendial.call

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.danish.opendial.MainActivity
import com.danish.opendial.R

/**
 * Posts a local smart missed-call notification with Call Back (safe ACTION_DIAL),
 * Message (smsto:), Remind 15m, and Dismiss actions. All PendingIntents use FLAG_IMMUTABLE
 * and a disjoint requestCode/URI namespace so they never collide with NoteReminders.
 */
object MissedCallNotifier {

    private const val CHANNEL_ID = "opendial_missed_calls"
    const val NOTIFICATION_ID = 7000
    private const val REQUEST_CODE_BASE = 600_000
    private const val ACTION_OPEN_MISSED = "com.danish.opendial.action.OPEN_MISSED"

    private val countLock = Any()
    private val missedCounts = mutableMapOf<String, Int>()

    private fun canonicalTag(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.equals("unknown", ignoreCase = true)) return "unknown"
        return com.danish.opendial.util.CallbackReminderLogic.normalizeNumber(trimmed).ifBlank { trimmed }
    }

    fun show(context: Context, number: String, displayName: String?) {
        val cleanNumber = number.trim()
        val tag = canonicalTag(cleanNumber)
        val encodedTag = Uri.encode(tag)
        val label = displayName?.takeIf { it.isNotBlank() }
            ?: cleanNumber.ifBlank { "Unknown caller" }
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        ensureChannel(manager)

        val count = synchronized(countLock) {
            val next = (missedCounts[tag] ?: 0) + 1
            missedCounts[tag] = next
            next
        }
        val title = if (count > 1) "$count missed calls" else "Missed call"
        val publicText = if (count > 1) "New missed calls" else "New missed call"

        // Disjoint requestCode block (+ 200_000) + unique scheme/URI so actions never collide with NoteReminders or each other.
        val reqBase = (tag.hashCode() and 0x7FFF) * 5 + REQUEST_CODE_BASE

        val openApp = Intent(context, MainActivity::class.java).apply {
            action = ACTION_OPEN_MISSED
            data = Uri.parse("opendial-missed://open/$encodedTag")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context, reqBase, openApp,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(context, CallActionReceiver::class.java).apply {
            action = CallActionReceiver.ACTION_DISMISS_MISSED
            data = Uri.parse("opendial-missed://dismiss/$encodedTag")
            putExtra(EXTRA_NOTIFICATION_ID, NOTIFICATION_ID)
            putExtra(EXTRA_NOTIFICATION_TAG, tag)
        }
        val dismissPi = PendingIntent.getBroadcast(
            context, reqBase + 4, dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_call_missed)
            .setContentTitle(title)
            .setContentText(label)
            .setNumber(count)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MISSED_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(
                NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_call_missed)
                    .setContentTitle(title)
                    .setContentText(publicText)
                    .setNumber(count)
                    .build()
            )
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .setDeleteIntent(dismissPi)

        val hasDialableNumber = cleanNumber.isNotBlank() && cleanNumber != "Unknown"
        if (hasDialableNumber) {
            val callBackIntent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", cleanNumber, null)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            val callBackPi = PendingIntent.getActivity(
                context, reqBase + 1, callBackIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(R.drawable.ic_call, "Call back", callBackPi)

            val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", cleanNumber, null)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            val smsPi = PendingIntent.getActivity(
                context, reqBase + 2, smsIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(R.drawable.ic_chat, "Message", smsPi)

            val remindIntent = Intent(context, CallActionReceiver::class.java).apply {
                action = CallActionReceiver.ACTION_REMIND_MISSED
                data = Uri.parse("opendial-missed://remind/$encodedTag")
                putExtra(EXTRA_NOTIFICATION_ID, NOTIFICATION_ID)
                putExtra(EXTRA_NOTIFICATION_TAG, tag)
                putExtra(EXTRA_NUMBER, cleanNumber)
                putExtra(EXTRA_LABEL, label)
            }
            val remindPi = PendingIntent.getBroadcast(
                context, reqBase + 3, remindIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(R.drawable.ic_bell, "Remind 15m", remindPi)
        }
        builder.addAction(R.drawable.ic_check, "Dismiss", dismissPi)

        try {
            manager.notify(tag, NOTIFICATION_ID, builder.build())
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted on Android 13+
        }
    }

    fun dismiss(context: Context, notificationId: Int, tag: String? = null) {
        val resolvedTag = tag?.let { canonicalTag(it) }
        if (resolvedTag != null) {
            synchronized(countLock) {
                missedCounts.remove(resolvedTag)
            }
        }
        try {
            val manager = context.getSystemService(NotificationManager::class.java)
            if (resolvedTag != null) {
                manager?.cancel(resolvedTag, notificationId)
            } else {
                manager?.cancel(notificationId)
            }
        } catch (_: Exception) {
        }
    }

    private fun ensureChannel(manager: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Missed calls",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts for missed calls with quick Call back and Message actions"
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
            }
            manager.createNotificationChannel(channel)
        }
    }

    const val EXTRA_NOTIFICATION_ID = "notif_id"
    const val EXTRA_NOTIFICATION_TAG = "notif_tag"
    const val EXTRA_NUMBER = "missed_number"
    const val EXTRA_LABEL = "missed_label"
}
