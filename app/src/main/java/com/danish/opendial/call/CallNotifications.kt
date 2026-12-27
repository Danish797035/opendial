package com.danish.opendial.call

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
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
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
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
        val person = Person.Builder()
            .setName(caller)
            .setImportant(true)
            .build()

        val useCallStyle = CallNotificationCopy.usesCallStyle(Build.VERSION.SDK_INT)
        try {
            manager.notify(
                NOTIFICATION_ID,
                buildNotification(state, caller, person, contentIntent, useCallStyle)
            )
        } catch (_: SecurityException) {
            // Notification permission not granted; the in-call activity is still shown.
        } catch (_: RuntimeException) {
            // A notification must never crash a live call. If the platform rejected the
            // CallStyle notification (for example a full-screen intent that was stripped
            // because the permission is missing), retry once as a plain notification.
            if (useCallStyle) {
                try {
                    manager.notify(
                        NOTIFICATION_ID,
                        buildNotification(state, caller, person, contentIntent, useCallStyle = false)
                    )
                } catch (_: RuntimeException) {
                }
            }
        }
    }

    private fun buildNotification(
        state: InCallManager.CallUiState,
        caller: String,
        person: Person,
        contentIntent: PendingIntent,
        useCallStyle: Boolean
    ): Notification {
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_call)
            .setColor(ContextCompat.getColor(context, R.color.call_green))
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setAutoCancel(false)
            .setShowWhen(false)
            .setContentIntent(contentIntent)

        if (state.isRinging) {
            builder.setContentTitle("Incoming call")
            builder.setContentText(caller)
            builder.setFullScreenIntent(contentIntent, true)
            val declineIntent = broadcastAction(CallActionReceiver.ACTION_DECLINE, 2)
            val answerIntent = broadcastAction(CallActionReceiver.ACTION_ANSWER, 1)
            if (useCallStyle) {
                builder.setStyle(
                    NotificationCompat.CallStyle.forIncomingCall(person, declineIntent, answerIntent)
                )
            } else {
                builder.addAction(R.drawable.ic_call_end, "Decline", declineIntent)
                builder.addAction(R.drawable.ic_call, "Answer", answerIntent)
            }
        } else {
            val status = CallNotificationCopy.statusText(
                isConference = state.isConference,
                isActive = state.isActive,
                isHeld = state.isHeld,
                isDialing = state.isDialing,
                callCount = state.callCount
            )
            builder.setContentTitle(caller)
            builder.setContentText(status)
            val speaker = CallNotificationCopy.speakerAction(state.isSpeaker)
            val mute = CallNotificationCopy.muteAction(state.isMuted)
            val hangup = CallNotificationCopy.hangupAction()
            val speakerIntent = broadcastAction(CallActionReceiver.ACTION_TOGGLE_SPEAKER, 5)
            val muteIntent = broadcastAction(CallActionReceiver.ACTION_TOGGLE_MUTE, 4)
            val hangUpIntent = broadcastAction(CallActionReceiver.ACTION_HANGUP, 3)
            if (useCallStyle) {
                // Native Android 12+ CallStyle ongoing-call card: caller header with avatar
                // and Speaker / Mute / Hang up pill buttons (the hang-up action is appended
                // by CallStyle itself). CallStyle requires a foreground service or a
                // full-screen intent; attach the call-screen intent to satisfy the platform
                // check (same pattern as the ringing notification).
                builder.setFullScreenIntent(contentIntent, true)
                builder.addAction(iconRes(speaker.icon), speaker.label, speakerIntent)
                builder.addAction(iconRes(mute.icon), mute.label, muteIntent)
                builder.setStyle(
                    NotificationCompat.CallStyle.forOngoingCall(person, hangUpIntent)
                        .setDeclineButtonColorHint(ContextCompat.getColor(context, R.color.call_red))
                )
                state.activeSinceMillis?.let { startedAt ->
                    builder.setWhen(startedAt)
                    builder.setShowWhen(true)
                    builder.setUsesChronometer(true)
                }
            } else {
                // Pre-Android 12 fallback (and retry if the platform rejects CallStyle):
                // custom RemoteViews card with compact Speaker / Mute / red Hang up pills.
                builder.setCustomContentView(ongoingRemoteViews(state, caller, status, expanded = false))
                builder.setCustomBigContentView(ongoingRemoteViews(state, caller, status, expanded = true))
            }
        }
        return builder.build()
    }

    private fun ongoingRemoteViews(
        state: InCallManager.CallUiState,
        caller: String,
        status: String,
        expanded: Boolean
    ): RemoteViews {
        val layout = if (expanded) {
            R.layout.notification_call_ongoing_big
        } else {
            R.layout.notification_call_ongoing_small
        }
        val views = RemoteViews(context.packageName, layout)
        views.setTextViewText(R.id.notif_call_title, caller)
        views.setTextViewText(R.id.notif_call_status, status)
        val speaker = CallNotificationCopy.speakerAction(state.isSpeaker)
        val mute = CallNotificationCopy.muteAction(state.isMuted)
        val hangup = CallNotificationCopy.hangupAction()
        bindOngoingButton(
            views,
            R.id.notif_speaker_button,
            R.id.notif_speaker_icon,
            R.id.notif_speaker_label,
            speaker,
            broadcastAction(CallActionReceiver.ACTION_TOGGLE_SPEAKER, 5),
            if (state.isSpeaker) "Turn speaker off" else "Turn speaker on"
        )
        bindOngoingButton(
            views,
            R.id.notif_mute_button,
            R.id.notif_mute_icon,
            R.id.notif_mute_label,
            mute,
            broadcastAction(CallActionReceiver.ACTION_TOGGLE_MUTE, 4),
            mute.label
        )
        bindOngoingButton(
            views,
            R.id.notif_end_button,
            R.id.notif_end_icon,
            R.id.notif_end_label,
            hangup,
            broadcastAction(CallActionReceiver.ACTION_HANGUP, 3),
            hangup.label
        )
        return views
    }

    private fun bindOngoingButton(
        views: RemoteViews,
        buttonId: Int,
        iconId: Int,
        labelId: Int,
        action: CallActionCopy,
        intent: PendingIntent,
        description: String
    ) {
        views.setImageViewResource(iconId, iconRes(action.icon))
        views.setTextViewText(labelId, action.label)
        views.setContentDescription(buttonId, description)
        views.setOnClickPendingIntent(buttonId, intent)
    }

    private fun iconRes(icon: CallNotificationIcon): Int = when (icon) {
        CallNotificationIcon.MIC -> R.drawable.ic_mic
        CallNotificationIcon.MIC_OFF -> R.drawable.ic_mic_off
        CallNotificationIcon.VOLUME_UP -> R.drawable.ic_volume_up
        CallNotificationIcon.VOLUME_OFF -> R.drawable.ic_volume_off
        CallNotificationIcon.HANGUP -> R.drawable.ic_call_end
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
