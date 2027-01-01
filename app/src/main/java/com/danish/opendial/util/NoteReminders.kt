package com.danish.opendial.util

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.danish.opendial.MainActivity
import com.danish.opendial.R

object NoteReminders {

    const val CHANNEL_ID = "opendial_note_reminders"
    internal const val ACTION_OPEN_REMINDER = "com.danish.opendial.action.OPEN_NOTE_REMINDER"
    private const val ALARM_REQ_OFFSET = 200_000
    internal const val OPEN_REQ_OFFSET = 300_000
    internal const val NOTIF_ID_OFFSET = 400_000

    internal fun safeRequestCode(noteId: Long, offset: Int): Int {
        val slot = (noteId.toInt() and 0x7FFF_FFFF) % 100_000
        return offset + slot
    }

    internal fun reminderUri(namespace: String, noteId: Long): Uri =
        Uri.parse("opendial-reminder://$namespace/$noteId")

    fun schedule(context: Context, noteId: Long, title: String, body: String, triggerAt: Long) {
        if (noteId <= 0 || triggerAt <= System.currentTimeMillis()) return
        val app = context.applicationContext
        try {
            val alarm = app.getSystemService(AlarmManager::class.java) ?: return
            val intent = Intent(app, NoteReminderReceiver::class.java).apply {
                action = NoteReminderReceiver.ACTION_REMIND
                data = reminderUri("alarm", noteId)
                putExtra(NoteReminderReceiver.EXTRA_ID, noteId)
                putExtra(NoteReminderReceiver.EXTRA_TITLE, title)
                putExtra(NoteReminderReceiver.EXTRA_BODY, body)
            }
            val pending = PendingIntent.getBroadcast(
                app,
                safeRequestCode(noteId, ALARM_REQ_OFFSET),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        } catch (_: Exception) {
        }
    }

    fun cancel(context: Context, noteId: Long) {
        val app = context.applicationContext
        try {
            val alarm = app.getSystemService(AlarmManager::class.java) ?: return
            val intent = Intent(app, NoteReminderReceiver::class.java).apply {
                action = NoteReminderReceiver.ACTION_REMIND
                data = reminderUri("alarm", noteId)
            }
            val pending = PendingIntent.getBroadcast(
                app,
                safeRequestCode(noteId, ALARM_REQ_OFFSET),
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pending != null) {
                alarm.cancel(pending)
                pending.cancel()
            }
        } catch (_: Exception) {
        }
    }

    fun rescheduleAll(context: Context, notes: List<com.danish.opendial.data.Note>) {
        notes.filter { it.reminderAt > System.currentTimeMillis() }.forEach { note ->
            schedule(context, note.id, noteTitle(note), note.text, note.reminderAt)
        }
    }

    fun noteTitle(note: com.danish.opendial.data.Note): String =
        when {
            note.name.isNotBlank() -> note.name
            note.number.isNotBlank() -> note.number
            else -> "Note reminder"
        }
}

class NoteReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REMIND) return
        val id = intent.getLongExtra(EXTRA_ID, 0L)
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "Note reminder" }
        val body = intent.getStringExtra(EXTRA_BODY).orEmpty()

        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager?.createNotificationChannel(
                NotificationChannel(
                    NoteReminders.CHANNEL_ID,
                    "Note reminders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Reminders you set on notes"
                    lockscreenVisibility = Notification.VISIBILITY_PRIVATE
                }
            )
        }
        val openIntent = Intent(context, MainActivity::class.java).apply {
            action = NoteReminders.ACTION_OPEN_REMINDER
            data = NoteReminders.reminderUri("open", id)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("open_notes", true)
        }
        val pending = PendingIntent.getActivity(
            context,
            NoteReminders.safeRequestCode(id, NoteReminders.OPEN_REQ_OFFSET),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val publicNotification = NotificationCompat.Builder(context, NoteReminders.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notes)
            .setContentTitle("OpenDial")
            .setContentText("Call note reminder")
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
        val notification = NotificationCompat.Builder(context, NoteReminders.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notes)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicNotification)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(
                NoteReminders.safeRequestCode(id, NoteReminders.NOTIF_ID_OFFSET),
                notification
            )
        } catch (_: SecurityException) {
        }
    }

    companion object {
        const val ACTION_REMIND = "com.danish.opendial.action.NOTE_REMINDER"
        const val EXTRA_ID = "note_id"
        const val EXTRA_TITLE = "note_title"
        const val EXTRA_BODY = "note_body"
    }
}

/** Re-arms note reminder alarms after a reboot or app update (AlarmManager alarms do not survive either). */
class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val app = context.applicationContext
        val pendingResult = goAsync()
        Thread {
            try {
                val notes = com.danish.opendial.data.NotesRepository.get(app).getAll()
                NoteReminders.rescheduleAll(app, notes)
                val callbacks = com.danish.opendial.data.CallbackReminderRepository.get(app).getPending()
                com.danish.opendial.call.CallbackReminderNotifier.rescheduleAll(app, callbacks)
            } catch (_: Exception) {
            } finally {
                pendingResult.finish()
            }
        }.start()
    }
}
