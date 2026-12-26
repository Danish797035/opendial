package com.danish.opendial.data

import android.content.Context
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object BackupManager {

    private const val SCHEMA_VERSION = 2
    private const val MAX_BACKUP_CHARS = 40_000_000
    private const val MAX_FAVOURITES = 2_000
    private const val MAX_NOTES = 5_000
    private const val MAX_DELETED = 5_000

    data class ImportSummary(
        val favourites: Int,
        val notes: Int,
        val speedDial: Int,
        val hasBackground: Boolean,
        val customProfiles: Int = 0,
        val customContacts: Int = 0,
        val deletedCalls: Int = 0
    )

    suspend fun export(context: Context, uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val app = context.applicationContext
            val prefs = PrefsStore(app)
            val notesRepo = NotesRepository.get(app)
            val customStore = CustomizationStore(app)
            val deletedRepo = RecentlyDeletedRepository.get(app)

            val root = JSONObject()
                .put("app", "OpenDial")
                .put("schema", SCHEMA_VERSION)
                .put("exportedAt", System.currentTimeMillis())
                .put("themeMode", prefs.themeMode)

            val favouritesArray = JSONArray()
            prefs.getFavourites().forEach { fav ->
                favouritesArray.put(
                    JSONObject()
                        .put("contactId", fav.contactId)
                        .put("name", fav.name)
                        .put("number", fav.number)
                )
            }
            root.put("favourites", favouritesArray)

            val speedDialObject = JSONObject()
            prefs.getSpeedDialNumbers().forEach { (key, number) ->
                speedDialObject.put(key.toString(), number)
            }
            root.put("speedDial", speedDialObject)

            val notesArray = JSONArray()
            notesRepo.getAll().forEach { note ->
                notesArray.put(
                    JSONObject()
                        .put("number", note.number)
                        .put("name", note.name)
                        .put("text", note.text)
                        .put("createdAt", note.createdAt)
                        .put("reminderAt", note.reminderAt)
                )
            }
            root.put("notes", notesArray)

            val backgroundObject = JSONObject()
            val background = prefs.getBackground()
            backgroundObject.put("type", background.type.name.lowercase())
            if (background.type == BackgroundType.GRADIENT && background.path != null) {
                backgroundObject.put("wallpaperId", background.path)
            }
            if (background.type == BackgroundType.IMAGE && background.path != null) {
                val imageFile = File(background.path)
                if (imageFile.exists() && imageFile.isFile &&
                    imageFile.length() in 1..BackgroundManager.MAX_BACKUP_IMAGE_BYTES
                ) {
                    backgroundObject.put(
                        "imageBase64",
                        Base64.encodeToString(imageFile.readBytes(), Base64.NO_WRAP)
                    )
                }
            }
            root.put("background", backgroundObject)
            root.put("customization", customStore.exportJson())
            val ui = prefs.getUiPrefs()
            root.put(
                "uiPrefs",
                JSONObject()
                    .put("blackTheme", ui.blackTheme)
                    .put("accentColor", ui.accentColor)
                    .put("dialPadTone", ui.dialPadTone)
                    .put("showOperator", ui.showOperator)
                    .put("swipeToCall", ui.swipeToCall)
                    .put("flashAlerts", ui.flashAlerts)
                    .put("flipToSilence", ui.flipToSilence)
                    .put("contactImageBackground", ui.contactImageBackground)
                    .put("disableProximity", ui.disableProximity)
                    .put("callbackSimCheck", ui.callbackSimCheck)
                    .put("dialCountry", ui.dialCountry)
            )

            val deletedArray = JSONArray()
            deletedRepo.getAll().take(MAX_DELETED).forEach { d ->
                deletedArray.put(
                    JSONObject()
                        .put("number", d.number)
                        .put("cachedName", d.cachedName ?: JSONObject.NULL)
                        .put("date", d.date)
                        .put("duration", d.durationSec)
                        .put("type", d.type)
                        .put("deletedAt", d.deletedAt)
                )
            }
            root.put("recentlyDeleted", deletedArray)

            val output = app.contentResolver.openOutputStream(uri, "wt")
                ?: error("Could not open the backup destination")
            output.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(root.toString(2))
            }
        }
    }

    suspend fun import(context: Context, uri: Uri): Result<ImportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val app = context.applicationContext
            val text = app.contentResolver.openInputStream(uri)
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                ?: error("Could not read the backup file")
            if (text.length > MAX_BACKUP_CHARS) error("Backup file is too large")
            val root = JSONObject(text)
            if (root.optString("app") != "OpenDial") error("This is not an OpenDial backup file")
            val schema = root.optInt("schema", -1)
            if (schema != 1 && schema != SCHEMA_VERSION) error("Unsupported backup schema version")

            // Parse and validate everything before changing local data.
            val favourites = mutableListOf<Favourite>()
            val favouritesArray = root.optJSONArray("favourites") ?: JSONArray()
            for (i in 0 until minOf(favouritesArray.length(), MAX_FAVOURITES)) {
                val o = favouritesArray.optJSONObject(i) ?: continue
                val number = o.optString("number").trim()
                if (number.isEmpty()) continue
                val name = o.optString("name").trim().ifEmpty { number }
                favourites.add(Favourite(o.optLong("contactId", -1L), name, number))
            }
            val favouriteNumbers = favourites.map { it.number }.toSet()

            val speedDial = mutableMapOf<Int, String>()
            val speedObject = root.optJSONObject("speedDial") ?: JSONObject()
            for (key in 2..9) {
                val number = speedObject.optString(key.toString()).trim()
                if (number.isNotEmpty() && number in favouriteNumbers) speedDial[key] = number
            }

            val notes = mutableListOf<Note>()
            val notesArray = root.optJSONArray("notes") ?: JSONArray()
            for (i in 0 until minOf(notesArray.length(), MAX_NOTES)) {
                val o = notesArray.optJSONObject(i) ?: continue
                val body = o.optString("text").trim()
                if (body.isEmpty()) continue
                notes.add(
                    Note(
                        id = 0L,
                        number = o.optString("number").trim(),
                        name = o.optString("name").trim(),
                        text = body,
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        reminderAt = o.optLong("reminderAt", 0L)
                    )
                )
            }

            val theme = root.optString("themeMode", "system").let {
                if (it == "light" || it == "dark" || it == "system") it else "system"
            }

            var imageBytes: ByteArray? = null
            var restoreBackground = false
            var gradientWallpaperId: String? = null
            val backgroundObject = root.optJSONObject("background")
            if (backgroundObject != null && backgroundObject.optString("type") == "gradient") {
                gradientWallpaperId = backgroundObject.optString("wallpaperId").trim().takeIf { it.isNotEmpty() }
            }
            if (backgroundObject != null && backgroundObject.optString("type") == "image") {
                val encoded = backgroundObject.optString("imageBase64")
                if (encoded.isNotEmpty()) {
                    val decoded = Base64.decode(encoded, Base64.DEFAULT)
                    if (decoded.size > BackgroundManager.MAX_BACKUP_IMAGE_BYTES) {
                        error("Backup background image is too large")
                    }
                    if (decoded.isNotEmpty()) {
                        imageBytes = decoded
                        restoreBackground = true
                    }
                }
            }

            val deleted = mutableListOf<RecentlyDeletedRepository.DeletedCall>()
            val deletedArray = root.optJSONArray("recentlyDeleted") ?: JSONArray()
            for (i in 0 until minOf(deletedArray.length(), MAX_DELETED)) {
                val o = deletedArray.optJSONObject(i) ?: continue
                deleted.add(
                    RecentlyDeletedRepository.DeletedCall(
                        id = 0L,
                        number = o.optString("number").trim(),
                        cachedName = if (o.isNull("cachedName")) null else o.optString("cachedName").trim(),
                        date = o.optLong("date", 0L),
                        durationSec = o.optLong("duration", 0L),
                        type = o.optInt("type", 0),
                        deletedAt = o.optLong("deletedAt", System.currentTimeMillis())
                    )
                )
            }
            val customization = root.optJSONObject("customization")
            val uiObject = root.optJSONObject("uiPrefs")
            val importedUi = uiObject?.let { o ->
                val defaults = UiPrefs()
                UiPrefs(
                    blackTheme = o.optBoolean("blackTheme", defaults.blackTheme),
                    dialPadTone = o.optBoolean("dialPadTone", defaults.dialPadTone),
                    showOperator = o.optBoolean("showOperator", defaults.showOperator),
                    swipeToCall = o.optBoolean("swipeToCall", defaults.swipeToCall),
                    flashAlerts = o.optBoolean("flashAlerts", defaults.flashAlerts),
                    flipToSilence = o.optBoolean("flipToSilence", defaults.flipToSilence),
                    contactImageBackground = o.optBoolean("contactImageBackground", defaults.contactImageBackground),
                    disableProximity = o.optBoolean("disableProximity", defaults.disableProximity),
                    callbackSimCheck = o.optBoolean("callbackSimCheck", defaults.callbackSimCheck),
                    accentColor = o.optString("accentColor", defaults.accentColor).ifBlank { defaults.accentColor },
                    dialCountry = o.optString("dialCountry", defaults.dialCountry).ifBlank { defaults.dialCountry }
                )
            }

            // Apply changes.
            val prefs = PrefsStore(app)
            prefs.saveFavourites(favourites)
            prefs.saveSpeedDialNumbers(speedDial)
            prefs.themeMode = theme
            if (importedUi != null) prefs.saveUiPrefs(importedUi)
            NotesRepository.get(app).replaceAll(notes)
            RecentlyDeletedRepository.get(app).replaceAll(deleted)
            if (customization != null) {
                try {
                    CustomizationStore(app).importJson(customization)
                } catch (_: Exception) {
                    // Ignore malformed optional customisation block; core restore still succeeds.
                }
            }

            val target = BackgroundManager.file(app)
            val temp = File(app.filesDir, "${target.name}.tmp")
            if (restoreBackground && imageBytes != null) {
                temp.writeBytes(imageBytes)
                if (target.exists()) target.delete()
                if (!temp.renameTo(target)) {
                    temp.delete()
                    error("Could not restore the background image")
                }
                prefs.saveBackground(BackgroundConfig(BackgroundType.IMAGE, target.absolutePath))
            } else {
                BackgroundManager.remove(app)
                if (gradientWallpaperId != null) {
                    prefs.saveBackground(BackgroundConfig(BackgroundType.GRADIENT, gradientWallpaperId))
                }
            }

            val customData = CustomizationStore(app).load()
            ImportSummary(
                favourites = favourites.size,
                notes = notes.size,
                speedDial = speedDial.size,
                hasBackground = restoreBackground || gradientWallpaperId != null,
                customProfiles = customData.profiles.size,
                customContacts = customData.contacts.size,
                deletedCalls = deleted.size
            )
        }
    }
}
