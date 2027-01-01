package com.danish.opendial.call

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import java.util.concurrent.Executors

class CallActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_ANSWER -> InCallManager.answer()
            ACTION_DECLINE -> InCallManager.reject()
            ACTION_HANGUP -> InCallManager.hangup()
            ACTION_TOGGLE_MUTE -> InCallManager.toggleMute()
            ACTION_TOGGLE_SPEAKER -> InCallManager.toggleSpeaker()
            ACTION_CANCEL_AUTO_REDIAL -> CallAutoRedial.cancel(context)
            ACTION_DISMISS_MISSED -> {
                val notifId = intent.getIntExtra(MissedCallNotifier.EXTRA_NOTIFICATION_ID, -1)
                val notifTag = intent.getStringExtra(MissedCallNotifier.EXTRA_NOTIFICATION_TAG)
                if (notifId >= 0) MissedCallNotifier.dismiss(context, notifId, notifTag)
            }
            ACTION_REMIND_MISSED -> {
                val notifId = intent.getIntExtra(MissedCallNotifier.EXTRA_NOTIFICATION_ID, -1)
                val notifTag = intent.getStringExtra(MissedCallNotifier.EXTRA_NOTIFICATION_TAG)
                val number = intent.getStringExtra(MissedCallNotifier.EXTRA_NUMBER).orEmpty().trim()
                val label = intent.getStringExtra(MissedCallNotifier.EXTRA_LABEL).orEmpty().ifBlank { number }
                val app = context.applicationContext
                if (number.isBlank()) {
                    showToast(app, "Could not set reminder")
                    return
                }
                val triggerAt = System.currentTimeMillis() + 15 * 60_000L
                runAsync(onFailure = { showToast(app, "Could not set reminder") }) {
                    var succeeded = false
                    try {
                        val repo = com.danish.opendial.data.CallbackReminderRepository.get(app)
                        val id = repo.upsertReminder(number, label, triggerAt, missedCount = 1)
                        if (id > 0L) {
                            CallbackReminderNotifier.schedule(app, id, number, label, triggerAt)
                            succeeded = true
                        }
                    } catch (_: Exception) {
                        succeeded = false
                    } finally {
                        if (succeeded) {
                            if (notifId >= 0) MissedCallNotifier.dismiss(app, notifId, notifTag)
                            showToast(app, "Reminder set for 15 minutes")
                        } else {
                            showToast(app, "Could not set reminder")
                        }
                    }
                }
            }
            ACTION_CALLBACK_FIRE -> {
                val id = intent.getLongExtra(CallbackReminderNotifier.EXTRA_ID, 0L)
                if (id <= 0L) return
                val app = context.applicationContext
                runAsync {
                    try {
                        synchronized(CallbackReminderNotifier.stateLock) {
                            val reminder = com.danish.opendial.data.CallbackReminderRepository.get(app).getById(id)
                            val now = System.currentTimeMillis()
                            if (reminder != null &&
                                reminder.status == com.danish.opendial.util.CallbackReminder.STATUS_PENDING &&
                                reminder.remindAt <= now + 10_000L
                            ) {
                                CallbackReminderNotifier.show(app, reminder.id, reminder.number, reminder.name)
                            }
                        }
                    } catch (_: Exception) {
                    }
                }
            }
            ACTION_CALLBACK_SNOOZE -> {
                val id = intent.getLongExtra(CallbackReminderNotifier.EXTRA_ID, 0L)
                if (id <= 0L) return
                val fallbackNumber = intent.getStringExtra(CallbackReminderNotifier.EXTRA_NUMBER).orEmpty()
                val fallbackName = intent.getStringExtra(CallbackReminderNotifier.EXTRA_NAME).orEmpty()
                val app = context.applicationContext
                val newRemindAt = System.currentTimeMillis() + 15 * 60_000L
                runAsync {
                    try {
                        val snoozed = synchronized(CallbackReminderNotifier.stateLock) {
                            val repo = com.danish.opendial.data.CallbackReminderRepository.get(app)
                            if (repo.snooze(id, newRemindAt)) {
                                val current = repo.getById(id)
                                val number = current?.number?.ifBlank { fallbackNumber } ?: fallbackNumber
                                val name = current?.name?.ifBlank { fallbackName } ?: fallbackName
                                CallbackReminderNotifier.dismissNotification(app, id)
                                CallbackReminderNotifier.schedule(app, id, number, name, newRemindAt)
                                true
                            } else {
                                CallbackReminderNotifier.dismissNotification(app, id)
                                false
                            }
                        }
                        if (snoozed) showToast(app, "Snoozed 15 min")
                    } catch (_: Exception) {
                        CallbackReminderNotifier.dismissNotification(app, id)
                    }
                }
            }
            ACTION_CALLBACK_DONE -> {
                val id = intent.getLongExtra(CallbackReminderNotifier.EXTRA_ID, 0L)
                if (id <= 0L) return
                val app = context.applicationContext
                runAsync {
                    try {
                        val marked = synchronized(CallbackReminderNotifier.stateLock) {
                            val ok = com.danish.opendial.data.CallbackReminderRepository.get(app).markDone(id)
                            CallbackReminderNotifier.cancel(app, id)
                            ok
                        }
                        if (marked) showToast(app, "Marked done")
                    } catch (_: Exception) {
                        CallbackReminderNotifier.cancel(app, id)
                    }
                }
            }
        }
    }

    private fun runAsync(onFailure: () -> Unit = {}, block: () -> Unit) {
        val pendingResult = goAsync()
        val task = Runnable {
            try {
                block()
            } finally {
                try {
                    pendingResult.finish()
                } catch (_: Exception) {
                }
            }
        }
        try {
            executor.execute(task)
        } catch (_: Exception) {
            onFailure()
            try {
                pendingResult.finish()
            } catch (_: Exception) {
            }
        }
    }

    private fun showToast(context: Context, message: String) {
        mainHandler.post {
            try {
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
            }
        }
    }

    companion object {
        private val mainHandler = Handler(Looper.getMainLooper())
        private val executor = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "OpenDialCallAction").apply { isDaemon = true }
        }

        const val ACTION_ANSWER = "com.danish.opendial.action.ANSWER_CALL"
        const val ACTION_DECLINE = "com.danish.opendial.action.DECLINE_CALL"
        const val ACTION_HANGUP = "com.danish.opendial.action.HANGUP_CALL"
        const val ACTION_TOGGLE_MUTE = "com.danish.opendial.action.TOGGLE_MUTE"
        const val ACTION_TOGGLE_SPEAKER = "com.danish.opendial.action.TOGGLE_SPEAKER"
        const val ACTION_CANCEL_AUTO_REDIAL = "com.danish.opendial.action.CANCEL_AUTO_REDIAL"
        const val ACTION_DISMISS_MISSED = "com.danish.opendial.action.DISMISS_MISSED"
        const val ACTION_REMIND_MISSED = "com.danish.opendial.action.REMIND_MISSED"
        const val ACTION_CALLBACK_FIRE = "com.danish.opendial.action.CALLBACK_FIRE"
        const val ACTION_CALLBACK_SNOOZE = "com.danish.opendial.action.CALLBACK_SNOOZE"
        const val ACTION_CALLBACK_DONE = "com.danish.opendial.action.CALLBACK_DONE"
    }
}
