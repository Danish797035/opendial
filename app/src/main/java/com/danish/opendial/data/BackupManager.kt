package com.danish.opendial.data

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.danish.opendial.util.PhoneUtils
import com.danish.opendial.util.TabConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.OutputStream

object BackupManager {

    private const val SCHEMA_VERSION = 2
    private const val MAX_BACKUP_CHARS = 12_000_000
    private const val MAX_FAVOURITES = 2_000
    private const val MAX_NOTES = 5_000
    private const val MAX_DELETED = 5_000
    private const val MAX_NUMBER_LEN = 64
    private const val MAX_NAME_LEN = 120
    private const val MAX_NOTE_TEXT_LEN = 32_768
    private const val MAX_ACCENT_LEN = 40
    private val VALID_CALL_TYPES = setOf(0, 1, 2, 3, 4, 5, 6, 7)

    internal fun optCleanString(obj: JSONObject, key: String, fallback: String = ""): String =
        if (obj.isNull(key)) fallback else obj.optString(key, fallback)

    internal fun openOutputStreamWithFallback(context: Context, uri: Uri): OutputStream? {
        val resolver = context.applicationContext.contentResolver
        return try {
            resolver.openOutputStream(uri, "wt")
        } catch (_: IllegalArgumentException) {
            resolver.openOutputStream(uri, "w")
        } catch (_: UnsupportedOperationException) {
            resolver.openOutputStream(uri, "w")
        }
    }

    data class ImportSummary(
        val favourites: Int,
        val notes: Int,
        val speedDial: Int,
        val hasBackground: Boolean,
        val customProfiles: Int = 0,
        val customContacts: Int = 0,
        val deletedCalls: Int = 0
    )

    /**
     * Pure result of validating and parsing a backup JSON document.
     * Contains no Android types so it can be exercised by JVM unit tests;
     * the background image (when present) is still base64-encoded here and is
     * decoded by [import] before anything is applied.
     */
    internal data class ParsedBackup(
        val favourites: List<Favourite>,
        val speedDial: Map<Int, String>,
        val notes: List<Note>,
        val themeMode: String,
        val gradientWallpaperId: String?,
        val backgroundImageBase64: String?,
        val deleted: List<RecentlyDeletedRepository.DeletedCall>,
        val customization: JSONObject?,
        val uiPrefs: UiPrefs?,
        val backgroundType: BackgroundType = BackgroundType.NONE
    )

    /** Builds the complete backup document from already-loaded local data. */
    internal fun buildBackupJson(
        favourites: List<Favourite>,
        speedDial: Map<Int, String>,
        notes: List<Note>,
        backgroundType: BackgroundType,
        gradientWallpaperId: String?,
        backgroundImageBase64: String?,
        customization: JSONObject,
        uiPrefs: UiPrefs,
        deleted: List<RecentlyDeletedRepository.DeletedCall>,
        themeMode: String,
        exportedAt: Long = System.currentTimeMillis()
    ): JSONObject {
        val root = JSONObject()
            .put("app", "OpenDial")
            .put("schema", SCHEMA_VERSION)
            .put("exportedAt", exportedAt)
            .put("themeMode", themeMode)

        val favouritesArray = JSONArray()
        favourites.forEach { fav ->
            favouritesArray.put(
                JSONObject()
                    .put("contactId", fav.contactId)
                    .put("name", fav.name)
                    .put("number", fav.number)
            )
        }
        root.put("favourites", favouritesArray)

        val speedDialObject = JSONObject()
        speedDial.forEach { (key, number) ->
            speedDialObject.put(key.toString(), number)
        }
        root.put("speedDial", speedDialObject)

        val notesArray = JSONArray()
        notes.forEach { note ->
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
        backgroundObject.put("type", backgroundType.name.lowercase())
        if (backgroundType == BackgroundType.GRADIENT && gradientWallpaperId != null) {
            backgroundObject.put("wallpaperId", gradientWallpaperId)
        }
        if (backgroundType == BackgroundType.IMAGE && backgroundImageBase64 != null) {
            backgroundObject.put("imageBase64", backgroundImageBase64)
        }
        root.put("background", backgroundObject)
        root.put("customization", customization)
        root.put(
            "uiPrefs",
            JSONObject()
                .put("blackTheme", uiPrefs.blackTheme)
                .put("accentColor", uiPrefs.accentColor)
                .put("tabOrder", uiPrefs.tabOrder)
                .put("hiddenTabs", uiPrefs.hiddenTabs)
                .put("defaultTab", uiPrefs.defaultTab)
                .put("dialPadTone", uiPrefs.dialPadTone)
                .put("showOperator", uiPrefs.showOperator)
                .put("swipeToCall", uiPrefs.swipeToCall)
                .put("flashAlerts", uiPrefs.flashAlerts)
                .put("flipToSilence", uiPrefs.flipToSilence)
                .put("contactImageBackground", uiPrefs.contactImageBackground)
                .put("disableProximity", uiPrefs.disableProximity)
                .put("callbackSimCheck", uiPrefs.callbackSimCheck)
                .put("dynamicColor", uiPrefs.dynamicColor)
                .put("uiDensity", uiPrefs.uiDensity)
                .put("listCardStyle", uiPrefs.listCardStyle)
                .put("uiFontScale", uiPrefs.uiFontScale)
                .put("uiCornerStyle", uiPrefs.uiCornerStyle)
                .put("bottomBarStyle", uiPrefs.bottomBarStyle)
                .put("vibrateOnConnect", uiPrefs.vibrateOnConnect)
                .put("vibrateOnDisconnect", uiPrefs.vibrateOnDisconnect)
                .put("callLimitMinutes", uiPrefs.callLimitMinutes)
                .put("raiseToEarAnswer", uiPrefs.raiseToEarAnswer)
                .put("lockPrivateSections", uiPrefs.lockPrivateSections)
        )

        val deletedArray = JSONArray()
        deleted.take(MAX_DELETED).forEach { d ->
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

        return root
    }

    /**
     * Validates the backup envelope (app name, schema, size) and parses every
     * section into plain models without touching local data or Android APIs.
     * Throws [IllegalStateException] with a user-readable message on invalid input
     * (or [org.json.JSONException] when the text is not valid JSON).
     */
    internal fun parseBackup(
        text: String,
        now: Long = System.currentTimeMillis()
    ): ParsedBackup {
        if (text.length > MAX_BACKUP_CHARS) error("Backup file is too large")
        val root = JSONObject(text)
        if (optCleanString(root, "app") != "OpenDial") error("This is not an OpenDial backup file")
        val rawSchema = root.opt("schema")
        val schema = if (rawSchema is Int) rawSchema else -1
        if (schema != 1 && schema != SCHEMA_VERSION) error("Unsupported backup schema version")

        val safeNow = now.coerceAtLeast(0L)

        val favourites = mutableListOf<Favourite>()
        val seenFavKeys = HashSet<String>()
        val favouriteNormNumbers = HashSet<String>()
        val favouritesArray = root.optJSONArray("favourites") ?: JSONArray()
        for (i in 0 until minOf(favouritesArray.length(), MAX_FAVOURITES)) {
            val o = favouritesArray.optJSONObject(i) ?: continue
            val number = optCleanString(o, "number").trim().take(MAX_NUMBER_LEN)
            if (number.isEmpty()) continue
            val contactId = o.optLong("contactId", -1L)
            val normNum = PhoneUtils.normalize(number).ifEmpty { number }
            if (!seenFavKeys.add("$contactId:$normNum")) continue
            val name = optCleanString(o, "name").trim().take(MAX_NAME_LEN).ifEmpty { number }
            favourites.add(Favourite(contactId, name, number))
            favouriteNormNumbers.add(normNum)
        }

        val speedDial = mutableMapOf<Int, String>()
        val speedObject = root.optJSONObject("speedDial") ?: JSONObject()
        for (key in 2..9) {
            val number = optCleanString(speedObject, key.toString()).trim().take(MAX_NUMBER_LEN)
            val normNum = PhoneUtils.normalize(number).ifEmpty { number }
            if (number.isNotEmpty() && normNum in favouriteNormNumbers) speedDial[key] = number
        }

        val notes = mutableListOf<Note>()
        val notesArray = root.optJSONArray("notes") ?: JSONArray()
        for (i in 0 until minOf(notesArray.length(), MAX_NOTES)) {
            val o = notesArray.optJSONObject(i) ?: continue
            val body = optCleanString(o, "text").trim().take(MAX_NOTE_TEXT_LEN)
            if (body.isEmpty()) continue
            notes.add(
                Note(
                    id = 0L,
                    number = optCleanString(o, "number").trim().take(MAX_NUMBER_LEN),
                    name = optCleanString(o, "name").trim().take(MAX_NAME_LEN),
                    text = body,
                    createdAt = o.optLong("createdAt", safeNow).let { if (it < 0L) safeNow else it },
                    reminderAt = o.optLong("reminderAt", 0L).coerceAtLeast(0L)
                )
            )
        }

        val theme = optCleanString(root, "themeMode", "system").let {
            if (it == "light" || it == "dark" || it == "system") it else "system"
        }

        var backgroundType = BackgroundType.NONE
        var gradientWallpaperId: String? = null
        var backgroundImageBase64: String? = null
        val backgroundObject = root.optJSONObject("background")
        if (backgroundObject != null) {
            backgroundType = BackgroundType.fromKey(optCleanString(backgroundObject, "type", "none"))
            if (backgroundType == BackgroundType.GRADIENT) {
                gradientWallpaperId = optCleanString(backgroundObject, "wallpaperId")
                    .trim()
                    .take(120)
                    .takeIf { it.isNotEmpty() }
            }
            if (backgroundType == BackgroundType.IMAGE) {
                val encoded = optCleanString(backgroundObject, "imageBase64")
                if (encoded.isNotEmpty()) backgroundImageBase64 = encoded
            }
        }

        val deleted = mutableListOf<RecentlyDeletedRepository.DeletedCall>()
        val deletedArray = root.optJSONArray("recentlyDeleted") ?: JSONArray()
        for (i in 0 until minOf(deletedArray.length(), MAX_DELETED)) {
            val o = deletedArray.optJSONObject(i) ?: continue
            val number = optCleanString(o, "number").trim().take(MAX_NUMBER_LEN)
            if (number.isEmpty()) continue
            val rawType = o.optInt("type", 0)
            deleted.add(
                RecentlyDeletedRepository.DeletedCall(
                    id = 0L,
                    number = number,
                    cachedName = optCleanString(o, "cachedName")
                        .trim()
                        .take(MAX_NAME_LEN)
                        .takeIf { it.isNotEmpty() },
                    date = o.optLong("date", 0L).coerceIn(0L, safeNow),
                    durationSec = o.optLong("duration", 0L).coerceAtLeast(0L),
                    type = if (rawType in VALID_CALL_TYPES) rawType else 0,
                    deletedAt = o.optLong("deletedAt", safeNow).coerceIn(0L, safeNow)
                )
            )
        }

        val customization = root.optJSONObject("customization")
        val uiObject = root.optJSONObject("uiPrefs")
        val importedUi = uiObject?.let { o ->
            val defaults = UiPrefs()
            val rawOrder = optCleanString(o, "tabOrder", "")
            val rawHidden = optCleanString(o, "hiddenTabs", "")
            val rawDefault = optCleanString(o, "defaultTab", defaults.defaultTab)
            val tabCfg = TabConfig.normalize(
                TabConfig.decodeOrder(rawOrder),
                TabConfig.decodeHidden(rawHidden),
                rawDefault
            )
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
                accentColor = optCleanString(o, "accentColor", defaults.accentColor)
                    .trim()
                    .take(MAX_ACCENT_LEN)
                    .ifBlank { defaults.accentColor },
                tabOrder = if (rawOrder.isBlank()) defaults.tabOrder else TabConfig.encodeOrder(tabCfg.order),
                hiddenTabs = if (rawHidden.isBlank()) defaults.hiddenTabs else TabConfig.encodeHidden(tabCfg.hidden),
                defaultTab = tabCfg.effectiveDefaultTab,
                dynamicColor = o.optBoolean("dynamicColor", defaults.dynamicColor),
                uiDensity = com.danish.opendial.util.UiStyleConfig.normalizeDensity(
                    optCleanString(o, "uiDensity", defaults.uiDensity)
                ),
                listCardStyle = com.danish.opendial.util.UiStyleConfig.normalizeCardStyle(
                    optCleanString(o, "listCardStyle", defaults.listCardStyle)
                ),
                uiFontScale = com.danish.opendial.util.UiStyleConfig.normalizeFontScale(
                    optCleanString(o, "uiFontScale", defaults.uiFontScale)
                ),
                uiCornerStyle = com.danish.opendial.util.UiStyleConfig.normalizeCornerStyle(
                    optCleanString(o, "uiCornerStyle", defaults.uiCornerStyle)
                ),
                bottomBarStyle = com.danish.opendial.util.UiStyleConfig.normalizeBottomBar(
                    optCleanString(o, "bottomBarStyle", defaults.bottomBarStyle)
                ),
                vibrateOnConnect = o.optBoolean("vibrateOnConnect", defaults.vibrateOnConnect),
                vibrateOnDisconnect = o.optBoolean("vibrateOnDisconnect", defaults.vibrateOnDisconnect),
                callLimitMinutes = o.optInt("callLimitMinutes", defaults.callLimitMinutes)
                    .takeIf { it in setOf(0, 5, 10, 15, 30, 60) } ?: 0,
                raiseToEarAnswer = o.optBoolean("raiseToEarAnswer", defaults.raiseToEarAnswer),
                lockPrivateSections = o.optBoolean("lockPrivateSections", defaults.lockPrivateSections)
            )
        }

        return ParsedBackup(
            favourites = favourites,
            speedDial = speedDial,
            notes = notes,
            themeMode = theme,
            gradientWallpaperId = gradientWallpaperId,
            backgroundImageBase64 = backgroundImageBase64,
            deleted = deleted,
            customization = customization,
            uiPrefs = importedUi,
            backgroundType = backgroundType
        )
    }

    suspend fun export(context: Context, uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val app = context.applicationContext
            BackgroundManager.registerFilesDir(app)
            val prefs = PrefsStore(app)
            val notesRepo = NotesRepository.get(app)
            val customStore = CustomizationStore(app)
            val deletedRepo = RecentlyDeletedRepository.get(app)

            val background = prefs.getBackground()
            val gradientWallpaperId =
                if (background.type == BackgroundType.GRADIENT) background.path else null
            var backgroundImageBase64: String? = null
            if (background.type == BackgroundType.IMAGE && background.path != null) {
                val imageFile = File(background.path)
                if (imageFile.exists() && imageFile.isFile &&
                    BackgroundManager.isInsideFilesDir(app, imageFile.path) &&
                    imageFile.length() in 1..BackgroundManager.MAX_BACKUP_IMAGE_BYTES
                ) {
                    backgroundImageBase64 = Base64.encodeToString(imageFile.readBytes(), Base64.NO_WRAP)
                }
            }

            val root = buildBackupJson(
                favourites = prefs.getFavourites(),
                speedDial = prefs.getSpeedDialNumbers(),
                notes = notesRepo.getAll(),
                backgroundType = background.type,
                gradientWallpaperId = gradientWallpaperId,
                backgroundImageBase64 = backgroundImageBase64,
                customization = customStore.exportJson(),
                uiPrefs = prefs.getUiPrefs(),
                deleted = deletedRepo.getAll().take(MAX_DELETED),
                themeMode = prefs.themeMode
            )

            val serialized = root.toString(2)
            if (serialized.length > MAX_BACKUP_CHARS) {
                error("Backup is too large to export (max $MAX_BACKUP_CHARS characters)")
            }
            val output = openOutputStreamWithFallback(app, uri)
                ?: error("Could not open the backup destination")
            output.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(serialized)
            }
            Result.success(Unit)
        } catch (e: OutOfMemoryError) {
            Result.failure(IllegalStateException("Backup is too large to export", e))
        } catch (e: StackOverflowError) {
            Result.failure(IllegalStateException("Backup data is too deeply nested", e))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun import(context: Context, uri: Uri): Result<ImportSummary> = withContext(Dispatchers.IO) {
        try {
            val app = context.applicationContext
            BackgroundManager.registerFilesDir(app)
            val text = app.contentResolver.openInputStream(uri)?.use { stream ->
                readBoundedUtf8(stream, MAX_BACKUP_CHARS)
            } ?: error("Could not read the backup file")
            val parsed = parseBackup(text)

            var imageBytes: ByteArray? = null
            var restoreBackground = false
            if (parsed.backgroundImageBase64 != null) {
                val maxEncodedLen = ((BackgroundManager.MAX_BACKUP_IMAGE_BYTES * 4L) / 3L) + 1024L
                if (parsed.backgroundImageBase64.length > maxEncodedLen) {
                    error("Backup background image is too large")
                }
                val decoded = Base64.decode(parsed.backgroundImageBase64, Base64.DEFAULT)
                if (decoded.size > BackgroundManager.MAX_BACKUP_IMAGE_BYTES) {
                    error("Backup background image is too large")
                }
                if (decoded.isNotEmpty()) {
                    require(BackgroundManager.isValidImageBytes(decoded)) {
                        "Backup background image is invalid or corrupted"
                    }
                    imageBytes = decoded
                    restoreBackground = true
                }
            }

            // Pre-validate customization BEFORE mutating any store so invalid blocks never leave partial state.
            val customStore = CustomizationStore(app)
            val preparedCustom = parsed.customization?.let { customStore.prepareImport(it) }

            // Apply changes.
            val prefs = PrefsStore(app)
            prefs.saveFavourites(parsed.favourites)
            prefs.saveSpeedDialNumbers(parsed.speedDial)
            prefs.themeMode = parsed.themeMode
            if (parsed.uiPrefs != null) prefs.saveUiPrefs(parsed.uiPrefs)
            // NotesRepository.replaceAll cancels existing NoteReminders alarms before replacing rows.
            NotesRepository.get(app).replaceAll(parsed.notes)
            RecentlyDeletedRepository.get(app).replaceAll(parsed.deleted)
            if (preparedCustom != null) {
                customStore.save(preparedCustom)
            }

            val target = BackgroundManager.file(app)
            when {
                restoreBackground && imageBytes != null -> {
                    BackgroundManager.writeBytesAtomic(app, target, imageBytes)
                    prefs.saveBackground(BackgroundConfig(BackgroundType.IMAGE, target.absolutePath))
                }
                parsed.backgroundType == BackgroundType.GRADIENT && parsed.gradientWallpaperId != null -> {
                    BackgroundManager.remove(app)
                    prefs.saveBackground(BackgroundConfig(BackgroundType.GRADIENT, parsed.gradientWallpaperId))
                }
                parsed.backgroundType == BackgroundType.NONE -> {
                    BackgroundManager.remove(app)
                }
                // Keep existing background untouched when backup specifies IMAGE without payload or VIDEO.
            }

            val customData = preparedCustom ?: customStore.load()
            Result.success(
                ImportSummary(
                    favourites = parsed.favourites.size,
                    notes = parsed.notes.size,
                    speedDial = parsed.speedDial.size,
                    hasBackground = restoreBackground ||
                        (parsed.backgroundType == BackgroundType.GRADIENT && parsed.gradientWallpaperId != null),
                    customProfiles = customData.profiles.size,
                    customContacts = customData.contacts.size,
                    deletedCalls = parsed.deleted.size
                )
            )
        } catch (e: OutOfMemoryError) {
            Result.failure(IllegalStateException("Backup file is too large to import", e))
        } catch (e: StackOverflowError) {
            Result.failure(IllegalStateException("Backup file is too deeply nested", e))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    internal fun readBoundedUtf8(stream: java.io.InputStream, maxChars: Int): String {
        val reader = stream.bufferedReader(Charsets.UTF_8)
        val out = StringBuilder()
        val buf = CharArray(8192)
        while (true) {
            val n = reader.read(buf)
            if (n < 0) break
            if (n == 0) continue
            if (out.length + n > maxChars) error("Backup file is too large")
            out.append(buf, 0, n)
        }
        return out.toString()
    }
}
