package com.danish.opendial.call

/** Icon chosen for a notification call shortcut; mapped to a drawable in CallNotifications. */
internal enum class CallNotificationIcon { MIC, MIC_OFF, VOLUME_UP, VOLUME_OFF }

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
}
