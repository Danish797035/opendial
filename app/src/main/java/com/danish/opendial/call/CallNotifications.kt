package com.danish.opendial.call

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.danish.opendial.InCallActivity
import com.danish.opendial.R

class CallNotifications(private val context: Context) {

    private val manager = NotificationManagerCompat.from(context)

    init {
        createChannel()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val systemManager = context.getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_calls),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_calls_desc)
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                setShowBadge(false)
            }
            systemManager?.createNotificationChannel(channel)
        }
    }

    fun show(state: InCallManager.CallUiState) {
        val launchIntent = Intent(context, InCallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            100,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val caller = state.displayName?.takeIf { it.isNotBlank() }
            ?: state.number.ifBlank { "Unknown number" }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_call)
            .setColor(ContextCompat.getColor(context, R.color.call_green))
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setAutoCancel(false)
            .setContentIntent(contentIntent)

        if (state.isRinging) {
            builder.setContentTitle("Incoming call")
            builder.setContentText(caller)
            builder.setFullScreenIntent(contentIntent, true)
            builder.addAction(
                R.drawable.ic_call_end,
                "Decline",
                broadcastAction(CallActionReceiver.ACTION_DECLINE, 2)
            )
            builder.addAction(
                R.drawable.ic_call,
                "Answer",
                broadcastAction(CallActionReceiver.ACTION_ANSWER, 1)
            )
        } else {
            builder.setContentTitle(caller)
            builder.setContentText(
                when {
                    state.isConference -> "Conference call"
                    state.isActive -> if (state.callCount > 1) "Ongoing call · ${state.callCount} calls" else "Ongoing call"
                    state.isHeld -> "Call on hold"
                    state.isDialing -> "Calling…"
                    else -> "Call"
                }
            )
            builder.addAction(
                R.drawable.ic_call_end,
                "Hang up",
                broadcastAction(CallActionReceiver.ACTION_HANGUP, 3)
            )
        }

        try {
            manager.notify(NOTIFICATION_ID, builder.build())
        } catch (_: SecurityException) {
            // Notification permission not granted; the in-call activity is still shown.
        }
    }

    fun cancel() {
        try {
            manager.cancel(NOTIFICATION_ID)
        } catch (_: Exception) {
        }
    }

    private fun broadcastAction(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, CallActionReceiver::class.java).setAction(action)
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val CHANNEL_ID = "opendial_calls"
        private const val NOTIFICATION_ID = 1001
    }
}
