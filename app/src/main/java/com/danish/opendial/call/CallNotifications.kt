package com.danish.opendial.call

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.telecom.Call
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
        createChannels()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val systemManager = context.getSystemService(NotificationManager::class.java)
            val ringing = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_calls),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_calls_desc)
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
                setShowBadge(false)
            }
            // Ongoing calls use their own default-importance channel so the call card
            // settles in the notification panel instead of interrupting as a heads-up card.
            val ongoing = NotificationChannel(
                CHANNEL_ID_ONGOING,
                context.getString(R.string.notification_channel_calls_ongoing),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_calls_ongoing_desc)
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
                setShowBadge(false)
            }
            systemManager?.createNotificationChannels(listOf(ringing, ongoing))
        }
    }

    /**
     * Ringing notification: OpenDial's own iPhone-style smoked-glass RemoteViews card
     * (avatar initial, caller name, green-dot "Incoming call" subtitle and round glossy
     * red Decline / green Answer buttons) with the full-screen call intent on all Android
     * versions. This replaces the stock system CallStyle ringing card, which repeated the
     * caller name as its subtext and did not match OpenDial's design; ongoing calls still
     * keep the native CallStyle panel card.
     */
    fun buildRinging(state: InCallManager.CallUiState, alertOnce: Boolean = true): Notification {
        val caller = callerOf(state)
        val subtitle = CallNotificationCopy.ringingSubtitle(state.simLabel)
        val contentIntent = callScreenIntent()
        val declineIntent = broadcastAction(CallActionReceiver.ACTION_DECLINE, 2)
        val answerIntent = broadcastAction(CallActionReceiver.ACTION_ANSWER, 1)
        return baseBuilder(CHANNEL_ID, alertOnce = alertOnce)
            .setContentTitle(caller)
            .setContentText(subtitle)
            .setShowWhen(true)
            .setFullScreenIntent(contentIntent, true)
            .setContentIntent(contentIntent)
            .setCustomContentView(ringingRemoteViews(true, caller, subtitle, declineIntent, answerIntent))
            .setCustomBigContentView(ringingRemoteViews(false, caller, subtitle, declineIntent, answerIntent))
            .build()
    }

    private fun ringingRemoteViews(
        small: Boolean,
        caller: String,
        subtitle: String,
        declineIntent: PendingIntent,
        answerIntent: PendingIntent
    ): RemoteViews {
        val layout = if (small) {
            R.layout.notification_call_ringing_small
        } else {
            R.layout.notification_call_ringing_big
        }
        val views = RemoteViews(context.packageName, layout)
        views.setTextViewText(R.id.notif_ring_avatar, CallNotificationCopy.callerInitial(caller))
        views.setTextViewText(R.id.notif_ring_title, caller)
        views.setTextViewText(R.id.notif_ring_subtitle, subtitle)
        val declineId = if (small) R.id.notif_ring_decline_small else R.id.notif_ring_decline
        val answerId = if (small) R.id.notif_ring_answer_small else R.id.notif_ring_answer
        views.setOnClickPendingIntent(declineId, declineIntent)
        views.setOnClickPendingIntent(answerId, answerIntent)
        views.setContentDescription(declineId, "Decline call")
        views.setContentDescription(answerId, "Answer call")
        return views
    }

    /** Posts the ringing notification through NotificationManagerCompat with safe fallback. */
    fun notifyRinging(state: InCallManager.CallUiState, alertOnce: Boolean = true) {
        try {
            manager.notify(NOTIFICATION_ID, buildRinging(state, alertOnce = alertOnce))
        } catch (_: SecurityException) {
            // Notification permission not granted; the in-call activity is still shown.
        } catch (_: RuntimeException) {
            // A notification must never crash a live call. Fall back to plain Answer / Decline
            // actions on all Android versions (including API 24–30).
            try {
                manager.notify(NOTIFICATION_ID, buildRingingPlain(state, alertOnce = alertOnce))
            } catch (_: RuntimeException) {
            }
        }
    }

    private fun buildRingingPlain(state: InCallManager.CallUiState, alertOnce: Boolean = true): Notification {
        val caller = callerOf(state)
        val contentIntent = callScreenIntent()
        val declineIntent = broadcastAction(CallActionReceiver.ACTION_DECLINE, 2)
        val answerIntent = broadcastAction(CallActionReceiver.ACTION_ANSWER, 1)
        return baseBuilder(CHANNEL_ID, alertOnce = alertOnce)
            .setContentTitle("Incoming call")
            .setContentText(caller)
            .setFullScreenIntent(contentIntent, true)
            .setContentIntent(contentIntent)
            .addAction(R.drawable.ic_call_end, "Decline", declineIntent)
            .addAction(R.drawable.ic_call, "Answer", answerIntent)
            .build()
    }

    /**
     * Ongoing-call notification meant to be posted with Service.startForeground().
     *
     * On Android 12+ this uses the native CallStyle card WITHOUT a full-screen intent:
     * the foreground service (phoneCall type) makes CallStyle valid and keeps the card
     * in the notification panel instead of firing a heads-up overlay over the home screen.
     */
    fun buildOngoing(state: InCallManager.CallUiState): Notification {
        return buildOngoingNotification(state, CallNotificationCopy.usesCallStyle(Build.VERSION.SDK_INT))
    }

    /**
     * Fallback ongoing-call notification posted through NotificationManagerCompat when the
     * platform does not allow starting the foreground service (for example a background
     * start restriction). It uses the custom RemoteViews card and never needs CallStyle or
     * a full-screen intent, so it still lands in the notification panel.
     */
    fun notifyOngoingPlain(state: InCallManager.CallUiState) {
        try {
            manager.notify(NOTIFICATION_ID, buildOngoingNotification(state, useCallStyle = false))
        } catch (_: SecurityException) {
            // Notification permission not granted.
        } catch (_: RuntimeException) {
        }
    }

    private fun buildOngoingNotification(
        state: InCallManager.CallUiState,
        useCallStyle: Boolean
    ): Notification {
        val caller = callerOf(state)
        val person = personOf(caller)
        val contentIntent = callScreenIntent()
        val status = CallNotificationCopy.statusText(
            isConference = state.isConference,
            isActive = state.isActive,
            isHeld = state.isHeld,
            isDialing = state.isDialing,
            callCount = state.callCount,
            isDisconnecting = state.state == Call.STATE_DISCONNECTING
        )
        val builder = baseBuilder(CHANNEL_ID_ONGOING)
            .setContentTitle(caller)
            .setContentText(status)
            .setContentIntent(contentIntent)
        val speaker = CallNotificationCopy.speakerAction(state.isSpeaker)
        val mute = CallNotificationCopy.muteAction(state.isMuted)
        val speakerIntent = broadcastAction(CallActionReceiver.ACTION_TOGGLE_SPEAKER, 5)
        val muteIntent = broadcastAction(CallActionReceiver.ACTION_TOGGLE_MUTE, 4)
        val hangUpIntent = broadcastAction(CallActionReceiver.ACTION_HANGUP, 3)
        if (useCallStyle) {
            // Native Android 12+ CallStyle ongoing-call card: caller header with avatar
            // and Speaker / Mute / Hang up pill buttons (the hang-up action is appended
            // by CallStyle itself). No fullScreenIntent is attached — the notification is
            // tied to OpenDialInCallService's phoneCall foreground service instead, so it
            // stays anchored in the notification panel.
            builder.setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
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
            // Pre-Android 12 fallback (and retry if the foreground service start is blocked):
            // custom RemoteViews card with compact Speaker / Mute / red Hang up pills.
            builder.setCustomContentView(ongoingRemoteViews(state, caller, status, expanded = false))
            builder.setCustomBigContentView(ongoingRemoteViews(state, caller, status, expanded = true))
        }
        return builder.build()
    }

    private fun baseBuilder(channelId: String, alertOnce: Boolean = true): NotificationCompat.Builder {
        val isRingingChannel = channelId == CHANNEL_ID
        val priority = if (isRingingChannel) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT
        return NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_call)
            .setColor(ContextCompat.getColor(context, R.color.call_green))
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(priority)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(
                NotificationCompat.Builder(context, channelId)
                    .setSmallIcon(R.drawable.ic_call)
                    .setColor(ContextCompat.getColor(context, R.color.call_green))
                    .setCategory(NotificationCompat.CATEGORY_CALL)
                    .setContentTitle(if (isRingingChannel) "Incoming call" else "Ongoing call")
                    .setContentText("Unlock to view caller details")
                    .build()
            )
            .setOngoing(true)
            .setOnlyAlertOnce(alertOnce)
            .setAutoCancel(false)
            .setShowWhen(false)
    }

    private fun callerOf(state: InCallManager.CallUiState): String =
        state.displayName?.takeIf { it.isNotBlank() }
            ?: state.number.ifBlank { "Unknown number" }

    private fun personOf(caller: String): Person =
        Person.Builder()
            .setName(caller)
            .setImportant(true)
            .build()

    private fun callScreenIntent(): PendingIntent {
        val launchIntent = Intent(context, InCallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        return PendingIntent.getActivity(
            context,
            100,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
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
        const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "opendial_calls"
        private const val CHANNEL_ID_ONGOING = "opendial_calls_ongoing"
    }
}
