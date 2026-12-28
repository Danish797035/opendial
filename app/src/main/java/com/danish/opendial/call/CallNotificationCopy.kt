package com.danish.opendial.call

/** Icon chosen for a notification call shortcut; mapped to a drawable in CallNotifications. */
internal enum class CallNotificationIcon { MIC, MIC_OFF, VOLUME_UP, VOLUME_OFF, HANGUP }

/** Label + icon describing what tapping a call notification shortcut will do. */
internal data class CallActionCopy(val label: String, val icon: CallNotificationIcon)

/** Pure copy/icon rules for the ongoing-call notification (kept Android-free for JVM tests). */
internal object CallNotificationCopy {

    fun statusText(
        isConference: Boolean,
        isActive: Boolean,
        isHeld: Boolean,
        isDialing: Boolean,
        callCount: Int
    ): String = when {
        isConference -> "Conference call"
        isActive -> if (callCount > 1) "Ongoing call · $callCount calls" else "Ongoing call"
        isHeld -> "Call on hold"
        isDialing -> "Calling…"
        else -> "Call"
    }

    fun muteAction(isMuted: Boolean): CallActionCopy =
        if (isMuted) CallActionCopy(label = "Unmute", icon = CallNotificationIcon.MIC_OFF)
        else CallActionCopy(label = "Mute", icon = CallNotificationIcon.MIC)

    fun speakerAction(isSpeakerOn: Boolean): CallActionCopy =
        CallActionCopy(
            label = "Speaker",
            icon = if (isSpeakerOn) CallNotificationIcon.VOLUME_OFF else CallNotificationIcon.VOLUME_UP
        )

    fun hangupAction(): CallActionCopy = CallActionCopy(label = "Hang up", icon = CallNotificationIcon.HANGUP)

    /** Ordered buttons shown on the ongoing-call notification: Speaker · Mute · Hang up. */
    fun ongoingActions(isMuted: Boolean, isSpeakerOn: Boolean): List<CallActionCopy> = listOf(
        speakerAction(isSpeakerOn),
        muteAction(isMuted),
        hangupAction()
    )

    /**
     * Whether the call notification should use NotificationCompat.CallStyle.
     *
     * CallStyle gives the native Android 12+ call card (caller header, Speaker / Mute /
     * Hang up pill buttons). Android 12+ rejects a CallStyle notification that is neither
     * tied to a foreground service nor carries a full-screen intent
     * (NotificationManagerService throws IllegalArgumentException straight out of notify()).
     * Ringing notifications keep their call-screen full-screen intent, while ongoing
     * notifications are posted through OpenDialInCallService.startForeground() with the
     * phoneCall type and intentionally carry NO full-screen intent, so the call card stays
     * quietly in the notification panel instead of popping up as a heads-up overlay. If
     * the platform rejects CallStyle or blocks the foreground start, a plain fallback is
     * used (custom RemoteViews pills for ongoing calls, plain Decline / Answer actions for
     * ringing calls) so a live call never crashes the dialer.
     */
    fun usesCallStyle(sdkInt: Int): Boolean = sdkInt >= ANDROID_12_API

    private const val ANDROID_12_API = 31
}
