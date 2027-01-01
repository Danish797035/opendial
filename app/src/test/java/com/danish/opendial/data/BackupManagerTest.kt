package com.danish.opendial.data

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupManagerTest {

    @Test
    fun buildAndParseBackupRoundTrip() {
        val exportedAt = 1_700_000_000_000L
        val favourites = listOf(
            Favourite(1L, "Amit", "+91 98765 43210"),
            Favourite(2L, "Neha", "12345")
        )
        val speedDial = mapOf(2 to "+91 98765 43210", 9 to "12345")
        val notes = listOf(
            Note(
                id = 5L,
                number = "+91 98765 43210",
                name = "Amit",
                text = "call back",
                createdAt = 111L,
                reminderAt = 222L
            )
        )
        val deleted = listOf(
            RecentlyDeletedRepository.DeletedCall(
                id = 7L,
                number = "12345",
                cachedName = null,
                date = 1000L,
                durationSec = 30L,
                type = 1,
                deletedAt = 2000L
            )
        )
        val uiPrefs = UiPrefs(
            blackTheme = true,
            dialPadTone = false,
            showOperator = true,
            swipeToCall = false,
            flashAlerts = true,
            flipToSilence = true,
            contactImageBackground = true,
            disableProximity = true,
            callbackSimCheck = true,
            accentColor = "mint"
        )
        val customization = JSONObject().put(
            "settings",
            JSONObject().put("dialPadVerticalPosition", 80).put("dialPadFont", "mono")
        )

        val json = BackupManager.buildBackupJson(
            favourites = favourites,
            speedDial = speedDial,
            notes = notes,
            backgroundType = BackgroundType.GRADIENT,
            gradientWallpaperId = "aurora",
            backgroundImageBase64 = null,
            customization = customization,
            uiPrefs = uiPrefs,
            deleted = deleted,
            themeMode = "dark",
            exportedAt = exportedAt
        )

        assertEquals("OpenDial", json.getString("app"))
        assertEquals(2, json.getInt("schema"))
        assertEquals(exportedAt, json.getLong("exportedAt"))
        assertEquals("gradient", json.getJSONObject("background").getString("type"))
        assertEquals("aurora", json.getJSONObject("background").getString("wallpaperId"))
        assertTrue(!json.getJSONObject("background").has("imageBase64"))
        assertEquals("dark", json.getString("themeMode"))

        val parsed = BackupManager.parseBackup(json.toString(2), now = 5_000L)
        assertEquals(favourites, parsed.favourites)
        assertEquals(speedDial, parsed.speedDial)
        // Restored notes get fresh database ids (replaceAll inserts them again).
        assertEquals(notes.map { it.copy(id = 0L) }, parsed.notes)
        assertEquals("dark", parsed.themeMode)
        assertEquals("aurora", parsed.gradientWallpaperId)
        assertNull(parsed.backgroundImageBase64)
        assertEquals(deleted.map { it.copy(id = 0L) }, parsed.deleted)
        assertEquals(uiPrefs, parsed.uiPrefs)
        assertEquals(
            80,
            parsed.customization?.getJSONObject("settings")?.getInt("dialPadVerticalPosition")
        )
        assertEquals("mono", parsed.customization?.getJSONObject("settings")?.getString("dialPadFont"))
    }

    @Test
    fun parseBackupClampsFutureDeletedTimestampsAndPreservesTabsAndDedupsFavourites() {
        val json = JSONObject()
            .put("app", "OpenDial")
            .put("schema", 2)
            .put(
                "favourites",
                JSONArray()
                    .put(JSONObject().put("contactId", 1).put("name", "Amit").put("number", "+91 98765 43210"))
                    .put(JSONObject().put("contactId", 1).put("name", "Amit Dup").put("number", "9876543210"))
                    .put(JSONObject().put("contactId", 2).put("name", JSONObject.NULL).put("number", JSONObject.NULL))
            )
            .put("speedDial", JSONObject().put("2", "9876543210"))
            .put(
                "uiPrefs",
                JSONObject()
                    .put("tabOrder", "RECENTS,CONTACTS,FAVOURITES,NOTES")
                    .put("hiddenTabs", "NOTES")
                    .put("defaultTab", "CONTACTS")
            )
            .put(
                "recentlyDeleted",
                JSONArray().put(
                    JSONObject()
                        .put("number", "12345")
                        .put("date", 9_999_999L)
                        .put("deletedAt", 9_999_999L)
                        .put("type", 99)
                )
            )
        val parsed = BackupManager.parseBackup(json.toString(), now = 1_000L)
        assertEquals(1, parsed.favourites.size)
        assertEquals(mapOf(2 to "9876543210"), parsed.speedDial)
        assertEquals("CONTACTS", parsed.uiPrefs?.defaultTab)
        assertEquals("NOTES", parsed.uiPrefs?.hiddenTabs)
        assertEquals(1_000L, parsed.deleted.single().date)
        assertEquals(1_000L, parsed.deleted.single().deletedAt)
        assertEquals(0, parsed.deleted.single().type)
    }

    @Test
    fun buildBackupJsonOmitsUnusedBackgroundPayloads() {
        val json = BackupManager.buildBackupJson(
            favourites = emptyList(),
            speedDial = emptyMap(),
            notes = emptyList(),
            backgroundType = BackgroundType.NONE,
            gradientWallpaperId = "ignored",
            backgroundImageBase64 = "aWdub3JlZA==",
            customization = JSONObject(),
            uiPrefs = UiPrefs(),
            deleted = emptyList(),
            themeMode = "system",
            exportedAt = 1L
        )
        val background = json.getJSONObject("background")
        assertEquals("none", background.getString("type"))
        assertEquals(1, background.length())

        val imageWithoutBytes = BackupManager.buildBackupJson(
            favourites = emptyList(),
            speedDial = emptyMap(),
            notes = emptyList(),
            backgroundType = BackgroundType.IMAGE,
            gradientWallpaperId = null,
            backgroundImageBase64 = null,
            customization = JSONObject(),
            uiPrefs = UiPrefs(),
            deleted = emptyList(),
            themeMode = "system",
            exportedAt = 1L
        )
        assertEquals("image", imageWithoutBytes.getJSONObject("background").getString("type"))
        assertTrue(!imageWithoutBytes.getJSONObject("background").has("imageBase64"))
    }

    @Test
    fun parseBackupTrimsAndFiltersBackupSections() {
        val root = JSONObject()
            .put("app", "OpenDial")
            .put("schema", 2)
            .put(
                "favourites",
                JSONArray()
                    .put(
                        JSONObject()
                            .put("number", " 111 ")
                            .put("name", "  ")
                            .put("contactId", 4)
                    )
                    .put(JSONObject().put("number", "   "))
                    .put("not-an-object")
            )
            .put(
                "notes",
                JSONArray()
                    .put(
                        JSONObject()
                            .put("text", "  remember  ")
                            .put("number", " 111 ")
                            .put("name", " X ")
                            .put("createdAt", 55L)
                    )
                    .put(JSONObject().put("text", "   "))
            )
            .put(
                "speedDial",
                JSONObject()
                    .put("2", "111")
                    .put("3", "222")
                    .put("4", " 111 ")
                    .put("1", "111")
                    .put("10", "111")
            )

        val parsed = BackupManager.parseBackup(root.toString(), now = 777L)
        assertEquals(listOf(Favourite(4L, "111", "111")), parsed.favourites)
        assertEquals(mapOf(2 to "111", 4 to "111"), parsed.speedDial)
        assertEquals(1, parsed.notes.size)
        val note = parsed.notes.single()
        assertEquals(0L, note.id)
        assertEquals("111", note.number)
        assertEquals("X", note.name)
        assertEquals("remember", note.text)
        assertEquals(55L, note.createdAt)
        assertEquals(0L, note.reminderAt)
    }

    @Test
    fun parseBackupAcceptsSchemaV1AndFillsDefaults() {
        val parsed = BackupManager.parseBackup(
            """{"app":"OpenDial","schema":1}""",
            now = 1234L
        )
        assertTrue(parsed.favourites.isEmpty())
        assertTrue(parsed.speedDial.isEmpty())
        assertTrue(parsed.notes.isEmpty())
        assertTrue(parsed.deleted.isEmpty())
        assertEquals("system", parsed.themeMode)
        assertNull(parsed.gradientWallpaperId)
        assertNull(parsed.backgroundImageBase64)
        assertNull(parsed.customization)
        assertNull(parsed.uiPrefs)
    }

    @Test
    fun parseBackupRejectsUnsupportedSchema() {
        val schema3 = assertThrows(IllegalStateException::class.java) {
            BackupManager.parseBackup("""{"app":"OpenDial","schema":3}""")
        }
        assertEquals("Unsupported backup schema version", schema3.message)

        val missing = assertThrows(IllegalStateException::class.java) {
            BackupManager.parseBackup("""{"app":"OpenDial"}""")
        }
        assertEquals("Unsupported backup schema version", missing.message)
    }

    @Test
    fun parseBackupRejectsWrongAppAndMalformedJson() {
        val wrongApp = assertThrows(IllegalStateException::class.java) {
            BackupManager.parseBackup("""{"app":"OtherApp","schema":2}""")
        }
        assertEquals("This is not an OpenDial backup file", wrongApp.message)

        assertThrows(JSONException::class.java) {
            BackupManager.parseBackup("{not valid json")
        }
    }

    @Test
    fun parseBackupReadsBackgroundVariants() {
        val gradient = BackupManager.parseBackup(
            """{"app":"OpenDial","schema":2,"background":{"type":"gradient","wallpaperId":"  waves  "}}"""
        )
        assertEquals("waves", gradient.gradientWallpaperId)
        assertNull(gradient.backgroundImageBase64)

        val image = BackupManager.parseBackup(
            """{"app":"OpenDial","schema":2,"background":{"type":"image","imageBase64":"aGVsbG8="}}"""
        )
        assertNull(image.gradientWallpaperId)
        assertEquals("aGVsbG8=", image.backgroundImageBase64)

        val emptyGradient = BackupManager.parseBackup(
            """{"app":"OpenDial","schema":2,"background":{"type":"gradient","wallpaperId":"   "}}"""
        )
        assertNull(emptyGradient.gradientWallpaperId)

        val video = BackupManager.parseBackup(
            """{"app":"OpenDial","schema":2,"background":{"type":"video","imageBase64":"aGVsbG8="}}"""
        )
        assertNull(video.gradientWallpaperId)
        assertNull(video.backgroundImageBase64)
    }

    @Test
    fun parseBackupThemeFallsBackToSystemForUnknownValue() {
        assertEquals(
            "system",
            BackupManager.parseBackup(
                """{"app":"OpenDial","schema":2,"themeMode":"sepia"}"""
            ).themeMode
        )
        assertEquals(
            "light",
            BackupManager.parseBackup(
                """{"app":"OpenDial","schema":2,"themeMode":"light"}"""
            ).themeMode
        )
        assertEquals(
            "dark",
            BackupManager.parseBackup(
                """{"app":"OpenDial","schema":2,"themeMode":"dark"}"""
            ).themeMode
        )
    }

    @Test
    fun parseBackupUiPrefsUsesDefaultsForMissingFields() {
        val partial = BackupManager.parseBackup(
            """{"app":"OpenDial","schema":2,"uiPrefs":{"blackTheme":true,"accentColor":"   "}}"""
        )
        assertEquals(UiPrefs(blackTheme = true, accentColor = "blue"), partial.uiPrefs)

        val custom = BackupManager.parseBackup(
            """{"app":"OpenDial","schema":2,"uiPrefs":{"blackTheme":true,"accentColor":"rose",
               "dialPadTone":false,"showOperator":true,"swipeToCall":false,"flashAlerts":true,
               "flipToSilence":true,"contactImageBackground":true,"disableProximity":true,
               "callbackSimCheck":true,"dynamicColor":true,"uiDensity":"compact",
               "listCardStyle":"glass","uiFontScale":"large","uiCornerStyle":"pill",
               "bottomBarStyle":"standard","vibrateOnConnect":false,"vibrateOnDisconnect":true,
               "callLimitMinutes":15,"raiseToEarAnswer":true,"lockPrivateSections":true}}"""
        )
        assertEquals(
            UiPrefs(
                blackTheme = true,
                dialPadTone = false,
                showOperator = true,
                swipeToCall = false,
                flashAlerts = true,
                flipToSilence = true,
                contactImageBackground = true,
                disableProximity = true,
                callbackSimCheck = true,
                accentColor = "rose",
                dynamicColor = true,
                uiDensity = "compact",
                listCardStyle = "glass",
                uiFontScale = "large",
                uiCornerStyle = "pill",
                bottomBarStyle = "standard",
                vibrateOnConnect = false,
                vibrateOnDisconnect = true,
                callLimitMinutes = 15,
                raiseToEarAnswer = true,
                lockPrivateSections = true
            ),
            custom.uiPrefs
        )
    }

    @Test
    fun readBoundedUtf8RejectsOversizedStreamsBeforeOom() {
        val ok = BackupManager.readBoundedUtf8("hello".byteInputStream(Charsets.UTF_8), 5)
        assertEquals("hello", ok)
        val thrown = try {
            BackupManager.readBoundedUtf8("hello!".byteInputStream(Charsets.UTF_8), 5)
            false
        } catch (e: IllegalStateException) {
            e.message?.contains("too large") == true
        }
        assertTrue(thrown)
    }

    @Test
    fun parseBackupTrimsAndDefaultsRecentlyDeleted() {
        val root = JSONObject()
            .put("app", "OpenDial")
            .put("schema", 2)
            .put(
                "recentlyDeleted",
                JSONArray()
                    .put(
                        JSONObject()
                            .put("number", " 555 ")
                            .put("cachedName", JSONObject.NULL)
                            .put("date", 10L)
                            .put("duration", 20L)
                            .put("type", 2)
                            .put("deletedAt", 30L)
                    )
                    .put(JSONObject().put("number", "666"))
                    .put("ignored")
            )
        val parsed = BackupManager.parseBackup(root.toString(), now = 9999L)
        assertEquals(
            listOf(
                RecentlyDeletedRepository.DeletedCall(
                    id = 0L,
                    number = "555",
                    cachedName = null,
                    date = 10L,
                    durationSec = 20L,
                    type = 2,
                    deletedAt = 30L
                ),
                RecentlyDeletedRepository.DeletedCall(
                    id = 0L,
                    number = "666",
                    cachedName = null,
                    date = 0L,
                    durationSec = 0L,
                    type = 0,
                    deletedAt = 9999L
                )
            ),
            parsed.deleted
        )
    }

    @Test
    fun parseBackupCapsFavouritesAtLimit() {
        val array = JSONArray()
        for (i in 0 until 2_005) {
            array.put(JSONObject().put("number", "9$i"))
        }
        val root = JSONObject()
            .put("app", "OpenDial")
            .put("schema", 2)
            .put("favourites", array)
        val parsed = BackupManager.parseBackup(root.toString())
        assertEquals(2_000, parsed.favourites.size)
        assertEquals("90", parsed.favourites.first().number)
        assertEquals("91999", parsed.favourites.last().number)
    }
}
