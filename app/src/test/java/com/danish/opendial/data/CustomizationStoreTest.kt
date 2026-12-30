package com.danish.opendial.data

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomizationStoreTest {

    @Test
    fun parseDataWithNullReturnsSafeDefaults() {
        val data = CustomizationStore.parseData(null)
        assertEquals(AppCustomSettings(), data.settings)
        assertTrue(data.contacts.isEmpty())
        assertTrue(data.groups.isEmpty())
        assertTrue(data.profiles.isEmpty())
        assertTrue(data.blockedNumbers.isEmpty())
    }

    @Test
    fun normalizeSettingsClampsRanges() {
        val normalized = CustomizationStore.normalizeSettings(
            AppCustomSettings(
                autoRedialIntervalMs = 10,
                autoRedialMaxCount = 99,
                blurRadius = 99,
                tintPercent = -3,
                recentlyDeletedDays = 0,
                dialPadKeySize = 10,
                dialPadDigitSize = 99,
                dialPadLetterSize = 1,
                dialPadGap = 0,
                dialPadColumnGap = 50,
                dialPadSidePadding = -1,
                dialPadTopPadding = 99,
                dialPadBottomPadding = 41,
                dialPadCorner = 0,
                dialPadVerticalPosition = 150
            )
        )
        assertEquals(1000, normalized.autoRedialIntervalMs)
        assertEquals(10, normalized.autoRedialMaxCount)
        assertEquals(25, normalized.blurRadius)
        assertEquals(0, normalized.tintPercent)
        assertEquals(1, normalized.recentlyDeletedDays)
        assertEquals(28, normalized.dialPadKeySize)
        assertEquals(40, normalized.dialPadDigitSize)
        assertEquals(6, normalized.dialPadLetterSize)
        assertEquals(0, normalized.dialPadGap)
        assertEquals(24, normalized.dialPadColumnGap)
        assertEquals(0, normalized.dialPadSidePadding)
        assertEquals(40, normalized.dialPadTopPadding)
        assertEquals(40, normalized.dialPadBottomPadding)
        assertEquals(8, normalized.dialPadCorner)
        assertEquals(100, normalized.dialPadVerticalPosition)

        val low = CustomizationStore.normalizeSettings(
            AppCustomSettings(
                autoRedialIntervalMs = 999_999,
                autoRedialMaxCount = 0,
                blurRadius = -5,
                tintPercent = 200,
                recentlyDeletedDays = 999_999,
                dialPadKeySize = 200,
                dialPadDigitSize = 2,
                dialPadLetterSize = 50,
                dialPadGap = 99,
                dialPadColumnGap = 1,
                dialPadSidePadding = 99,
                dialPadBottomPadding = -8,
                dialPadCorner = 100,
                dialPadVerticalPosition = -5
            )
        )
        assertEquals(30_000, low.autoRedialIntervalMs)
        assertEquals(1, low.autoRedialMaxCount)
        assertEquals(0, low.blurRadius)
        assertEquals(80, low.tintPercent)
        assertEquals(3650, low.recentlyDeletedDays)
        assertEquals(92, low.dialPadKeySize)
        assertEquals(12, low.dialPadDigitSize)
        assertEquals(18, low.dialPadLetterSize)
        assertEquals(24, low.dialPadGap)
        assertEquals(1, low.dialPadColumnGap)
        assertEquals(40, low.dialPadSidePadding)
        assertEquals(0, low.dialPadBottomPadding)
        assertEquals(50, low.dialPadCorner)
        assertEquals(0, low.dialPadVerticalPosition)
    }

    @Test
    fun normalizeSettingsReplacesUnknownOptionsWithDefaults() {
        val normalized = CustomizationStore.normalizeSettings(
            AppCustomSettings(
                answerStyle = "unknown",
                answerGesture = "unknown",
                appIcon = "not-an-icon",
                dialPadLook = "unknown",
                dialPadShape = "triangle",
                dialPadKeyStyle = "neon",
                dialPadBackground = "rainbow",
                dialPadFont = "comic"
            )
        )
        assertEquals("two_button", normalized.answerStyle)
        assertEquals("style", normalized.answerGesture)
        assertEquals("default", normalized.appIcon)
        assertEquals("dock", normalized.dialPadLook)
        assertEquals("rounded", normalized.dialPadShape)
        assertEquals("tonal", normalized.dialPadKeyStyle)
        assertEquals("auto", normalized.dialPadBackground)
        assertEquals("inter", normalized.dialPadFont)
    }

    @Test
    fun normalizeSettingsPreservesValidValues() {
        val valid = AppCustomSettings(
            answerStyle = "swipe_up",
            answerGesture = "swipe_any",
            appIcon = "blue",
            dialPadLook = "classic",
            dialPadShape = "circle",
            dialPadKeyStyle = "glass",
            dialPadBackground = "midnight",
            dialPadFont = "mono",
            dialPadVerticalPosition = 75
        )
        assertEquals(valid, CustomizationStore.normalizeSettings(valid))
    }

    @Test
    fun betaAnswerStylesAndCallEndedSummaryRoundTrip() {
        assertTrue("liquid_glass" in CustomizationStore.ANSWER_STYLES)
        assertTrue("slider" in CustomizationStore.ANSWER_STYLES)
        assertEquals(
            "liquid_glass",
            CustomizationStore.normalizeSettings(AppCustomSettings(answerStyle = "liquid_glass")).answerStyle
        )
        assertEquals(
            "slider",
            CustomizationStore.normalizeSettings(AppCustomSettings(answerStyle = "slider")).answerStyle
        )
        // The call-ended summary stays opt-in: off by default and for older backups.
        assertFalse(AppCustomSettings().callEndedSummary)
        assertFalse(CustomizationStore.parseData(JSONObject()).settings.callEndedSummary)
        val oldBackup = CustomizationStore.parseData(
            JSONObject().put("settings", JSONObject().put("answerStyle", "liquid_glass"))
        )
        assertFalse(oldBackup.settings.callEndedSummary)
        assertEquals("liquid_glass", oldBackup.settings.answerStyle)
        // Round-trip enabled summary + new styles.
        val json = CustomizationStore.dataToJson(
            CustomizationData(
                settings = AppCustomSettings(
                    answerStyle = "slider",
                    callEndedSummary = true,
                    afterCallSummary = true
                )
            )
        )
        val parsed = CustomizationStore.parseData(JSONObject(json.toString()))
        assertEquals("slider", parsed.settings.answerStyle)
        assertTrue(parsed.settings.callEndedSummary)
        assertTrue(parsed.settings.afterCallSummary)
    }

    @Test
    fun oemAnswerStylesNormalizeAndRoundTrip() {
        assertEquals(17, CustomizationStore.ANSWER_STYLES.size)
        assertEquals(
            CustomizationStore.ANSWER_STYLES.size,
            CustomizationStore.ANSWER_STYLES.toSet().size
        )
        listOf("google", "iphone", "infinix", "nothing").forEach { style ->
            assertTrue(style in CustomizationStore.ANSWER_STYLES)
            assertEquals(
                style,
                CustomizationStore.normalizeSettings(AppCustomSettings(answerStyle = style)).answerStyle
            )
        }
        val json = CustomizationStore.dataToJson(
            CustomizationData(settings = AppCustomSettings(answerStyle = "nothing"))
        )
        assertEquals("nothing", CustomizationStore.parseData(JSONObject(json.toString())).settings.answerStyle)
    }

    @Test
    fun settingsJsonRoundTripPreservesEveryField() {
        val settings = AppCustomSettings(
            autoRedial = true,
            autoRedialIntervalMs = 7000,
            autoRedialMaxCount = 5,
            answerStyle = "swipe_up",
            appIcon = "blue",
            callScreenEnabled = false,
            blurRadius = 12,
            tintPercent = 55,
            showAddNotes = false,
            showRemindMe = false,
            showFullScreenAfterAnswer = false,
            afterCallSummary = false,
            callEndedSummary = true,
            voicemailNumber = "123",
            defaultRingtoneUri = "content://ringtone/1",
            callWaitingSound = "chime",
            recentlyDeletedDays = 60,
            vibrateOnAnswer = false,
            appRingerEnabled = false,
            answerGesture = "swipe_any",
            dialPadLook = "classic",
            dialPadKeySize = 80,
            dialPadDigitSize = 28,
            dialPadGap = 10,
            dialPadShape = "circle",
            dialPadShowLetters = false,
            dialPadHaptic = false,
            dialPadLetterSize = 12,
            dialPadColumnGap = 10,
            dialPadSidePadding = 16,
            dialPadTopPadding = 12,
            dialPadBottomPadding = 14,
            dialPadCorner = 42,
            dialPadKeyStyle = "glass",
            dialPadBackground = "midnight",
            dialPadFont = "mono",
            dialPadShowNumberCard = false,
            dialPadShowSuggestion = false,
            dialPadVerticalPosition = 75
        )
        val json = CustomizationStore.dataToJson(CustomizationData(settings = settings))
        val reparsed = CustomizationStore.parseData(JSONObject(json.toString()))
        assertEquals(settings, reparsed.settings)
    }

    @Test
    fun dataToJsonSerialisesEverySettingsKey() {
        val json = CustomizationStore.dataToJson(
            CustomizationData(settings = AppCustomSettings(dialPadVerticalPosition = 40))
        )
        val settings = json.getJSONObject("settings")
        val expectedKeys = listOf(
            "autoRedial", "autoRedialIntervalMs", "autoRedialMaxCount", "answerStyle", "appIcon",
            "callScreenEnabled", "blurRadius", "tintPercent", "showAddNotes", "showRemindMe",
            "showFullScreenAfterAnswer", "afterCallSummary", "callEndedSummary", "voicemailNumber", "defaultRingtoneUri",
            "callWaitingSound", "recentlyDeletedDays", "vibrateOnAnswer", "appRingerEnabled",
            "answerGesture", "dialPadLook", "dialPadKeySize", "dialPadDigitSize", "dialPadGap", "dialPadShape",
            "dialPadShowLetters", "dialPadHaptic", "dialPadLetterSize", "dialPadColumnGap",
            "dialPadSidePadding", "dialPadTopPadding", "dialPadBottomPadding", "dialPadCorner",
            "dialPadKeyStyle", "dialPadBackground", "dialPadFont", "dialPadShowNumberCard",
            "dialPadShowSuggestion", "dialPadVerticalPosition",
            "blockPrivateNumbers", "vipBypassSpamShield", "quickRejectMessages"
        )
        expectedKeys.forEach { key ->
            assertTrue("Missing settings key: $key", settings.has(key))
        }
        assertEquals(40, settings.getInt("dialPadVerticalPosition"))
        assertEquals("dock", settings.getString("dialPadLook"))
        assertEquals("inter", settings.getString("dialPadFont"))
        assertTrue(settings.getBoolean("dialPadShowNumberCard"))
        assertTrue(settings.getBoolean("dialPadShowSuggestion"))
        assertFalse(settings.getBoolean("blockPrivateNumbers"))
        assertTrue(settings.getBoolean("vipBypassSpamShield"))
        assertTrue(json.has("blockedPrefixes"))
    }

    @Test
    fun parseDataOlderBackupWithoutV218FieldsUsesDefaults() {
        val root = JSONObject().put("settings", JSONObject().put("dialPadKeySize", 72))
        val parsed = CustomizationStore.parseData(root)
        assertEquals(72, parsed.settings.dialPadKeySize)
        assertEquals("dock", parsed.settings.dialPadLook)
        assertEquals("inter", parsed.settings.dialPadFont)
        assertTrue(parsed.settings.dialPadShowNumberCard)
        assertTrue(parsed.settings.dialPadShowSuggestion)
        assertFalse(parsed.settings.blockPrivateNumbers)
        assertTrue(parsed.settings.vipBypassSpamShield)
        assertTrue(parsed.settings.quickRejectMessages.isEmpty())
        assertTrue(parsed.blockedPrefixes.isEmpty())
        assertEquals(100, parsed.settings.dialPadVerticalPosition)
        assertEquals(34, parsed.settings.dialPadCorner)
    }

    @Test
    fun parseDataReadsAndClampsVerticalPosition() {
        val mid = CustomizationStore.parseData(
            JSONObject().put(
                "settings",
                JSONObject()
                    .put("dialPadVerticalPosition", 50)
                    .put("dialPadFont", "serif")
                    .put("dialPadShowNumberCard", false)
                    .put("dialPadShowSuggestion", false)
            )
        )
        assertEquals(50, mid.settings.dialPadVerticalPosition)
        assertEquals("serif", mid.settings.dialPadFont)
        assertFalse(mid.settings.dialPadShowNumberCard)
        assertFalse(mid.settings.dialPadShowSuggestion)

        val high = CustomizationStore.parseData(
            JSONObject().put("settings", JSONObject().put("dialPadVerticalPosition", 250))
        )
        assertEquals(100, high.settings.dialPadVerticalPosition)

        val low = CustomizationStore.parseData(
            JSONObject().put("settings", JSONObject().put("dialPadVerticalPosition", -7))
        )
        assertEquals(0, low.settings.dialPadVerticalPosition)

        val badFont = CustomizationStore.parseData(
            JSONObject().put("settings", JSONObject().put("dialPadFont", "comic"))
        )
        assertEquals("inter", badFont.settings.dialPadFont)

        val badLook = CustomizationStore.parseData(
            JSONObject().put("settings", JSONObject().put("dialPadLook", "floating"))
        )
        assertEquals("dock", badLook.settings.dialPadLook)

        val classic = CustomizationStore.parseData(
            JSONObject().put(
                "settings",
                JSONObject()
                    .put("dialPadLook", "classic")
                    .put("dialPadFont", "pixel")
            )
        )
        assertEquals("classic", classic.settings.dialPadLook)
        assertEquals("pixel", classic.settings.dialPadFont)
    }

    @Test
    fun parseDataHandlesContactsGroupsProfilesAndBlockedNumbers() {
        val root = JSONObject()
            .put("settings", JSONObject().put("dialPadVerticalPosition", 250))
            .put(
                "contacts",
                JSONArray()
                    .put(
                        JSONObject()
                            .put("number", " 9876543210 ")
                            .put("backgroundType", "gradient")
                            .put("backgroundPath", "aurora")
                            .put("statusText", " Busy ")
                            .put("statusEmoji", " 🔥 ")
                            .put("groupId", " g1 ")
                    )
                    .put(JSONObject().put("number", "   "))
            )
            .put(
                "groups",
                JSONArray()
                    .put(
                        JSONObject()
                            .put("id", "")
                            .put("name", " Family ")
                            .put("numbers", JSONArray().put("111").put(" ").put("222"))
                            .put("backgroundType", "image")
                            .put("backgroundPath", " /missing/file.jpg ")
                    )
                    .put(JSONObject().put("name", "   "))
            )
            .put(
                "profiles",
                JSONArray()
                    .put(
                        JSONObject()
                            .put("id", "p1")
                            .put("name", " Night ")
                            .put("startHour", 30)
                            .put("endHour", -4)
                            .put("daysMask", 0xFF)
                            .put("action", "reject_all")
                            .put("enabled", false)
                    )
                    .put(JSONObject().put("name", " "))
            )
            .put(
                "blockedNumbers",
                JSONArray().put("111").put(" 222 ").put("111").put("")
            )

        val data = CustomizationStore.parseData(root)
        assertEquals(100, data.settings.dialPadVerticalPosition)

        assertEquals(1, data.contacts.size)
        val contact = data.contacts.single()
        assertEquals("9876543210", contact.number)
        assertEquals(BackgroundType.GRADIENT, contact.backgroundType)
        assertEquals("aurora", contact.backgroundPath)
        assertEquals("Busy", contact.statusText)
        assertEquals("🔥", contact.statusEmoji)
        assertEquals("g1", contact.groupId)

        assertEquals(1, data.groups.size)
        val group = data.groups.single()
        assertEquals("g0", group.id)
        assertEquals("Family", group.name)
        assertEquals(listOf("111", "222"), group.numbers)
        assertEquals(BackgroundType.IMAGE, group.backgroundType)
        assertEquals("/missing/file.jpg", group.backgroundPath)

        assertEquals(1, data.profiles.size)
        val profile = data.profiles.single()
        assertEquals("p1", profile.id)
        assertEquals("Night", profile.name)
        assertEquals(23, profile.startHour)
        assertEquals(0, profile.endHour)
        assertEquals(0x7F, profile.daysMask)
        assertEquals("reject_all", profile.action)
        assertFalse(profile.enabled)

        assertEquals(listOf("111", "222"), data.blockedNumbers)
    }

    @Test
    fun parseDataDefaultsInvalidActionAndUnknownBackgroundType() {
        val root = JSONObject().put(
            "profiles",
            JSONArray().put(
                JSONObject()
                    .put("name", "Work")
                    .put("action", "block_everything")
                    .put("backgroundType", "hologram")
            )
        )
        val profile = CustomizationStore.parseData(root).profiles.single()
        assertEquals("none", profile.action)
        assertEquals(BackgroundType.NONE, profile.backgroundType)
        assertEquals("p0", profile.id)
        assertTrue(profile.enabled)
    }

    @Test
    fun keyOfNormalisesNumbersAndFallsBackToTrimmedText() {
        assertEquals("9876543210", CustomizationStore.keyOf("+91 98765 43210"))
        assertEquals("123", CustomizationStore.keyOf("12-3"))
        assertEquals("abc", CustomizationStore.keyOf(" abc "))
        assertEquals("", CustomizationStore.keyOf("   "))
    }

    @Test
    fun normalizeActionOnlyAllowsKnownActions() {
        assertEquals("none", CustomizationStore.normalizeAction(null))
        assertEquals("none", CustomizationStore.normalizeAction("block"))
        assertEquals("reject_unknown", CustomizationStore.normalizeAction("reject_unknown"))
        assertEquals("reject_all", CustomizationStore.normalizeAction("reject_all"))
    }

    @Test
    fun dataToJsonRoundTripsContactsGroupsAndProfiles() {
        val data = CustomizationData(
            contacts = listOf(
                ContactCustom(
                    number = "9876543210",
                    backgroundType = BackgroundType.GRADIENT,
                    backgroundPath = "aurora",
                    statusText = "Busy",
                    statusEmoji = "🔥",
                    groupId = "g1"
                )
            ),
            groups = listOf(
                CallGroup(id = "g1", name = "Family", numbers = listOf("111", "222"))
            ),
            profiles = listOf(
                CallProfile(id = "p1", name = "Night", startHour = 22, endHour = 7, daysMask = 0b0011111)
            ),
            blockedNumbers = listOf("111")
        )
        val parsed = CustomizationStore.parseData(JSONObject(CustomizationStore.dataToJson(data).toString()))
        assertEquals(data.contacts, parsed.contacts)
        assertEquals(data.groups, parsed.groups)
        assertEquals(data.profiles, parsed.profiles)
        assertEquals(data.blockedNumbers, parsed.blockedNumbers)
    }

    @Test
    fun parseDataAcceptsEmptySettingsObject() {
        val parsed = CustomizationStore.parseData(JSONObject())
        assertEquals(AppCustomSettings(), parsed.settings)
        assertNull(parsed.contacts.firstOrNull())
    }
}
