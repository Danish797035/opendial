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
        if (isMuted) CallActionCopy(label = "Unmute", icon = CallNotificationIcon.MIC)
        else CallActionCopy(label = "Mute", icon = CallNotificationIcon.MIC_OFF)

    fun speakerAction(isSpeakerOn: Boolean): CallActionCopy =
        if (isSpeakerOn) CallActionCopy(label = "Speaker off", icon = CallNotificationIcon.VOLUME_OFF)
        else CallActionCopy(label = "Speaker on", icon = CallNotificationIcon.VOLUME_UP)

    fun hangupAction(): CallActionCopy = CallActionCopy(label = "End call", icon = CallNotificationIcon.HANGUP)

    /** Ordered buttons shown on the ongoing-call notification: Mute · Speaker · End call. */
    fun ongoingActions(isMuted: Boolean, isSpeakerOn: Boolean): List<CallActionCopy> = listOf(
        muteAction(isMuted),
        speakerAction(isSpeakerOn),
        hangupAction()
    )

    /**
     * Whether the call notification should use NotificationCompat.CallStyle.
     *
     * Android 12+ rejects a CallStyle notification that is neither tied to a foreground
     * service nor carries a full-screen intent; NotificationManagerService throws
     * IllegalArgumentException straight out of notify(). OpenDial posts its call
     * notifications from the bound InCallService, so only the ringing notification (which
     * sets a full-screen intent) may use CallStyle. The ongoing-call notification must
     * always use the plain notification with explicit End call / Mute / Speaker actions —
     * using CallStyle there crashed the dialer process mid-call and let Telecom hand the
     * live call to the preloaded dialer.
     */
    fun usesCallStyle(isRinging: Boolean, sdkInt: Int): Boolean =
        isRinging && sdkInt >= ANDROID_12_API

    private const val ANDROID_12_API = 31
}
