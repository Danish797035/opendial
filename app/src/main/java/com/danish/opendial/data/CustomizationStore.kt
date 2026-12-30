package com.danish.opendial.data

import android.content.Context
import com.danish.opendial.util.PhoneUtils
import com.danish.opendial.util.SpamShield
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar

/**
 * Local-only store for the customisation features: per-contact call screens,
 * ringtones, call status, groups, time profiles, blocked numbers and app-wide
 * call settings. Everything lives in one SharedPreferences JSON blob so it is
 * easy to back up.
 */
class CustomizationStore(context: Context) {

    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): CustomizationData = parseData(readRoot())

    fun save(data: CustomizationData) {
        prefs.edit().putString(KEY_DATA, dataToJson(data).toString()).apply()
    }

    private fun mutate(block: (CustomizationData) -> CustomizationData): CustomizationData {
        val updated = block(load())
        save(updated)
        return updated
    }

    // ---- settings -------------------------------------------------------

    fun updateSettings(transform: (AppCustomSettings) -> AppCustomSettings): CustomizationData =
        mutate { it.copy(settings = normalizeSettings(transform(it.settings))) }

    fun setAutoRedial(enabled: Boolean): CustomizationData =
        updateSettings { it.copy(autoRedial = enabled) }

    fun setAutoRedialInterval(ms: Int): CustomizationData =
        updateSettings { it.copy(autoRedialIntervalMs = ms.coerceIn(1000, 30_000)) }

    fun setAutoRedialMaxCount(count: Int): CustomizationData =
        updateSettings { it.copy(autoRedialMaxCount = count.coerceIn(1, 10)) }

    fun setAnswerStyle(style: String): CustomizationData {
        val safe = if (style in ANSWER_STYLES) style else "two_button"
        // Picking a style clears any explicit gesture override so its pickup layout shows.
        return updateSettings { it.copy(answerStyle = safe, answerGesture = "style") }
    }

    fun setAppIcon(id: String): CustomizationData =
        updateSettings { it.copy(appIcon = id) }

    fun setCallScreenEnabled(enabled: Boolean): CustomizationData =
        updateSettings { it.copy(callScreenEnabled = enabled) }

    // ---- blocked numbers -------------------------------------------------

    fun isBlocked(number: String): Boolean {
        val key = keyOf(number)
        return key.isNotEmpty() && load().blockedNumbers.any { it == key }
    }

    fun setBlocked(number: String, blocked: Boolean): CustomizationData {
        val key = keyOf(number)
        if (key.isEmpty()) return load()
        return mutate { data ->
            val next = if (blocked) {
                if (key in data.blockedNumbers) data.blockedNumbers else data.blockedNumbers + key
            } else {
                data.blockedNumbers.filterNot { it == key }
            }
            data.copy(blockedNumbers = next)
        }
    }

    fun addBlockedPrefix(rawRule: String): CustomizationData {
        val rule = SpamShield.normalizeRule(rawRule)
        if (rule.isEmpty()) return load()
        return mutate { data ->
            val next = if (rule in data.blockedPrefixes) data.blockedPrefixes else data.blockedPrefixes + rule
            data.copy(blockedPrefixes = next)
        }
    }

    fun removeBlockedPrefix(rule: String): CustomizationData =
        mutate { data ->
            data.copy(blockedPrefixes = data.blockedPrefixes.filterNot { it == rule })
        }

    fun setBlockPrivateNumbers(enabled: Boolean): CustomizationData =
        updateSettings { it.copy(blockPrivateNumbers = enabled) }

    fun setVipBypassSpamShield(enabled: Boolean): CustomizationData =
        updateSettings { it.copy(vipBypassSpamShield = enabled) }

    fun setQuickRejectMessages(messages: List<String>): CustomizationData =
        updateSettings {
            it.copy(
                quickRejectMessages = messages
                    .map { msg -> msg.trim() }
                    .filter { msg -> msg.isNotEmpty() }
                    .distinct()
                    .take(10)
            )
        }

    // ---- contact overrides ---------------------------------------------

    private fun upsertContact(
        data: CustomizationData,
        number: String,
        transform: (ContactCustom) -> ContactCustom
    ): CustomizationData {
        val key = keyOf(number)
        if (key.isEmpty()) return data
        val existing = data.contacts.firstOrNull { it.number == key } ?: ContactCustom(key)
        val updated = transform(existing)
        val others = data.contacts.filterNot { it.number == key }
        val contacts = if (updated.isEmpty) others else others + updated
        return data.copy(contacts = contacts)
    }

    fun setContactBackground(number: String, type: BackgroundType, path: String?): CustomizationData {
        val previous = load().contacts.firstOrNull { it.number == keyOf(number) }?.backgroundPath
        val updated = mutate {
            upsertContact(it, number) { c -> c.copy(backgroundType = type, backgroundPath = path) }
        }
        if (!previous.isNullOrBlank() && previous != path) deleteQuietly(previous)
        return updated
    }

    fun removeContactBackground(number: String): CustomizationData {
        val previous = load().contacts.firstOrNull { it.number == keyOf(number) }?.backgroundPath
        val updated = mutate {
            upsertContact(it, number) { c ->
                c.copy(backgroundType = BackgroundType.NONE, backgroundPath = null)
            }
        }
        if (!previous.isNullOrBlank()) deleteQuietly(previous)
        return updated
    }

    fun setContactRingtone(number: String, path: String, isVideo: Boolean): CustomizationData {
        val previous = load().contacts.firstOrNull { it.number == keyOf(number) }
            ?.let { if (isVideo) it.videoRingtonePath else it.ringtonePath }
        val updated = mutate {
            upsertContact(it, number) { c ->
                if (isVideo) c.copy(videoRingtonePath = path) else c.copy(ringtonePath = path)
            }
        }
        if (!previous.isNullOrBlank() && previous != path) deleteQuietly(previous)
        return updated
    }

    fun clearContactRingtone(number: String, isVideo: Boolean): CustomizationData {
        val previous = load().contacts.firstOrNull { it.number == keyOf(number) }
            ?.let { if (isVideo) it.videoRingtonePath else it.ringtonePath }
        val updated = mutate {
            upsertContact(it, number) { c ->
                if (isVideo) c.copy(videoRingtonePath = null) else c.copy(ringtonePath = null)
            }
        }
        if (!previous.isNullOrBlank()) deleteQuietly(previous)
        return updated
    }

    fun setContactStatus(number: String, emoji: String, text: String): CustomizationData =
        mutate {
            upsertContact(it, number) { c ->
                c.copy(statusEmoji = emoji.trim(), statusText = text.trim())
            }
        }

    fun removeContactStatus(number: String): CustomizationData =
        mutate {
            upsertContact(it, number) { c -> c.copy(statusEmoji = "", statusText = "") }
        }

    fun setContactGroup(number: String, groupId: String?): CustomizationData =
        mutate {
            upsertContact(it, number) { c -> c.copy(groupId = groupId?.takeIf { g -> g.isNotBlank() }) }
        }

    fun removeContactCustom(number: String): CustomizationData {
        val existing = load().contacts.firstOrNull { it.number == keyOf(number) }
        existing?.backgroundPath?.let { deleteQuietly(it) }
        existing?.ringtonePath?.let { deleteQuietly(it) }
        existing?.videoRingtonePath?.let { deleteQuietly(it) }
        return mutate { data ->
            data.copy(contacts = data.contacts.filterNot { it.number == keyOf(number) })
        }
    }

    // ---- groups ----------------------------------------------------------

    fun addGroup(name: String, numbers: List<String>): CustomizationData =
        mutate { data ->
            val group = CallGroup(
                id = "g" + System.currentTimeMillis().toString(36),
                name = name.trim(),
                numbers = numbers.map { keyOf(it) }.filter { it.isNotEmpty() }.distinct()
            )
            data.copy(groups = data.groups + group)
        }

    fun updateGroup(group: CallGroup): CustomizationData =
        mutate { data ->
            data.copy(groups = data.groups.map { if (it.id == group.id) group else it })
        }

    fun setGroupBackground(groupId: String, type: BackgroundType, path: String?): CustomizationData {
        val previous = load().groups.firstOrNull { it.id == groupId }?.backgroundPath
        val updated = mutate { data ->
            data.copy(groups = data.groups.map { g ->
                if (g.id == groupId) g.copy(backgroundType = type, backgroundPath = path) else g
            })
        }
        if (!previous.isNullOrBlank() && previous != path) deleteQuietly(previous)
        return updated
    }

    fun removeGroupBackground(groupId: String): CustomizationData {
        val previous = load().groups.firstOrNull { it.id == groupId }?.backgroundPath
        val updated = mutate { data ->
            data.copy(groups = data.groups.map { g ->
                if (g.id == groupId) g.copy(backgroundType = BackgroundType.NONE, backgroundPath = null) else g
            })
        }
        if (!previous.isNullOrBlank()) deleteQuietly(previous)
        return updated
    }

    fun setGroupRingtone(groupId: String, path: String?): CustomizationData {
        val previous = load().groups.firstOrNull { it.id == groupId }?.ringtonePath
        val updated = mutate { data ->
            data.copy(groups = data.groups.map { g ->
                if (g.id == groupId) g.copy(ringtonePath = path) else g
            })
        }
        if (!previous.isNullOrBlank() && previous != path) deleteQuietly(previous)
        return updated
    }

    fun removeGroup(groupId: String): CustomizationData {
        val previous = load().groups.firstOrNull { it.id == groupId }
        previous?.backgroundPath?.let { deleteQuietly(it) }
        previous?.ringtonePath?.let { deleteQuietly(it) }
        val updated = mutate { data ->
            data.copy(
                groups = data.groups.filterNot { it.id == groupId },
                contacts = data.contacts.map { c -> if (c.groupId == groupId) c.copy(groupId = null) else c }
                    .filterNot { it.isEmpty }
            )
        }
        return updated
    }

    // ---- profiles --------------------------------------------------------

    fun addProfile(
        name: String,
        startHour: Int,
        endHour: Int,
        daysMask: Int,
        action: String = "none"
    ): CustomizationData =
        mutate { data ->
            val profile = CallProfile(
                id = "p" + System.currentTimeMillis().toString(36),
                name = name.trim().ifEmpty { "Profile" },
                startHour = startHour.coerceIn(0, 23),
                endHour = endHour.coerceIn(0, 23),
                daysMask = daysMask and 0x7F,
                action = normalizeAction(action)
            )
            data.copy(profiles = data.profiles + profile)
        }

    fun updateProfile(profile: CallProfile): CustomizationData =
        mutate { data ->
            data.copy(profiles = data.profiles.map {
                if (it.id == profile.id) profile.copy(action = normalizeAction(profile.action)) else it
            })
        }

    fun setProfileBackground(profileId: String, type: BackgroundType, path: String?): CustomizationData {
        val previous = load().profiles.firstOrNull { it.id == profileId }?.backgroundPath
        val updated = mutate { data ->
            data.copy(profiles = data.profiles.map { p ->
                if (p.id == profileId) p.copy(backgroundType = type, backgroundPath = path) else p
            })
        }
        if (!previous.isNullOrBlank() && previous != path) deleteQuietly(previous)
        return updated
    }

    fun removeProfileBackground(profileId: String): CustomizationData {
        val previous = load().profiles.firstOrNull { it.id == profileId }?.backgroundPath
        val updated = mutate { data ->
            data.copy(profiles = data.profiles.map { p ->
                if (p.id == profileId) p.copy(backgroundType = BackgroundType.NONE, backgroundPath = null) else p
            })
        }
        if (!previous.isNullOrBlank()) deleteQuietly(previous)
        return updated
    }

    fun setProfileRingtone(profileId: String, path: String?): CustomizationData {
        val previous = load().profiles.firstOrNull { it.id == profileId }?.ringtonePath
        val updated = mutate { data ->
            data.copy(profiles = data.profiles.map { p ->
                if (p.id == profileId) p.copy(ringtonePath = path) else p
            })
        }
        if (!previous.isNullOrBlank() && previous != path) deleteQuietly(previous)
        return updated
    }

    fun removeProfile(profileId: String): CustomizationData {
        val previous = load().profiles.firstOrNull { it.id == profileId }
        previous?.backgroundPath?.let { deleteQuietly(it) }
        previous?.ringtonePath?.let { deleteQuietly(it) }
        return mutate { data -> data.copy(profiles = data.profiles.filterNot { it.id == profileId }) }
    }

    // ---- resolution ------------------------------------------------------

    /**
     * Resolves the call screen for a number.
     * Precedence: contact override > group (assigned on contact or containing number) >
     * active time profile > default background.
     */
    fun resolveForCall(
        context: Context,
        rawNumber: String,
        nowMillis: Long = System.currentTimeMillis()
    ): ResolvedCall {
        val data = load()
        val key = keyOf(rawNumber)
        val settings = data.settings
        val contact = data.contacts.firstOrNull { it.number == key }

        var ringtone = contact?.ringtonePath?.takeIf { exists(it) }
        var videoRingtone = contact?.videoRingtonePath?.takeIf { exists(it) }

        val group = data.groups.firstOrNull { g ->
            g.id == contact?.groupId || (key.isNotEmpty() && key in g.numbers)
        }
        if (ringtone == null) ringtone = group?.ringtonePath?.takeIf { exists(it) }

        var bgType = BackgroundType.NONE
        var bgPath: String? = null

        if (contact != null && contact.hasBackground && isUsableBackground(contact.backgroundType, contact.backgroundPath)) {
            bgType = contact.backgroundType
            bgPath = contact.backgroundPath
        } else {
            if (group != null && group.hasBackground && isUsableBackground(group.backgroundType, group.backgroundPath)) {
                bgType = group.backgroundType
                bgPath = group.backgroundPath
            } else {
                val profile = data.profiles.firstOrNull { p ->
                    p.enabled && p.hasBackground && isUsableBackground(p.backgroundType, p.backgroundPath) && matchesProfile(p, nowMillis)
                }
                if (profile != null) {
                    bgType = profile.backgroundType
                    bgPath = profile.backgroundPath
                } else {
                    val default = PrefsStore(context).getBackground()
                    if (default.type != BackgroundType.NONE && isUsableBackground(default.type, default.path)) {
                        bgType = default.type
                        bgPath = default.path
                    }
                }
            }
        }

        if (ringtone == null) {
            val profile = data.profiles.firstOrNull { p ->
                p.enabled && p.hasRingtone && exists(p.ringtonePath) && matchesProfile(p, nowMillis)
            }
            ringtone = profile?.ringtonePath
        }

        return ResolvedCall(
            backgroundType = bgType,
            backgroundPath = bgPath,
            ringtonePath = ringtone,
            videoRingtonePath = videoRingtone,
            statusText = contact?.statusText.orEmpty(),
            statusEmoji = contact?.statusEmoji.orEmpty(),
            callScreenEnabled = settings.callScreenEnabled,
            blurRadius = settings.blurRadius,
            tintPercent = settings.tintPercent,
            showAddNotes = settings.showAddNotes,
            showRemindMe = settings.showRemindMe,
            showFullScreenAfterAnswer = settings.showFullScreenAfterAnswer,
            answerStyle = settings.answerStyle,
            answerGesture = settings.answerGesture
        )
    }

    fun activeProfiles(nowMillis: Long = System.currentTimeMillis()): List<CallProfile> =
        load().profiles.filter { it.enabled && matchesProfile(it, nowMillis) }

    fun matchesProfile(profile: CallProfile, nowMillis: Long): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        // Calendar.DAY_OF_WEEK: Sunday=1 ... Saturday=7. Mask bit 0 = Monday ... bit 6 = Sunday.
        val todayBit = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val yesterdayBit = (todayBit + 6) % 7
        return if (profile.startHour == profile.endHour) {
            (profile.daysMask shr todayBit) and 1 == 1
        } else if (profile.startHour < profile.endHour) {
            hour in profile.startHour until profile.endHour && ((profile.daysMask shr todayBit) and 1 == 1)
        } else {
            // Overnight window (e.g. 22:00 -> 07:00).
            if (hour >= profile.startHour) {
                ((profile.daysMask shr todayBit) and 1 == 1)
            } else if (hour < profile.endHour) {
                ((profile.daysMask shr yesterdayBit) and 1 == 1)
            } else false
        }
    }

    // ---- backup ----------------------------------------------------------

    fun exportJson(): JSONObject = dataToJson(load())

    /** Validates and stores customisation data from a backup. Throws on malformed input. */
    fun importJson(root: JSONObject?) {
        if (root == null) return
        val raw = parseData(root)
        val sanitized = raw.copy(
            settings = normalizeSettings(raw.settings),
            contacts = raw.contacts.map { c ->
                val bgPath = sanitizeBackgroundPath(c.backgroundType, c.backgroundPath)
                val keepBg = c.backgroundType != BackgroundType.NONE && bgPath != null
                c.copy(
                    backgroundType = if (keepBg) c.backgroundType else BackgroundType.NONE,
                    backgroundPath = if (keepBg) bgPath else null,
                    ringtonePath = c.ringtonePath?.takeIf { exists(it) },
                    videoRingtonePath = c.videoRingtonePath?.takeIf { exists(it) }
                )
            }.filterNot { it.isEmpty },
            groups = raw.groups.mapNotNull { g ->
                val path = sanitizeBackgroundPath(g.backgroundType, g.backgroundPath)
                if (g.name.isBlank()) null
                else g.copy(
                    backgroundType = if (g.hasBackground && path != null) g.backgroundType else BackgroundType.NONE,
                    backgroundPath = if (g.hasBackground) path else null,
                    ringtonePath = g.ringtonePath?.takeIf { exists(it) }
                )
            },
            profiles = raw.profiles.mapNotNull { p ->
                val path = sanitizeBackgroundPath(p.backgroundType, p.backgroundPath)
                if (p.name.isBlank()) null
                else p.copy(
                    backgroundType = if (p.hasBackground && path != null) p.backgroundType else BackgroundType.NONE,
                    backgroundPath = if (p.hasBackground) path else null,
                    ringtonePath = p.ringtonePath?.takeIf { exists(it) }
                )
            }
        )
        save(sanitized)
    }

    // ---- JSON helpers ----------------------------------------------------

    private fun readRoot(): JSONObject? {
        val raw = prefs.getString(KEY_DATA, null) ?: return null
        return try {
            JSONObject(raw)
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        val DEFAULT_QUICK_REJECT_MESSAGES = listOf(
            "Can't talk now. Call me later.",
            "I'm busy right now.",
            "On my way.",
            "Please call me back.",
            "I'll call you later."
        )

        fun resolveQuickRejectMessages(saved: List<String>): List<String> =
            saved.map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { DEFAULT_QUICK_REJECT_MESSAGES }

        val ANSWER_STYLES = listOf(
            "two_button", "swipe_up", "glide", "glow", "aura", "simple_you",
            "classic", "material", "compact", "banner", "fullscreen", "google",
            "liquid_glass", "slider", "iphone", "infinix", "nothing"
        )
        val PROFILE_ACTIONS = listOf("none", "reject_unknown", "reject_all")
        val ANSWER_GESTURES = listOf("style", "buttons", "swipe_up", "swipe_right", "swipe_left", "swipe_any", "swipe_up_only")
        val DIALPAD_LOOKS = listOf("dock", "classic")
        val DIALPAD_SHAPES = listOf("circle", "rounded", "square")
        val DIALPAD_KEY_STYLES = listOf("borderless", "tonal", "elevated", "outline", "glass")
        val DIALPAD_BACKGROUNDS = listOf("auto", "white", "sky", "azure", "mint", "lavender", "warm", "accent", "midnight")
        val DIALPAD_FONTS = listOf("inter", "regular", "bold", "mono", "serif", "sans", "pixel")

        const val ICON_IDS = "default,black,blue,gradient,green,ios,kitkat,kitty,samsung,whiteblue,google,pink"

        private const val PREFS_NAME = "opendial_customization"
        private const val KEY_DATA = "customization_v1"

        fun keyOf(rawNumber: String): String {
            val digits = PhoneUtils.normalize(rawNumber)
            return digits.ifEmpty { rawNumber.trim() }
        }

        fun normalizeAction(action: String?): String =
            if (action in PROFILE_ACTIONS) action!! else "none"

        /** Clamps ranges and replaces unknown enum-like values with safe defaults. Internal for unit tests. */
        internal fun normalizeSettings(s: AppCustomSettings): AppCustomSettings {
            val style = if (s.answerStyle in ANSWER_STYLES) s.answerStyle else "two_button"
            val icon = if (s.appIcon in ICON_IDS.split(",")) s.appIcon else "default"
            val gesture = if (s.answerGesture in ANSWER_GESTURES) s.answerGesture else "style"
            val look = if (s.dialPadLook in DIALPAD_LOOKS) s.dialPadLook else "dock"
            val shape = if (s.dialPadShape in DIALPAD_SHAPES) s.dialPadShape else "rounded"
            val keyStyle = if (s.dialPadKeyStyle in DIALPAD_KEY_STYLES) s.dialPadKeyStyle else "tonal"
            val dialBg = if (s.dialPadBackground in DIALPAD_BACKGROUNDS) s.dialPadBackground else "auto"
            val dialFont = if (s.dialPadFont in DIALPAD_FONTS) s.dialPadFont else "inter"
            return s.copy(
                answerStyle = style,
                answerGesture = gesture,
                callEndedSummary = s.callEndedSummary,
                appIcon = icon,
                blurRadius = s.blurRadius.coerceIn(0, 25),
                tintPercent = s.tintPercent.coerceIn(0, 80),
                recentlyDeletedDays = s.recentlyDeletedDays.coerceIn(1, 3650),
                autoRedialIntervalMs = s.autoRedialIntervalMs.coerceIn(1000, 30_000),
                autoRedialMaxCount = s.autoRedialMaxCount.coerceIn(1, 10),
                dialPadLook = look,
                dialPadKeySize = s.dialPadKeySize.coerceIn(28, 92),
                dialPadDigitSize = s.dialPadDigitSize.coerceIn(12, 40),
                dialPadLetterSize = s.dialPadLetterSize.coerceIn(6, 18),
                dialPadGap = s.dialPadGap.coerceIn(0, 24),
                dialPadColumnGap = s.dialPadColumnGap.coerceIn(0, 24),
                dialPadSidePadding = s.dialPadSidePadding.coerceIn(0, 40),
                dialPadTopPadding = s.dialPadTopPadding.coerceIn(0, 40),
                dialPadBottomPadding = s.dialPadBottomPadding.coerceIn(0, 40),
                dialPadCorner = s.dialPadCorner.coerceIn(8, 50),
                dialPadShape = shape,
                dialPadKeyStyle = keyStyle,
                dialPadBackground = dialBg,
                dialPadFont = dialFont,
                dialPadVerticalPosition = s.dialPadVerticalPosition.coerceIn(0, 100)
            )
        }

        private fun exists(path: String?): Boolean = !path.isNullOrBlank() && File(path).exists()

        fun isUsableBackground(type: BackgroundType, path: String?): Boolean = when (type) {
            BackgroundType.NONE -> false
            BackgroundType.GRADIENT -> !path.isNullOrBlank()
            else -> exists(path)
        }

        private fun sanitizeBackgroundPath(type: BackgroundType, path: String?): String? = when (type) {
            BackgroundType.NONE -> null
            BackgroundType.GRADIENT -> path?.takeIf { it.isNotBlank() }
            else -> path?.takeIf { exists(it) }
        }

        private fun deleteQuietly(path: String) {
            try {
                val f = File(path)
                if (f.exists() && f.parentFile != null) f.delete()
            } catch (_: Exception) {
            }
        }

        /** Serialises customisation data for prefs and backups. Internal for unit tests. */
        internal fun dataToJson(data: CustomizationData): JSONObject {
            val root = JSONObject()
            val s = normalizeSettings(data.settings)
            root.put(
                "settings",
                JSONObject()
                    .put("autoRedial", s.autoRedial)
                    .put("autoRedialIntervalMs", s.autoRedialIntervalMs)
                    .put("autoRedialMaxCount", s.autoRedialMaxCount)
                    .put("answerStyle", s.answerStyle)
                    .put("appIcon", s.appIcon)
                    .put("callScreenEnabled", s.callScreenEnabled)
                    .put("blurRadius", s.blurRadius)
                    .put("tintPercent", s.tintPercent)
                    .put("showAddNotes", s.showAddNotes)
                    .put("showRemindMe", s.showRemindMe)
                    .put("showFullScreenAfterAnswer", s.showFullScreenAfterAnswer)
                    .put("afterCallSummary", s.afterCallSummary)
                    .put("callEndedSummary", s.callEndedSummary)
                    .put("voicemailNumber", s.voicemailNumber)
                    .put("defaultRingtoneUri", s.defaultRingtoneUri)
                    .put("callWaitingSound", s.callWaitingSound)
                    .put("recentlyDeletedDays", s.recentlyDeletedDays)
                    .put("vibrateOnAnswer", s.vibrateOnAnswer)
                    .put("appRingerEnabled", s.appRingerEnabled)
                    .put("answerGesture", s.answerGesture)
                    .put("dialPadLook", s.dialPadLook)
                    .put("dialPadKeySize", s.dialPadKeySize)
                    .put("dialPadDigitSize", s.dialPadDigitSize)
                    .put("dialPadGap", s.dialPadGap)
                    .put("dialPadColumnGap", s.dialPadColumnGap)
                    .put("dialPadSidePadding", s.dialPadSidePadding)
                    .put("dialPadTopPadding", s.dialPadTopPadding)
                    .put("dialPadBottomPadding", s.dialPadBottomPadding)
                    .put("dialPadLetterSize", s.dialPadLetterSize)
                    .put("dialPadCorner", s.dialPadCorner)
                    .put("dialPadKeyStyle", s.dialPadKeyStyle)
                    .put("dialPadBackground", s.dialPadBackground)
                    .put("dialPadFont", s.dialPadFont)
                    .put("dialPadShowNumberCard", s.dialPadShowNumberCard)
                    .put("dialPadShowSuggestion", s.dialPadShowSuggestion)
                    .put("dialPadVerticalPosition", s.dialPadVerticalPosition)
                    .put("dialPadShape", s.dialPadShape)
                    .put("dialPadShowLetters", s.dialPadShowLetters)
                    .put("dialPadHaptic", s.dialPadHaptic)
                    .put("blockPrivateNumbers", s.blockPrivateNumbers)
                    .put("vipBypassSpamShield", s.vipBypassSpamShield)
                    .put("quickRejectMessages", JSONArray(s.quickRejectMessages))
            )
            val contacts = JSONArray()
            data.contacts.forEach { c ->
                contacts.put(
                    JSONObject()
                        .put("number", c.number)
                        .put("backgroundType", c.backgroundType.name.lowercase())
                        .put("backgroundPath", c.backgroundPath ?: JSONObject.NULL)
                        .put("ringtonePath", c.ringtonePath ?: JSONObject.NULL)
                        .put("videoRingtonePath", c.videoRingtonePath ?: JSONObject.NULL)
                        .put("statusText", c.statusText)
                        .put("statusEmoji", c.statusEmoji)
                        .put("groupId", c.groupId ?: JSONObject.NULL)
                )
            }
            root.put("contacts", contacts)
            val groups = JSONArray()
            data.groups.forEach { g ->
                groups.put(
                    JSONObject()
                        .put("id", g.id)
                        .put("name", g.name)
                        .put("numbers", JSONArray(g.numbers))
                        .put("backgroundType", g.backgroundType.name.lowercase())
                        .put("backgroundPath", g.backgroundPath ?: JSONObject.NULL)
                        .put("ringtonePath", g.ringtonePath ?: JSONObject.NULL)
                )
            }
            root.put("groups", groups)
            val profiles = JSONArray()
            data.profiles.forEach { p ->
                profiles.put(
                    JSONObject()
                        .put("id", p.id)
                        .put("name", p.name)
                        .put("startHour", p.startHour)
                        .put("endHour", p.endHour)
                        .put("daysMask", p.daysMask)
                        .put("backgroundType", p.backgroundType.name.lowercase())
                        .put("backgroundPath", p.backgroundPath ?: JSONObject.NULL)
                        .put("enabled", p.enabled)
                        .put("action", p.action)
                        .put("ringtonePath", p.ringtonePath ?: JSONObject.NULL)
                        .put("vibrate", p.vibrate)
                )
            }
            root.put("profiles", profiles)
            root.put("blockedNumbers", JSONArray(data.blockedNumbers))
            root.put("blockedPrefixes", JSONArray(data.blockedPrefixes))
            return root
        }

        /** Tolerantly parses stored / backed-up customisation JSON. Internal for unit tests. */
        internal fun parseData(root: JSONObject?): CustomizationData {
            if (root == null) return CustomizationData()
            val o = root.optJSONObject("settings") ?: JSONObject()
            val rawSettings = AppCustomSettings(
                autoRedial = o.optBoolean("autoRedial", false),
                autoRedialIntervalMs = o.optInt("autoRedialIntervalMs", 5000),
                autoRedialMaxCount = o.optInt("autoRedialMaxCount", 3),
                answerStyle = o.optString("answerStyle", "two_button"),
                appIcon = o.optString("appIcon", "default").ifBlank { "default" },
                callScreenEnabled = o.optBoolean("callScreenEnabled", true),
                blurRadius = o.optInt("blurRadius", 8),
                tintPercent = o.optInt("tintPercent", 35),
                showAddNotes = o.optBoolean("showAddNotes", true),
                showRemindMe = o.optBoolean("showRemindMe", true),
                showFullScreenAfterAnswer = o.optBoolean("showFullScreenAfterAnswer", true),
                afterCallSummary = o.optBoolean("afterCallSummary", true),
                callEndedSummary = o.optBoolean("callEndedSummary", false),
                voicemailNumber = o.optString("voicemailNumber", "").trim(),
                defaultRingtoneUri = o.optString("defaultRingtoneUri", "").trim(),
                callWaitingSound = o.optString("callWaitingSound", "default").ifBlank { "default" },
                recentlyDeletedDays = o.optInt("recentlyDeletedDays", 30),
                vibrateOnAnswer = o.optBoolean("vibrateOnAnswer", true),
                appRingerEnabled = o.optBoolean("appRingerEnabled", true),
                answerGesture = o.optString("answerGesture", "style").ifBlank { "style" },
                dialPadLook = o.optString("dialPadLook", "dock").ifBlank { "dock" },
                dialPadKeySize = o.optInt("dialPadKeySize", 56),
                dialPadDigitSize = o.optInt("dialPadDigitSize", 22),
                dialPadGap = o.optInt("dialPadGap", 6),
                dialPadShape = o.optString("dialPadShape", "rounded").ifBlank { "rounded" },
                dialPadShowLetters = o.optBoolean("dialPadShowLetters", false),
                dialPadHaptic = o.optBoolean("dialPadHaptic", true),
                dialPadLetterSize = o.optInt("dialPadLetterSize", 9),
                dialPadColumnGap = o.optInt("dialPadColumnGap", 6),
                dialPadSidePadding = o.optInt("dialPadSidePadding", 16),
                dialPadTopPadding = o.optInt("dialPadTopPadding", 4),
                dialPadBottomPadding = o.optInt("dialPadBottomPadding", 4),
                dialPadCorner = o.optInt("dialPadCorner", 34),
                dialPadKeyStyle = o.optString("dialPadKeyStyle", "tonal").ifBlank { "tonal" },
                dialPadBackground = o.optString("dialPadBackground", "auto").ifBlank { "auto" },
                dialPadFont = o.optString("dialPadFont", "inter").ifBlank { "inter" },
                dialPadShowNumberCard = o.optBoolean("dialPadShowNumberCard", true),
                dialPadShowSuggestion = o.optBoolean("dialPadShowSuggestion", true),
                dialPadVerticalPosition = o.optInt("dialPadVerticalPosition", 100),
                blockPrivateNumbers = o.optBoolean("blockPrivateNumbers", false),
                vipBypassSpamShield = o.optBoolean("vipBypassSpamShield", true),
                quickRejectMessages = buildList {
                    val arr = o.optJSONArray("quickRejectMessages") ?: JSONArray()
                    for (i in 0 until minOf(arr.length(), 10)) {
                        val m = arr.optString(i).trim()
                        if (m.isNotEmpty()) add(m)
                    }
                }.distinct()
            )

            val contacts = mutableListOf<ContactCustom>()
            val contactsArray = root.optJSONArray("contacts") ?: JSONArray()
            for (i in 0 until minOf(contactsArray.length(), 5_000)) {
                val c = contactsArray.optJSONObject(i) ?: continue
                val number = c.optString("number").trim()
                if (number.isEmpty()) continue
                fun optPath(name: String): String? {
                    if (c.isNull(name)) return null
                    return c.optString(name).trim().takeIf { it.isNotEmpty() }
                }
                contacts.add(
                    ContactCustom(
                        number = number,
                        backgroundType = BackgroundType.fromKey(c.optString("backgroundType", "none")),
                        backgroundPath = optPath("backgroundPath"),
                        ringtonePath = optPath("ringtonePath"),
                        videoRingtonePath = optPath("videoRingtonePath"),
                        statusText = c.optString("statusText").trim(),
                        statusEmoji = c.optString("statusEmoji").trim(),
                        groupId = if (c.isNull("groupId")) null else c.optString("groupId").trim().takeIf { it.isNotEmpty() }
                    )
                )
            }

            val groups = mutableListOf<CallGroup>()
            val groupsArray = root.optJSONArray("groups") ?: JSONArray()
            for (i in 0 until minOf(groupsArray.length(), 500)) {
                val g = groupsArray.optJSONObject(i) ?: continue
                val name = g.optString("name").trim()
                if (name.isEmpty()) continue
                val numbersArray = g.optJSONArray("numbers") ?: JSONArray()
                val numbers = buildList {
                    for (j in 0 until minOf(numbersArray.length(), 5_000)) {
                        val n = numbersArray.optString(j).trim()
                        if (n.isNotEmpty()) add(n)
                    }
                }
                groups.add(
                    CallGroup(
                        id = g.optString("id").ifBlank { "g$i" },
                        name = name,
                        numbers = numbers,
                        backgroundType = BackgroundType.fromKey(g.optString("backgroundType", "none")),
                        backgroundPath = if (g.isNull("backgroundPath")) null
                        else g.optString("backgroundPath").trim().takeIf { it.isNotEmpty() },
                        ringtonePath = if (g.isNull("ringtonePath")) null
                        else g.optString("ringtonePath").trim().takeIf { it.isNotEmpty() }
                    )
                )
            }

            val profiles = mutableListOf<CallProfile>()
            val profilesArray = root.optJSONArray("profiles") ?: JSONArray()
            for (i in 0 until minOf(profilesArray.length(), 500)) {
                val p = profilesArray.optJSONObject(i) ?: continue
                val name = p.optString("name").trim()
                if (name.isEmpty()) continue
                profiles.add(
                    CallProfile(
                        id = p.optString("id").ifBlank { "p$i" },
                        name = name,
                        startHour = p.optInt("startHour", 22).coerceIn(0, 23),
                        endHour = p.optInt("endHour", 7).coerceIn(0, 23),
                        daysMask = p.optInt("daysMask", 0x7F) and 0x7F,
                        backgroundType = BackgroundType.fromKey(p.optString("backgroundType", "none")),
                        backgroundPath = if (p.isNull("backgroundPath")) null
                        else p.optString("backgroundPath").trim().takeIf { it.isNotEmpty() },
                        enabled = p.optBoolean("enabled", true),
                        action = normalizeAction(p.optString("action", "none")),
                        ringtonePath = if (p.isNull("ringtonePath")) null
                        else p.optString("ringtonePath").trim().takeIf { it.isNotEmpty() },
                        vibrate = p.optBoolean("vibrate", true)
                    )
                )
            }

            val blocked = mutableListOf<String>()
            val blockedArray = root.optJSONArray("blockedNumbers") ?: JSONArray()
            for (i in 0 until minOf(blockedArray.length(), 5_000)) {
                val n = blockedArray.optString(i).trim()
                if (n.isNotEmpty()) blocked.add(n)
            }

            val prefixes = mutableListOf<String>()
            val prefixesArray = root.optJSONArray("blockedPrefixes") ?: JSONArray()
            for (i in 0 until minOf(prefixesArray.length(), 500)) {
                val r = SpamShield.normalizeRule(prefixesArray.optString(i))
                if (r.isNotEmpty()) prefixes.add(r)
            }

            return CustomizationData(
                settings = normalizeSettings(rawSettings),
                contacts = contacts,
                groups = groups,
                profiles = profiles,
                blockedNumbers = blocked.distinct(),
                blockedPrefixes = prefixes.distinct()
            )
        }
    }
}
