package com.danish.opendial.data

import android.content.Context
import com.danish.opendial.util.PhoneUtils
import com.danish.opendial.util.SpamShield
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar
import java.util.UUID

/**
 * Local-only store for the customisation features: per-contact call screens,
 * ringtones, call status, groups, time profiles, blocked numbers and app-wide
 * call settings. Everything lives in one SharedPreferences JSON blob so it is
 * easy to back up.
 */
class CustomizationStore(context: Context) {

    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    init {
        BackgroundManager.registerFilesDir(app)
    }

    fun load(): CustomizationData = synchronized(LOCK) {
        parseData(readRootLocked())
    }

    fun save(data: CustomizationData) {
        synchronized(LOCK) {
            saveLocked(data)
        }
    }

    private fun saveLocked(data: CustomizationData) {
        prefs.edit().putString(KEY_DATA, dataToJson(data).toString()).apply()
    }

    private fun mutate(block: (CustomizationData) -> CustomizationData): CustomizationData =
        synchronized(LOCK) {
            val updated = block(parseData(readRootLocked()))
            saveLocked(updated)
            updated
        }

    private inline fun mutateWithCleanup(
        crossinline findPrevious: (CustomizationData) -> List<String?>,
        crossinline transform: (CustomizationData) -> CustomizationData
    ): CustomizationData {
        val (updated, candidates) = synchronized(LOCK) {
            val current = parseData(readRootLocked())
            val prevPaths = findPrevious(current)
            val next = transform(current)
            saveLocked(next)
            next to prevPaths
        }
        // Delete orphaned media strictly after the updated JSON has been saved.
        candidates.forEach { path ->
            if (!path.isNullOrBlank()) deleteQuietly(path, updated)
        }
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
        val rule = SpamShield.normalizeRule(rawRule).take(MAX_PREFIX_LEN)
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
                    .map { msg -> msg.trim().take(MAX_QUICK_REJECT_LEN) }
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
        val key = keyOf(number).take(MAX_NUMBER_LEN)
        if (key.isEmpty()) return data
        val existing = data.contacts.firstOrNull { it.number == key } ?: ContactCustom(key)
        val updated = transform(existing)
        val others = data.contacts.filterNot { it.number == key }
        val contacts = if (updated.isEmpty) others else others + updated
        return data.copy(contacts = contacts)
    }

    fun setContactBackground(number: String, type: BackgroundType, path: String?): CustomizationData =
        mutateWithCleanup(
            findPrevious = { data ->
                listOf(data.contacts.firstOrNull { it.number == keyOf(number) }?.backgroundPath)
                    .filterNot { it == path }
            },
            transform = { data ->
                upsertContact(data, number) { c -> c.copy(backgroundType = type, backgroundPath = path) }
            }
        )

    fun removeContactBackground(number: String): CustomizationData =
        mutateWithCleanup(
            findPrevious = { data ->
                listOf(data.contacts.firstOrNull { it.number == keyOf(number) }?.backgroundPath)
            },
            transform = { data ->
                upsertContact(data, number) { c ->
                    c.copy(backgroundType = BackgroundType.NONE, backgroundPath = null)
                }
            }
        )

    fun setContactRingtone(number: String, path: String, isVideo: Boolean): CustomizationData =
        mutateWithCleanup(
            findPrevious = { data ->
                listOf(
                    data.contacts.firstOrNull { it.number == keyOf(number) }
                        ?.let { if (isVideo) it.videoRingtonePath else it.ringtonePath }
                ).filterNot { it == path }
            },
            transform = { data ->
                upsertContact(data, number) { c ->
                    if (isVideo) c.copy(videoRingtonePath = path) else c.copy(ringtonePath = path)
                }
            }
        )

    fun clearContactRingtone(number: String, isVideo: Boolean): CustomizationData =
        mutateWithCleanup(
            findPrevious = { data ->
                listOf(
                    data.contacts.firstOrNull { it.number == keyOf(number) }
                        ?.let { if (isVideo) it.videoRingtonePath else it.ringtonePath }
                )
            },
            transform = { data ->
                upsertContact(data, number) { c ->
                    if (isVideo) c.copy(videoRingtonePath = null) else c.copy(ringtonePath = null)
                }
            }
        )

    fun setContactStatus(number: String, emoji: String, text: String): CustomizationData =
        mutate {
            upsertContact(it, number) { c ->
                c.copy(
                    statusEmoji = emoji.trim().take(MAX_STATUS_EMOJI_LEN),
                    statusText = text.trim().take(MAX_STATUS_TEXT_LEN)
                )
            }
        }

    fun removeContactStatus(number: String): CustomizationData =
        mutate {
            upsertContact(it, number) { c -> c.copy(statusEmoji = "", statusText = "") }
        }

    fun setContactGroup(number: String, groupId: String?): CustomizationData =
        mutate {
            upsertContact(it, number) { c ->
                c.copy(groupId = groupId?.trim()?.take(MAX_ID_LEN)?.takeIf { g -> g.isNotBlank() })
            }
        }

    fun removeContactCustom(number: String): CustomizationData {
        val key = keyOf(number)
        return mutateWithCleanup(
            findPrevious = { data ->
                val existing = data.contacts.firstOrNull { it.number == key }
                listOf(existing?.backgroundPath, existing?.ringtonePath, existing?.videoRingtonePath)
            },
            transform = { data ->
                data.copy(contacts = data.contacts.filterNot { it.number == key })
            }
        )
    }

    // ---- groups ----------------------------------------------------------

    fun addGroup(name: String, numbers: List<String>): CustomizationData =
        mutate { data ->
            require(data.groups.size < MAX_GROUPS) { "Maximum number of groups reached ($MAX_GROUPS)" }
            val group = CallGroup(
                id = "g_${UUID.randomUUID().toString().take(8)}",
                name = name.trim().take(MAX_NAME_LEN),
                numbers = numbers.map { keyOf(it).take(MAX_NUMBER_LEN) }
                    .filter { it.isNotEmpty() }
                    .distinct()
                    .take(MAX_NUMBERS_PER_GROUP)
            )
            data.copy(groups = data.groups + group)
        }

    fun updateGroup(group: CallGroup): CustomizationData =
        mutate { data ->
            val sanitized = group.copy(
                name = group.name.trim().take(MAX_NAME_LEN),
                numbers = group.numbers.map { keyOf(it).take(MAX_NUMBER_LEN) }
                    .filter { it.isNotEmpty() }
                    .distinct()
                    .take(MAX_NUMBERS_PER_GROUP)
            )
            data.copy(groups = data.groups.map { if (it.id == group.id) sanitized else it })
        }

    fun setGroupBackground(groupId: String, type: BackgroundType, path: String?): CustomizationData =
        mutateWithCleanup(
            findPrevious = { data ->
                listOf(data.groups.firstOrNull { it.id == groupId }?.backgroundPath)
                    .filterNot { it == path }
            },
            transform = { data ->
                data.copy(groups = data.groups.map { g ->
                    if (g.id == groupId) g.copy(backgroundType = type, backgroundPath = path) else g
                })
            }
        )

    fun removeGroupBackground(groupId: String): CustomizationData =
        mutateWithCleanup(
            findPrevious = { data ->
                listOf(data.groups.firstOrNull { it.id == groupId }?.backgroundPath)
            },
            transform = { data ->
                data.copy(groups = data.groups.map { g ->
                    if (g.id == groupId) g.copy(backgroundType = BackgroundType.NONE, backgroundPath = null) else g
                })
            }
        )

    fun setGroupRingtone(groupId: String, path: String?): CustomizationData =
        mutateWithCleanup(
            findPrevious = { data ->
                listOf(data.groups.firstOrNull { it.id == groupId }?.ringtonePath)
                    .filterNot { it == path }
            },
            transform = { data ->
                data.copy(groups = data.groups.map { g ->
                    if (g.id == groupId) g.copy(ringtonePath = path) else g
                })
            }
        )

    fun removeGroup(groupId: String): CustomizationData =
        mutateWithCleanup(
            findPrevious = { data ->
                val previous = data.groups.firstOrNull { it.id == groupId }
                listOf(previous?.backgroundPath, previous?.ringtonePath)
            },
            transform = { data ->
                data.copy(
                    groups = data.groups.filterNot { it.id == groupId },
                    contacts = data.contacts.map { c -> if (c.groupId == groupId) c.copy(groupId = null) else c }
                        .filterNot { it.isEmpty }
                )
            }
        )

    // ---- profiles --------------------------------------------------------

    fun addProfile(
        name: String,
        startHour: Int,
        endHour: Int,
        daysMask: Int,
        action: String = "none"
    ): CustomizationData =
        mutate { data ->
            require(data.profiles.size < MAX_PROFILES) { "Maximum number of profiles reached ($MAX_PROFILES)" }
            val profile = CallProfile(
                id = "p_${UUID.randomUUID().toString().take(8)}",
                name = name.trim().take(MAX_NAME_LEN).ifEmpty { "Profile" },
                startHour = startHour.coerceIn(0, 23),
                endHour = endHour.coerceIn(0, 23),
                daysMask = daysMask and 0x7F,
                action = normalizeAction(action)
            )
            data.copy(profiles = data.profiles + profile)
        }

    fun updateProfile(profile: CallProfile): CustomizationData =
        mutate { data ->
            val sanitized = profile.copy(
                name = profile.name.trim().take(MAX_NAME_LEN).ifEmpty { "Profile" },
                startHour = profile.startHour.coerceIn(0, 23),
                endHour = profile.endHour.coerceIn(0, 23),
                daysMask = profile.daysMask and 0x7F,
                action = normalizeAction(profile.action)
            )
            data.copy(profiles = data.profiles.map {
                if (it.id == profile.id) sanitized else it
            })
        }

    fun setProfileBackground(profileId: String, type: BackgroundType, path: String?): CustomizationData =
        mutateWithCleanup(
            findPrevious = { data ->
                listOf(data.profiles.firstOrNull { it.id == profileId }?.backgroundPath)
                    .filterNot { it == path }
            },
            transform = { data ->
                data.copy(profiles = data.profiles.map { p ->
                    if (p.id == profileId) p.copy(backgroundType = type, backgroundPath = path) else p
                })
            }
        )

    fun removeProfileBackground(profileId: String): CustomizationData =
        mutateWithCleanup(
            findPrevious = { data ->
                listOf(data.profiles.firstOrNull { it.id == profileId }?.backgroundPath)
            },
            transform = { data ->
                data.copy(profiles = data.profiles.map { p ->
                    if (p.id == profileId) p.copy(backgroundType = BackgroundType.NONE, backgroundPath = null) else p
                })
            }
        )

    fun setProfileRingtone(profileId: String, path: String?): CustomizationData =
        mutateWithCleanup(
            findPrevious = { data ->
                listOf(data.profiles.firstOrNull { it.id == profileId }?.ringtonePath)
                    .filterNot { it == path }
            },
            transform = { data ->
                data.copy(profiles = data.profiles.map { p ->
                    if (p.id == profileId) p.copy(ringtonePath = path) else p
                })
            }
        )

    fun removeProfile(profileId: String): CustomizationData =
        mutateWithCleanup(
            findPrevious = { data ->
                val previous = data.profiles.firstOrNull { it.id == profileId }
                listOf(previous?.backgroundPath, previous?.ringtonePath)
            },
            transform = { data -> data.copy(profiles = data.profiles.filterNot { it.id == profileId }) }
        )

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
        BackgroundManager.registerFilesDir(context)
        val data = load()
        val key = keyOf(rawNumber)
        val settings = data.settings
        val contact = data.contacts.firstOrNull { it.number == key }

        var ringtone = contact?.ringtonePath?.takeIf { isSafeAppFile(it) }
        var videoRingtone = contact?.videoRingtonePath?.takeIf { isSafeAppFile(it) }

        val group = data.groups.firstOrNull { g ->
            g.id == contact?.groupId || (key.isNotEmpty() && key in g.numbers)
        }
        if (ringtone == null) ringtone = group?.ringtonePath?.takeIf { isSafeAppFile(it) }

        var bgType = BackgroundType.NONE
        var bgPath: String? = null

        if (contact != null && contact.hasBackground && isUsableBackground(contact.backgroundType, contact.backgroundPath, context)) {
            bgType = contact.backgroundType
            bgPath = contact.backgroundPath
        } else {
            if (group != null && group.hasBackground && isUsableBackground(group.backgroundType, group.backgroundPath, context)) {
                bgType = group.backgroundType
                bgPath = group.backgroundPath
            } else {
                val profile = data.profiles.firstOrNull { p ->
                    p.enabled && p.hasBackground &&
                        isUsableBackground(p.backgroundType, p.backgroundPath, context) &&
                        matchesProfile(p, nowMillis)
                }
                if (profile != null) {
                    bgType = profile.backgroundType
                    bgPath = profile.backgroundPath
                } else {
                    val default = PrefsStore(context).getBackground()
                    if (default.type != BackgroundType.NONE && isUsableBackground(default.type, default.path, context)) {
                        bgType = default.type
                        bgPath = default.path
                    }
                }
            }
        }

        if (ringtone == null) {
            val profile = data.profiles.firstOrNull { p ->
                p.enabled && p.hasRingtone && isSafeAppFile(p.ringtonePath) && matchesProfile(p, nowMillis)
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

    fun exportJson(): JSONObject = synchronized(LOCK) {
        dataToJson(parseData(readRootLocked()))
    }

    /**
     * Validates and sanitizes customisation JSON without mutating stored prefs.
     * Requires at least one recognized top-level OpenDial key so `{}` never wipes data.
     */
    internal fun prepareImport(
        root: JSONObject?,
        extraAllowedPaths: Set<String> = emptySet()
    ): CustomizationData? {
        if (root == null) return null
        require(RECOGNIZED_TOP_KEYS.any { root.has(it) }) {
            "Unrecognized customization backup block"
        }
        val raw = parseData(root, applyImportCaps = true)
        val allowedCanonical = if (extraAllowedPaths.isEmpty()) emptySet() else {
            extraAllowedPaths.mapNotNullTo(HashSet()) { canonicalOrNull(it) }
        }
        fun isAllowedFile(path: String?): Boolean {
            if (path.isNullOrBlank()) return false
            if (!isInsideFilesDir(app, path)) return false
            if (exists(path)) return true
            val canonical = canonicalOrNull(path) ?: return false
            return canonical in allowedCanonical
        }
        fun sanitizeBg(type: BackgroundType, path: String?): String? = when (type) {
            BackgroundType.NONE -> null
            BackgroundType.GRADIENT -> path?.takeIf { it.isNotBlank() }
            else -> path?.takeIf { isAllowedFile(it) }
        }
        return raw.copy(
            settings = normalizeSettings(raw.settings).let { s ->
                s.copy(defaultRingtoneUri = s.defaultRingtoneUri.takeIf { isAllowedFile(it) }.orEmpty())
            },
            contacts = raw.contacts.map { c ->
                val bgPath = sanitizeBg(c.backgroundType, c.backgroundPath)
                val keepBg = c.backgroundType != BackgroundType.NONE && bgPath != null
                c.copy(
                    backgroundType = if (keepBg) c.backgroundType else BackgroundType.NONE,
                    backgroundPath = if (keepBg) bgPath else null,
                    ringtonePath = c.ringtonePath?.takeIf { isAllowedFile(it) },
                    videoRingtonePath = c.videoRingtonePath?.takeIf { isAllowedFile(it) }
                )
            }.filterNot { it.isEmpty },
            groups = raw.groups.mapNotNull { g ->
                val path = sanitizeBg(g.backgroundType, g.backgroundPath)
                if (g.name.isBlank()) null
                else g.copy(
                    backgroundType = if (g.hasBackground && path != null) g.backgroundType else BackgroundType.NONE,
                    backgroundPath = if (g.hasBackground) path else null,
                    ringtonePath = g.ringtonePath?.takeIf { isAllowedFile(it) }
                )
            },
            profiles = raw.profiles.mapNotNull { p ->
                val path = sanitizeBg(p.backgroundType, p.backgroundPath)
                if (p.name.isBlank()) null
                else p.copy(
                    backgroundType = if (p.hasBackground && path != null) p.backgroundType else BackgroundType.NONE,
                    backgroundPath = if (p.hasBackground) path else null,
                    ringtonePath = p.ringtonePath?.takeIf { isAllowedFile(it) }
                )
            }
        )
    }

    /** Validates and stores customisation data from a backup. Throws on malformed input. */
    fun importJson(root: JSONObject?) {
        if (root == null) return
        synchronized(LOCK) {
            val sanitized = prepareImport(root) ?: return
            saveLocked(sanitized)
        }
    }

    private fun isSafeAppFile(path: String?): Boolean = isInsideFilesDir(app, path) && exists(path)

    private fun deleteQuietly(path: String, currentData: CustomizationData? = null) {
        if (!isInsideFilesDir(app, path)) return
        try {
            val f = File(path)
            val canonical = f.canonicalPath
            val defaultBgCanonical = File(app.filesDir, "call_background").canonicalPath
            if (canonical == defaultBgCanonical) return

            val data = currentData ?: load()
            if (isPathReferenced(canonical, data)) return
            val defaultBgPath = PrefsStore(app).getBackground().path
            if (!defaultBgPath.isNullOrBlank() && canonicalOrNull(defaultBgPath) == canonical) return

            if (f.exists() && f.isFile) f.delete()
        } catch (_: Exception) {
        }
    }

    private fun isPathReferenced(canonical: String, data: CustomizationData): Boolean {
        fun matches(candidate: String?): Boolean =
            !candidate.isNullOrBlank() && canonicalOrNull(candidate) == canonical

        if (matches(data.settings.defaultRingtoneUri)) return true
        for (c in data.contacts) {
            if (matches(c.backgroundPath) || matches(c.ringtonePath) || matches(c.videoRingtonePath)) return true
        }
        for (g in data.groups) {
            if (matches(g.backgroundPath) || matches(g.ringtonePath)) return true
        }
        for (p in data.profiles) {
            if (matches(p.backgroundPath) || matches(p.ringtonePath)) return true
        }
        return false
    }

    // ---- JSON helpers ----------------------------------------------------

    private fun readRootLocked(): JSONObject? {
        val raw = prefs.getString(KEY_DATA, null) ?: return null
        return try {
            JSONObject(raw)
        } catch (_: Exception) {
            // Preserve the unreadable blob so a subsequent save never destroys it silently.
            try {
                prefs.edit().putString(KEY_DATA_CORRUPT, raw).apply()
            } catch (_: Exception) {
            }
            null
        }
    }

    companion object {
        private val LOCK = Any()

        private val RECOGNIZED_TOP_KEYS = setOf(
            "settings", "contacts", "groups", "profiles", "blockedNumbers", "blockedPrefixes"
        )

        private const val MAX_GROUPS = 100
        private const val MAX_PROFILES = 100
        private const val MAX_NUMBERS_PER_GROUP = 500
        private const val MAX_NUMBER_LEN = 64
        private const val MAX_NAME_LEN = 120
        private const val MAX_ID_LEN = 64
        private const val MAX_PATH_LEN = 512
        private const val MAX_STATUS_TEXT_LEN = 120
        private const val MAX_STATUS_EMOJI_LEN = 16
        private const val MAX_PREFIX_LEN = 64
        private const val MAX_QUICK_REJECT_LEN = 200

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
        private const val KEY_DATA_CORRUPT = "customization_v1_corrupt"

        private fun optCleanString(obj: JSONObject, key: String, fallback: String = ""): String =
            if (obj.isNull(key)) fallback else obj.optString(key, fallback)

        private fun optCleanArrayString(arr: JSONArray, index: Int): String =
            if (arr.isNull(index)) "" else arr.optString(index, "")

        private fun canonicalOrNull(path: String): String? = try {
            File(path).canonicalPath
        } catch (_: Exception) {
            null
        }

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

        private fun exists(path: String?): Boolean = !path.isNullOrBlank() && File(path).isFile

        private fun isInsideFilesDir(context: Context, path: String?): Boolean =
            BackgroundManager.isInsideFilesDir(context, path)

        fun isUsableBackground(type: BackgroundType, path: String?, context: Context? = null): Boolean = when (type) {
            BackgroundType.NONE -> false
            BackgroundType.GRADIENT -> !path.isNullOrBlank()
            else -> exists(path) && (context == null || isInsideFilesDir(context, path))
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
        internal fun parseData(root: JSONObject?, applyImportCaps: Boolean = false): CustomizationData {
            if (root == null) return CustomizationData()
            val o = root.optJSONObject("settings") ?: JSONObject()
            val rawSettings = AppCustomSettings(
                autoRedial = o.optBoolean("autoRedial", false),
                autoRedialIntervalMs = o.optInt("autoRedialIntervalMs", 5000),
                autoRedialMaxCount = o.optInt("autoRedialMaxCount", 3),
                answerStyle = optCleanString(o, "answerStyle", "two_button"),
                appIcon = optCleanString(o, "appIcon", "default").ifBlank { "default" },
                callScreenEnabled = o.optBoolean("callScreenEnabled", true),
                blurRadius = o.optInt("blurRadius", 8),
                tintPercent = o.optInt("tintPercent", 35),
                showAddNotes = o.optBoolean("showAddNotes", true),
                showRemindMe = o.optBoolean("showRemindMe", true),
                showFullScreenAfterAnswer = o.optBoolean("showFullScreenAfterAnswer", true),
                afterCallSummary = o.optBoolean("afterCallSummary", true),
                callEndedSummary = o.optBoolean("callEndedSummary", false),
                voicemailNumber = optCleanString(o, "voicemailNumber", "").trim().take(MAX_NUMBER_LEN),
                defaultRingtoneUri = optCleanString(o, "defaultRingtoneUri", "").trim().take(MAX_PATH_LEN),
                callWaitingSound = optCleanString(o, "callWaitingSound", "default").trim().take(64).ifBlank { "default" },
                recentlyDeletedDays = o.optInt("recentlyDeletedDays", 30),
                vibrateOnAnswer = o.optBoolean("vibrateOnAnswer", true),
                appRingerEnabled = o.optBoolean("appRingerEnabled", true),
                answerGesture = optCleanString(o, "answerGesture", "style").ifBlank { "style" },
                dialPadLook = optCleanString(o, "dialPadLook", "dock").ifBlank { "dock" },
                dialPadKeySize = o.optInt("dialPadKeySize", 56),
                dialPadDigitSize = o.optInt("dialPadDigitSize", 22),
                dialPadGap = o.optInt("dialPadGap", 6),
                dialPadShape = optCleanString(o, "dialPadShape", "rounded").ifBlank { "rounded" },
                dialPadShowLetters = o.optBoolean("dialPadShowLetters", false),
                dialPadHaptic = o.optBoolean("dialPadHaptic", true),
                dialPadLetterSize = o.optInt("dialPadLetterSize", 9),
                dialPadColumnGap = o.optInt("dialPadColumnGap", 6),
                dialPadSidePadding = o.optInt("dialPadSidePadding", 16),
                dialPadTopPadding = o.optInt("dialPadTopPadding", 4),
                dialPadBottomPadding = o.optInt("dialPadBottomPadding", 4),
                dialPadCorner = o.optInt("dialPadCorner", 34),
                dialPadKeyStyle = optCleanString(o, "dialPadKeyStyle", "tonal").ifBlank { "tonal" },
                dialPadBackground = optCleanString(o, "dialPadBackground", "auto").ifBlank { "auto" },
                dialPadFont = optCleanString(o, "dialPadFont", "inter").ifBlank { "inter" },
                dialPadShowNumberCard = o.optBoolean("dialPadShowNumberCard", true),
                dialPadShowSuggestion = o.optBoolean("dialPadShowSuggestion", true),
                dialPadVerticalPosition = o.optInt("dialPadVerticalPosition", 100),
                blockPrivateNumbers = o.optBoolean("blockPrivateNumbers", false),
                vipBypassSpamShield = o.optBoolean("vipBypassSpamShield", true),
                quickRejectMessages = buildList {
                    val arr = o.optJSONArray("quickRejectMessages") ?: JSONArray()
                    for (i in 0 until minOf(arr.length(), 10)) {
                        val m = optCleanArrayString(arr, i).trim().take(MAX_QUICK_REJECT_LEN)
                        if (m.isNotEmpty()) add(m)
                    }
                }.distinct()
            )

            val contacts = mutableListOf<ContactCustom>()
            val seenContacts = HashSet<String>()
            val contactsArray = root.optJSONArray("contacts") ?: JSONArray()
            for (i in 0 until minOf(contactsArray.length(), 5_000)) {
                val c = contactsArray.optJSONObject(i) ?: continue
                val number = keyOf(optCleanString(c, "number")).take(MAX_NUMBER_LEN)
                if (number.isEmpty() || !seenContacts.add(number)) continue
                fun optPath(name: String): String? =
                    optCleanString(c, name).trim().take(MAX_PATH_LEN).takeIf { it.isNotEmpty() }
                contacts.add(
                    ContactCustom(
                        number = number,
                        backgroundType = BackgroundType.fromKey(optCleanString(c, "backgroundType", "none")),
                        backgroundPath = optPath("backgroundPath"),
                        ringtonePath = optPath("ringtonePath"),
                        videoRingtonePath = optPath("videoRingtonePath"),
                        statusText = optCleanString(c, "statusText").trim().take(MAX_STATUS_TEXT_LEN),
                        statusEmoji = optCleanString(c, "statusEmoji").trim().take(MAX_STATUS_EMOJI_LEN),
                        groupId = optCleanString(c, "groupId").trim().take(MAX_ID_LEN).takeIf { it.isNotEmpty() }
                    )
                )
            }

            val groups = mutableListOf<CallGroup>()
            val seenGroupIds = HashSet<String>()
            val groupsArray = root.optJSONArray("groups") ?: JSONArray()
            val groupLimit = if (applyImportCaps) minOf(groupsArray.length(), MAX_GROUPS) else groupsArray.length()
            for (i in 0 until groupLimit) {
                val g = groupsArray.optJSONObject(i) ?: continue
                val name = optCleanString(g, "name").trim().take(MAX_NAME_LEN)
                if (name.isEmpty()) continue
                val id = optCleanString(g, "id").trim().take(MAX_ID_LEN).ifBlank { "g$i" }
                if (!seenGroupIds.add(id)) continue
                val numbersArray = g.optJSONArray("numbers") ?: JSONArray()
                val seenNums = HashSet<String>()
                val numbers = buildList {
                    for (j in 0 until minOf(numbersArray.length(), MAX_NUMBERS_PER_GROUP)) {
                        val n = keyOf(optCleanArrayString(numbersArray, j)).take(MAX_NUMBER_LEN)
                        if (n.isNotEmpty() && seenNums.add(n)) add(n)
                    }
                }
                groups.add(
                    CallGroup(
                        id = id,
                        name = name,
                        numbers = numbers,
                        backgroundType = BackgroundType.fromKey(optCleanString(g, "backgroundType", "none")),
                        backgroundPath = optCleanString(g, "backgroundPath").trim().take(MAX_PATH_LEN).takeIf { it.isNotEmpty() },
                        ringtonePath = optCleanString(g, "ringtonePath").trim().take(MAX_PATH_LEN).takeIf { it.isNotEmpty() }
                    )
                )
            }

            val profiles = mutableListOf<CallProfile>()
            val seenProfileIds = HashSet<String>()
            val profilesArray = root.optJSONArray("profiles") ?: JSONArray()
            val profileLimit = if (applyImportCaps) minOf(profilesArray.length(), MAX_PROFILES) else profilesArray.length()
            for (i in 0 until profileLimit) {
                val p = profilesArray.optJSONObject(i) ?: continue
                val name = optCleanString(p, "name").trim().take(MAX_NAME_LEN)
                if (name.isEmpty()) continue
                val id = optCleanString(p, "id").trim().take(MAX_ID_LEN).ifBlank { "p$i" }
                if (!seenProfileIds.add(id)) continue
                profiles.add(
                    CallProfile(
                        id = id,
                        name = name,
                        startHour = p.optInt("startHour", 22).coerceIn(0, 23),
                        endHour = p.optInt("endHour", 7).coerceIn(0, 23),
                        daysMask = p.optInt("daysMask", 0x7F) and 0x7F,
                        backgroundType = BackgroundType.fromKey(optCleanString(p, "backgroundType", "none")),
                        backgroundPath = optCleanString(p, "backgroundPath").trim().take(MAX_PATH_LEN).takeIf { it.isNotEmpty() },
                        enabled = p.optBoolean("enabled", true),
                        action = normalizeAction(optCleanString(p, "action", "none")),
                        ringtonePath = optCleanString(p, "ringtonePath").trim().take(MAX_PATH_LEN).takeIf { it.isNotEmpty() },
                        vibrate = p.optBoolean("vibrate", true)
                    )
                )
            }

            val blocked = mutableListOf<String>()
            val seenBlocked = HashSet<String>()
            val blockedArray = root.optJSONArray("blockedNumbers") ?: JSONArray()
            for (i in 0 until minOf(blockedArray.length(), 5_000)) {
                val n = keyOf(optCleanArrayString(blockedArray, i)).take(MAX_NUMBER_LEN)
                if (n.isNotEmpty() && seenBlocked.add(n)) blocked.add(n)
            }

            val prefixes = mutableListOf<String>()
            val seenPrefixes = HashSet<String>()
            val prefixesArray = root.optJSONArray("blockedPrefixes") ?: JSONArray()
            for (i in 0 until minOf(prefixesArray.length(), 500)) {
                val r = SpamShield.normalizeRule(optCleanArrayString(prefixesArray, i)).take(MAX_PREFIX_LEN)
                if (r.isNotEmpty() && seenPrefixes.add(r)) prefixes.add(r)
            }

            return CustomizationData(
                settings = normalizeSettings(rawSettings),
                contacts = contacts,
                groups = groups,
                profiles = profiles,
                blockedNumbers = blocked,
                blockedPrefixes = prefixes
            )
        }
    }
}
