package com.danish.opendial.call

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
 * Message (smsto:), and Dismiss actions. All PendingIntents use FLAG_IMMUTABLE.
 */
object MissedCallNotifier {

    private const val CHANNEL_ID = "opendial_missed_calls"

    fun show(context: Context, number: String, displayName: String?) {
        val cleanNumber = number.trim()
        val label = displayName?.takeIf { it.isNotBlank() }
            ?: cleanNumber.ifBlank { "Unknown caller" }
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        ensureChannel(manager)

        val notifId = (cleanNumber.hashCode() and 0x0FFF) + 7000

        val openApp = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context, notifId, openApp,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_call_missed)
            .setContentTitle("Missed call")
            .setContentText(label)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MISSED_CALL)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)

        if (cleanNumber.isNotBlank() && cleanNumber != "Unknown") {
            val callBackIntent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", cleanNumber, null)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            val callBackPi = PendingIntent.getActivity(
                context, notifId + 1, callBackIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(R.drawable.ic_call, "Call back", callBackPi)

            val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", cleanNumber, null)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            val smsPi = PendingIntent.getActivity(
                context, notifId + 2, smsIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(R.drawable.ic_chat, "Message", smsPi)
        }

        val dismissIntent = Intent(context, CallActionReceiver::class.java).apply {
            action = CallActionReceiver.ACTION_DISMISS_MISSED
            putExtra(EXTRA_NOTIFICATION_ID, notifId)
        }
        val dismissPi = PendingIntent.getBroadcast(
            context, notifId + 3, dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        builder.addAction(R.drawable.ic_check, "Dismiss", dismissPi)

        try {
            manager.notify(notifId, builder.build())
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted on Android 13+
        }
    }

    fun dismiss(context: Context, notificationId: Int) {
        try {
            context.getSystemService(NotificationManager::class.java)?.cancel(notificationId)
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
            }
            manager.createNotificationChannel(channel)
        }
    }

    const val EXTRA_NOTIFICATION_ID = "notif_id"
}
