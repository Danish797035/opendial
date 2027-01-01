package com.danish.opendial.call

import android.app.AlarmManager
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
import com.danish.opendial.util.CallbackReminder

/**
 * Schedules and displays local callback reminders using CallActionReceiver
 * (no Manifest edit required) and a disjoint 750_000+ requestCode / opendial-callback:// namespace.
 */
object CallbackReminderNotifier {

    const val CHANNEL_ID = "opendial_callback_reminders"
    const val EXTRA_ID = "callback_reminder_id"
    const val EXTRA_NUMBER = "callback_reminder_number"
    const val EXTRA_NAME = "callback_reminder_name"

    private const val ACTION_OPEN_CALLBACK = "com.danish.opendial.action.OPEN_CALLBACK_REMINDER"
    private const val REQUEST_CODE_BASE = 900_000
    private const val NOTIF_ID_BASE = 960_000
    private const val SLOT_MOD = 10_000

    private const val SLOT_ALARM = 0
    private const val SLOT_OPEN = 1
    private const val SLOT_CALL = 2
    private const val SLOT_SNOOZE = 3
    private const val SLOT_DONE = 4

    internal val stateLock = Any()

    internal fun requestCodeFor(id: Long, actionSlot: Int): Int {
        val slot = (id.toInt() and 0x7FFF_FFFF) % SLOT_MOD
        return REQUEST_CODE_BASE + actionSlot * SLOT_MOD + slot
    }

    internal fun notifIdFor(id: Long): Int {
        val slot = (id.toInt() and 0x7FFF_FFFF) % SLOT_MOD
        return NOTIF_ID_BASE + slot
    }

    internal fun notifTagFor(id: Long): String = "cb_$id"

    private fun callbackUri(namespace: String, id: Long): Uri =
        Uri.parse("opendial-callback://$namespace/$id")

    fun schedule(
        context: Context,
        id: Long,
        number: String,
        name: String,
        triggerAtMillis: Long
    ) {
        val cleanNumber = number.trim()
        if (id <= 0L || cleanNumber.isEmpty() || triggerAtMillis <= System.currentTimeMillis()) return
        val app = context.applicationContext
        try {
            val alarm = app.getSystemService(AlarmManager::class.java) ?: return
            val intent = Intent(app, CallActionReceiver::class.java).apply {
                action = CallActionReceiver.ACTION_CALLBACK_FIRE
                data = callbackUri("alarm", id)
                putExtra(EXTRA_ID, id)
                putExtra(EXTRA_NUMBER, cleanNumber)
                putExtra(EXTRA_NAME, name.trim())
            }
            val pending = PendingIntent.getBroadcast(
                app,
                requestCodeFor(id, SLOT_ALARM),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        } catch (_: Exception) {
        }
    }

    fun cancel(context: Context, id: Long) {
        if (id <= 0L) return
        val app = context.applicationContext
        try {
            val alarm = app.getSystemService(AlarmManager::class.java)
            if (alarm != null) {
                val intent = Intent(app, CallActionReceiver::class.java).apply {
                    action = CallActionReceiver.ACTION_CALLBACK_FIRE
                    data = callbackUri("alarm", id)
                }
                val pending = PendingIntent.getBroadcast(
                    app,
                    requestCodeFor(id, SLOT_ALARM),
                    intent,
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )
                if (pending != null) {
                    alarm.cancel(pending)
                    pending.cancel()
                }
            }
        } catch (_: Exception) {
        }
        dismissNotification(app, id)
    }

    fun dismissNotification(context: Context, id: Long) {
        if (id <= 0L) return
        try {
            context.applicationContext.getSystemService(NotificationManager::class.java)
                ?.cancel(notifTagFor(id), notifIdFor(id))
        } catch (_: Exception) {
        }
    }

    fun show(context: Context, id: Long, number: String, name: String) {
        val app = context.applicationContext
        val manager = app.getSystemService(NotificationManager::class.java) ?: return
        ensureChannel(manager)

        val cleanNumber = number.trim()
        val label = name.trim().ifBlank { cleanNumber.ifBlank { "Callback reminder" } }
        val bodyText = if (cleanNumber.isNotBlank() && label != cleanNumber) {
            "$label · $cleanNumber"
        } else {
            label
        }

        val openIntent = Intent(app, MainActivity::class.java).apply {
            action = ACTION_OPEN_CALLBACK
            data = callbackUri("open", id)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_return_calls", true)
        }
        val contentPi = PendingIntent.getActivity(
            app,
            requestCodeFor(id, SLOT_OPEN),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val publicNotification = NotificationCompat.Builder(app, CHANNEL_ID)
            .setSmallIcon(R.drawable.phone_callback_fill)
            .setContentTitle("OpenDial · Callback reminder")
            .setContentText("Tap to view reminder")
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        val builder = NotificationCompat.Builder(app, CHANNEL_ID)
            .setSmallIcon(R.drawable.phone_callback_fill)
            .setContentTitle("Return call")
            .setContentText(bodyText)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicNotification)
            .setAutoCancel(false)
            .setContentIntent(contentPi)

        // Safe ACTION_DIAL avoids OEM default-dialer ACTION_CALL bugs and permission revocation crashes.
        if (cleanNumber.isNotBlank() && !cleanNumber.equals("Unknown", ignoreCase = true)) {
            val callIntent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", cleanNumber, null)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            val callPi = PendingIntent.getActivity(
                app,
                requestCodeFor(id, SLOT_CALL),
                callIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(R.drawable.ic_call, "Call", callPi)
        }

        val snoozeIntent = Intent(app, CallActionReceiver::class.java).apply {
            action = CallActionReceiver.ACTION_CALLBACK_SNOOZE
            data = callbackUri("snooze", id)
            putExtra(EXTRA_ID, id)
            putExtra(EXTRA_NUMBER, cleanNumber)
            putExtra(EXTRA_NAME, name.trim())
        }
        val snoozePi = PendingIntent.getBroadcast(
            app,
            requestCodeFor(id, SLOT_SNOOZE),
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        builder.addAction(R.drawable.ic_alarm, "Snooze 15m", snoozePi)

        val doneIntent = Intent(app, CallActionReceiver::class.java).apply {
            action = CallActionReceiver.ACTION_CALLBACK_DONE
            data = callbackUri("done", id)
            putExtra(EXTRA_ID, id)
        }
        val donePi = PendingIntent.getBroadcast(
            app,
            requestCodeFor(id, SLOT_DONE),
            doneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        builder.addAction(R.drawable.ic_check, "Done", donePi)

        try {
            manager.notify(notifTagFor(id), notifIdFor(id), builder.build())
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted on Android 13+
        }
    }

    fun rescheduleAll(context: Context, reminders: List<CallbackReminder>) {
        val now = System.currentTimeMillis()
        reminders
            .filter { it.status == CallbackReminder.STATUS_PENDING }
            .forEach { reminder ->
                if (reminder.remindAt > now) {
                    schedule(context, reminder.id, reminder.number, reminder.name, reminder.remindAt)
                } else {
                    show(context, reminder.id, reminder.number, reminder.name)
                }
            }
    }

    private fun ensureChannel(manager: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Callback reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Reminders to return missed calls with Call, Snooze, and Done actions"
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
            }
            manager.createNotificationChannel(channel)
        }
    }
}
