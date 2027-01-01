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
        callCount: Int,
        isDisconnecting: Boolean = false
    ): String = when {
        isDisconnecting -> "Ending…"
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

    /**
     * Avatar initial shown in the ringing notification card: first letter of a saved
     * contact name (upper-cased), "#" for a phone number, "?" for an unknown caller.
     */
    fun callerInitial(caller: String): String {
        val first = caller.trim().firstOrNull() ?: return "?"
        if (first.isLetter()) return first.uppercaseChar().toString()
        return if (caller.any { it.isDigit() }) "#" else "?"
    }

    /**
     * Subtitle of the ringing notification card: "Incoming call" plus the SIM / phone-account
     * label when Telecom reports one (e.g. "Incoming call · Airtel 4G").
     */
    fun ringingSubtitle(simLabel: String?): String {
        val sim = simLabel?.trim()?.takeIf { it.isNotEmpty() } ?: return "Incoming call"
        return "Incoming call · $sim"
    }

    /** Ordered buttons shown on the ongoing-call notification: Speaker · Mute · Hang up. */
    fun ongoingActions(isMuted: Boolean, isSpeakerOn: Boolean): List<CallActionCopy> = listOf(
        speakerAction(isSpeakerOn),
        muteAction(isMuted),
        hangupAction()
    )

    /**
     * Whether the ongoing-call notification should use NotificationCompat.CallStyle.
     *
     * CallStyle gives the native Android 12+ ongoing call card (caller header, Speaker /
     * Mute / Hang up pill buttons). Android 12+ rejects a CallStyle notification that is
     * neither tied to a foreground service nor carries a full-screen intent
     * (NotificationManagerService throws IllegalArgumentException straight out of notify()).
     * Ongoing notifications are posted through OpenDialInCallService.startForeground()
     * with the phoneCall type and intentionally carry NO full-screen intent, so the call
     * card stays quietly in the notification panel instead of popping up as a heads-up
     * overlay. If the platform rejects CallStyle or blocks the foreground start, a plain
     * fallback is used (custom RemoteViews pills). Ringing calls no longer use CallStyle:
     * they always show OpenDial's own liquid-glass RemoteViews card (with the call-screen
     * full-screen intent), which avoids the stock card repeating the caller name and
     * matches the app's design.
     */
    fun usesCallStyle(sdkInt: Int): Boolean = sdkInt >= ANDROID_12_API

    private const val ANDROID_12_API = 31
}
