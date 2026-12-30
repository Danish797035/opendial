package com.danish.opendial.data

data class ContactItem(
    val contactId: Long,
    val name: String,
    val number: String,
    val normalized: String,
    val photoUri: String? = null,
    val email: String? = null
)

data class CallLogItem(
    val id: Long,
    val number: String,
    val cachedName: String?,
    val date: Long,
    val durationSec: Long,
    val type: Int,
    val location: String?,
    val viaNumber: String? = null,
    val geocodedLocation: String? = null
)

data class Favourite(
    val contactId: Long,
    val name: String,
    val number: String
)

data class Note(
    val id: Long,
    val number: String,
    val name: String,
    val text: String,
    val createdAt: Long,
    val reminderAt: Long = 0L
)

enum class BackgroundType {
    NONE, IMAGE, VIDEO, GRADIENT;

    companion object {
        fun fromKey(key: String?): BackgroundType =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: NONE
    }
}

data class BackgroundConfig(
    val type: BackgroundType = BackgroundType.NONE,
    val path: String? = null
)

/** Per-contact overrides, keyed by normalised phone number (last 10 digits). */
data class ContactCustom(
    val number: String,
    val backgroundType: BackgroundType = BackgroundType.NONE,
    val backgroundPath: String? = null,
    val ringtonePath: String? = null,
    val videoRingtonePath: String? = null,
    val statusText: String = "",
    val statusEmoji: String = "",
    val groupId: String? = null
) {
    val hasBackground: Boolean get() = backgroundType != BackgroundType.NONE && !backgroundPath.isNullOrBlank()
    val hasRingtone: Boolean get() = !ringtonePath.isNullOrBlank()
    val hasVideoRingtone: Boolean get() = !videoRingtonePath.isNullOrBlank()
    val hasStatus: Boolean get() = statusText.isNotBlank() || statusEmoji.isNotBlank()
    val isEmpty: Boolean
        get() = !hasBackground && !hasRingtone && !hasVideoRingtone && !hasStatus && groupId.isNullOrBlank()
}

/** A named set of contacts that share one call-screen background and ringtone. */
data class CallGroup(
    val id: String,
    val name: String,
    val numbers: List<String>,
    val backgroundType: BackgroundType = BackgroundType.NONE,
    val backgroundPath: String? = null,
    val ringtonePath: String? = null
) {
    val hasBackground: Boolean get() = backgroundType != BackgroundType.NONE && !backgroundPath.isNullOrBlank()
    val hasRingtone: Boolean get() = !ringtonePath.isNullOrBlank()
}

/** A time-based call-screen profile, for example 22:00–07:00 every day. */
data class CallProfile(
    val id: String,
    val name: String,
    val startHour: Int = 22,
    val endHour: Int = 7,
    val daysMask: Int = 0x7F,
    val backgroundType: BackgroundType = BackgroundType.NONE,
    val backgroundPath: String? = null,
    val enabled: Boolean = true,
    /** none | reject_unknown | reject_all */
    val action: String = "none",
    val ringtonePath: String? = null,
    val vibrate: Boolean = true
) {
    val hasBackground: Boolean get() = backgroundType != BackgroundType.NONE && !backgroundPath.isNullOrBlank()
    val hasRingtone: Boolean get() = !ringtonePath.isNullOrBlank()
}

data class AppCustomSettings(
    val autoRedial: Boolean = false,
    val autoRedialIntervalMs: Int = 5000,
    val autoRedialMaxCount: Int = 3,
    val answerStyle: String = "two_button",
    val appIcon: String = "default",
    val callScreenEnabled: Boolean = true,
    val blurRadius: Int = 8,
    val tintPercent: Int = 35,
    val showAddNotes: Boolean = true,
    val showRemindMe: Boolean = true,
    val showFullScreenAfterAnswer: Boolean = true,
    /** Legacy backup field (after-call summary screen removed in v2.1.18); kept for import/export compatibility. */
    val afterCallSummary: Boolean = true,
    /** Beta (v2.1.30-beta.1): optional call-ended summary card shown after a call; off by default. */
    val callEndedSummary: Boolean = false,
    val voicemailNumber: String = "",
    val defaultRingtoneUri: String = "",
    val callWaitingSound: String = "default",
    val recentlyDeletedDays: Int = 30,
    val vibrateOnAnswer: Boolean = true,
    val appRingerEnabled: Boolean = true,
    /** style | buttons | swipe_up | swipe_right | swipe_left | swipe_any | swipe_up_only */
    val answerGesture: String = "style",
    // Dial pad appearance
    /** dock | classic */
    val dialPadLook: String = "dock",
    val dialPadKeySize: Int = 56,
    val dialPadDigitSize: Int = 22,
    val dialPadGap: Int = 6,
    /** circle | rounded | square (both looks) */
    val dialPadShape: String = "rounded",
    val dialPadShowLetters: Boolean = false,
    val dialPadHaptic: Boolean = true,
    val dialPadLetterSize: Int = 9,
    val dialPadColumnGap: Int = 6,
    val dialPadSidePadding: Int = 16,
    val dialPadTopPadding: Int = 4,
    val dialPadBottomPadding: Int = 4,
    val dialPadCorner: Int = 34,
    /** borderless | tonal | elevated | outline | glass (both looks) */
    val dialPadKeyStyle: String = "tonal",
    /** auto | white | sky | azure | mint | lavender | warm | accent | midnight */
    val dialPadBackground: String = "auto",
    /** inter | regular | bold | mono | serif | sans | pixel */
    val dialPadFont: String = "inter",
    val dialPadShowNumberCard: Boolean = true,
    val dialPadShowSuggestion: Boolean = true,
    /** 0 = top … 100 = bottom (default), shares free space above / below the pad block. */
    val dialPadVerticalPosition: Int = 100,
    /** Offline Spam Shield: reject hidden/private numbers without caller ID. */
    val blockPrivateNumbers: Boolean = false,
    /** Offline Spam Shield: allow favourites to bypass prefix rules & profile rejects. */
    val vipBypassSpamShield: Boolean = true,
    /** Editable quick-reply SMS templates for declining calls (empty = use built-in defaults). */
    val quickRejectMessages: List<String> = emptyList()
)

data class CustomizationData(
    val settings: AppCustomSettings = AppCustomSettings(),
    val contacts: List<ContactCustom> = emptyList(),
    val groups: List<CallGroup> = emptyList(),
    val profiles: List<CallProfile> = emptyList(),
    val blockedNumbers: List<String> = emptyList(),
    /** Offline prefix/wildcard spam rules such as "140*", "1600*". */
    val blockedPrefixes: List<String> = emptyList()
)

/** Everything needed to draw the call screen for one call, after precedence rules. */
data class ResolvedCall(
    val backgroundType: BackgroundType = BackgroundType.NONE,
    val backgroundPath: String? = null,
    val ringtonePath: String? = null,
    val videoRingtonePath: String? = null,
    val statusText: String = "",
    val statusEmoji: String = "",
    val callScreenEnabled: Boolean = true,
    val blurRadius: Int = 8,
    val tintPercent: Int = 35,
    val showAddNotes: Boolean = true,
    val showRemindMe: Boolean = true,
    val showFullScreenAfterAnswer: Boolean = true,
    val answerStyle: String = "two_button",
    val answerGesture: String = "style"
)

data class EndedCall(
    val number: String,
    val direction: Int,
    val disconnectCauseCode: Int?
)
