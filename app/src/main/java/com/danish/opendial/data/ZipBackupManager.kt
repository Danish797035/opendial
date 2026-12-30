package com.danish.opendial.data

import android.content.Context
import android.net.Uri
import android.provider.CallLog
import com.danish.opendial.util.ZipBackupSafety
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Full offline ZIP backup/restore (settings + JSON data + optional call logs + optional media).
 * Hardened with strict path-traversal, entry-count, and size limits (ZipBackupSafety).
 */
object ZipBackupManager {

    data class ZipSummary(
        val importedJson: Boolean,
        val restoredCallLogs: Int,
        val restoredMediaFiles: Int
    )

    fun exportZip(
        context: Context,
        destination: Uri,
        includeCallLogs: Boolean,
        includeMedia: Boolean
    ): Result<Unit> = runCatching {
        val prefs = PrefsStore(context)
        val notesRepo = NotesRepository.get(context)
        val deletedRepo = RecentlyDeletedRepository.get(context)
        val customStore = CustomizationStore(context)

        val bg = prefs.getBackground()
        val backupJson = BackupManager.buildBackupJson(
            favourites = prefs.getFavourites(),
            speedDial = prefs.getSpeedDialNumbers(),
            notes = notesRepo.getAll(),
            backgroundType = bg.type,
            gradientWallpaperId = if (bg.type == BackgroundType.GRADIENT) bg.path else null,
            backgroundImageBase64 = null,
            customization = customStore.exportJson(),
            uiPrefs = prefs.getUiPrefs(),
            deleted = deletedRepo.getAll(),
            themeMode = prefs.themeMode
        )

        context.contentResolver.openOutputStream(destination)?.use { rawOut ->
            ZipOutputStream(rawOut).use { zip ->
                zip.putNextEntry(ZipEntry("backup.json"))
                zip.write(backupJson.toString(2).toByteArray(Charsets.UTF_8))
                zip.closeEntry()

                if (includeCallLogs) {
                    val logs = CallLogRepository.loadCallLog(context)
                    val arr = JSONArray()
                    logs.take(5_000).forEach { c ->
                        arr.put(
                            JSONObject()
                                .put("number", c.number)
                                .put("cachedName", c.cachedName ?: JSONObject.NULL)
                                .put("date", c.date)
                                .put("durationSec", c.durationSec)
                                .put("type", c.type)
                        )
                    }
                    zip.putNextEntry(ZipEntry("call_logs.json"))
                    zip.write(arr.toString().toByteArray(Charsets.UTF_8))
                    zip.closeEntry()
                }

                if (includeMedia) {
                    var totalBytes = 0L
                    val mediaDir = File(context.filesDir, "custom_media")
                    val customFiles = mediaDir.listFiles()?.filter { it.isFile }?.take(60).orEmpty()
                    val rootFiles = context.filesDir.listFiles()?.filter { f ->
                        f.isFile && (f.name == "call_background" ||
                            f.name.endsWith(".bin") ||
                            f.name.contains("_bg_") ||
                            f.name.contains("_ringtone_"))
                    }?.take(60).orEmpty()

                    for (file in customFiles) {
                        val size = file.length()
                        if (size <= 0L || size > ZipBackupSafety.MAX_MEDIA_FILE_BYTES) continue
                        if (totalBytes + size > ZipBackupSafety.MAX_TOTAL_BYTES) break
                        val name = ZipBackupSafety.safeMediaBasename(file.name)
                        zip.putNextEntry(ZipEntry("media/$name"))
                        file.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                        totalBytes += size
                    }
                    for (file in rootFiles) {
                        val size = file.length()
                        if (size <= 0L || size > ZipBackupSafety.MAX_MEDIA_FILE_BYTES) continue
                        if (totalBytes + size > ZipBackupSafety.MAX_TOTAL_BYTES) break
                        val name = ZipBackupSafety.safeMediaBasename(file.name)
                        zip.putNextEntry(ZipEntry("media/root__$name"))
                        file.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                        totalBytes += size
                    }
                }
            }
        } ?: error("Could not open backup destination")
    }

    fun importZip(
        context: Context,
        source: Uri,
        restoreCallLogs: Boolean
    ): Result<ZipSummary> = runCatching {
        var jsonText: String? = null
        var callLogsText: String? = null
        var mediaCount = 0
        var totalBytes = 0L
        var entryCount = 0

        val outMediaDir = File(context.filesDir, "custom_media").apply { mkdirs() }

        context.contentResolver.openInputStream(source)?.use { rawIn ->
            ZipInputStream(BufferedInputStream(rawIn)).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    entryCount++
                    require(entryCount <= ZipBackupSafety.MAX_ENTRIES) { "Backup ZIP has too many files" }
                    if (entry.isDirectory) {
                        zip.closeEntry()
                        continue
                    }
                    val entryName = entry.name
                    if (!ZipBackupSafety.isSafeEntryName(entryName)) {
                        zip.closeEntry()
                        error("Blocked unsafe ZIP entry: $entryName")
                    }
                    val maxEntryBytes = if (entryName.endsWith(".json")) {
                        ZipBackupSafety.MAX_JSON_BYTES
                    } else {
                        ZipBackupSafety.MAX_MEDIA_FILE_BYTES
                    }
                    val bytes = readBounded(zip, maxEntryBytes)
                    totalBytes += bytes.size
                    require(totalBytes <= ZipBackupSafety.MAX_TOTAL_BYTES) { "Backup ZIP exceeds max allowed size" }
                    when {
                        entryName == "backup.json" -> jsonText = String(bytes, Charsets.UTF_8)
                        entryName == "call_logs.json" -> callLogsText = String(bytes, Charsets.UTF_8)
                        entryName.startsWith("media/") -> {
                            val rawBase = entryName.removePrefix("media/")
                            if (rawBase.startsWith("root__")) {
                                val fileName = ZipBackupSafety.safeMediaBasename(rawBase.removePrefix("root__"))
                                File(context.filesDir, fileName).writeBytes(bytes)
                            } else {
                                val fileName = ZipBackupSafety.safeMediaBasename(rawBase)
                                File(outMediaDir, fileName).writeBytes(bytes)
                            }
                            mediaCount++
                        }
                    }
                    zip.closeEntry()
                }
            }
        } ?: error("Could not open backup ZIP")

        val body = jsonText ?: error("ZIP archive missing backup.json")
        val rawRoot = JSONObject(body)
        val restoredBgType = BackgroundType.fromKey(rawRoot.optJSONObject("background")?.optString("type"))
        val parsed = BackupManager.parseBackup(body)
        val prefs = PrefsStore(context)
        prefs.saveFavourites(parsed.favourites)
        prefs.saveSpeedDialNumbers(parsed.speedDial)
        prefs.themeMode = parsed.themeMode
        parsed.uiPrefs?.let { prefs.saveUiPrefs(it) }
        val remappedCustom = parsed.customization?.let { remapMediaPaths(context, it) }
        remappedCustom?.let { CustomizationStore(context).importJson(it) }
        val restoredDefaultBg = File(context.filesDir, "call_background")
        if (restoredDefaultBg.exists() && restoredBgType != BackgroundType.NONE && restoredBgType != BackgroundType.GRADIENT) {
            prefs.saveBackground(BackgroundConfig(restoredBgType, restoredDefaultBg.absolutePath))
        }

        val notesRepo = NotesRepository.get(context)
        notesRepo.replaceAll(parsed.notes)

        var restoredLogs = 0
        if (restoreCallLogs && !callLogsText.isNullOrBlank()) {
            val arr = JSONArray(callLogsText)
            val limit = minOf(arr.length(), 2_000)
            for (i in 0 until limit) {
                val o = arr.optJSONObject(i) ?: continue
                val number = o.optString("number").trim()
                val date = o.optLong("date", 0L)
                if (number.isEmpty() || date <= 0L) continue
                val deleted = RecentlyDeletedRepository.DeletedCall(
                    id = 0L,
                    number = number,
                    cachedName = o.optString("cachedName").takeIf { it.isNotBlank() && it != "null" },
                    date = date,
                    durationSec = o.optLong("durationSec", 0L),
                    type = o.optInt("type", CallLog.Calls.INCOMING_TYPE),
                    deletedAt = System.currentTimeMillis()
                )
                val inserted = CallLogRepository.restoreToSystem(context, deleted)
                if (inserted) restoredLogs++
            }
        }

        ZipSummary(
            importedJson = true,
            restoredCallLogs = restoredLogs,
            restoredMediaFiles = mediaCount
        )
    }

    private fun remapMediaPaths(context: Context, root: JSONObject): JSONObject {
        val rootDir = context.filesDir
        val customDir = File(rootDir, "custom_media")
        fun remap(raw: String?): String? {
            if (raw.isNullOrBlank()) return raw
            val base = ZipBackupSafety.safeMediaBasename(raw)
            val inRoot = File(rootDir, base)
            if (inRoot.exists()) return inRoot.absolutePath
            val inCustom = File(customDir, base)
            if (inCustom.exists()) return inCustom.absolutePath
            return raw
        }
        fun remapArray(arr: JSONArray?) {
            if (arr == null) return
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                listOf("backgroundPath", "ringtonePath", "videoRingtonePath").forEach { key ->
                    if (!obj.isNull(key)) {
                        val updated = remap(obj.optString(key))
                        if (updated != null) obj.put(key, updated)
                    }
                }
            }
        }
        root.optJSONObject("settings")?.let { s ->
            val ring = s.optString("defaultRingtoneUri")
            if (ring.isNotBlank()) s.put("defaultRingtoneUri", remap(ring) ?: ring)
        }
        remapArray(root.optJSONArray("contacts"))
        remapArray(root.optJSONArray("groups"))
        remapArray(root.optJSONArray("profiles"))
        return root
    }

    private fun readBounded(zip: ZipInputStream, maxBytes: Long): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var readTotal = 0L
        while (true) {
            val n = zip.read(buf)
            if (n <= 0) break
            readTotal += n
            require(readTotal <= maxBytes) { "ZIP entry exceeds safe size limit" }
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }
}
