package com.danish.opendial.data

import android.Manifest
import android.content.Context
import android.net.Uri
import android.provider.CallLog
import com.danish.opendial.util.SystemState
import com.danish.opendial.util.ZipBackupSafety
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Full offline ZIP backup/restore (settings + JSON data + optional call logs + optional media).
 * Hardened with strict path-traversal, entry-count, compression-ratio, and streaming size limits.
 */
object ZipBackupManager {

    private const val MAX_COMPRESSION_RATIO = 100L
    private const val RATIO_CHECK_MIN_BYTES = 4_096L
    private const val STALE_STAGE_MAX_AGE_MS = 3_600_000L
    private const val CALL_LOG_BACKUP_LIMIT = 5_000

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
    ): Result<Unit> = try {
        val app = context.applicationContext
        BackgroundManager.registerFilesDir(app)
        val prefs = PrefsStore(app)
        val notesRepo = NotesRepository.get(app)
        val deletedRepo = RecentlyDeletedRepository.get(app)
        val customStore = CustomizationStore(app)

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

        val backupJsonText = backupJson.toString(2)
        val backupBytes = backupJsonText.toByteArray(Charsets.UTF_8)
        require(backupBytes.size.toLong() <= ZipBackupSafety.MAX_JSON_BYTES) {
            "Backup JSON exceeds maximum allowed size"
        }
        val callLogsBytes = if (includeCallLogs) {
            val logs = CallLogRepository.loadCallLog(app, CALL_LOG_BACKUP_LIMIT)
            val arr = JSONArray()
            logs.take(CALL_LOG_BACKUP_LIMIT).forEach { c ->
                arr.put(
                    JSONObject()
                        .put("number", c.number)
                        .put("cachedName", c.cachedName ?: JSONObject.NULL)
                        .put("date", c.date)
                        .put("durationSec", c.durationSec)
                        .put("type", c.type)
                )
            }
            arr.toString().toByteArray(Charsets.UTF_8).also { bytes ->
                require(bytes.size.toLong() <= ZipBackupSafety.MAX_JSON_BYTES) {
                    "Call logs JSON exceeds maximum allowed size"
                }
            }
        } else {
            null
        }
        var totalBytes = backupBytes.size.toLong() + (callLogsBytes?.size?.toLong() ?: 0L)
        require(totalBytes <= ZipBackupSafety.MAX_TOTAL_BYTES) {
            "Backup exceeds maximum allowed total size"
        }

        val rawOut = BackupManager.openOutputStreamWithFallback(app, destination)
            ?: error("Could not open backup destination")
        rawOut.use { stream ->
            ZipOutputStream(stream).use { zip ->
                zip.putNextEntry(ZipEntry("backup.json"))
                zip.write(backupBytes)
                zip.closeEntry()

                if (callLogsBytes != null) {
                    zip.putNextEntry(ZipEntry("call_logs.json"))
                    zip.write(callLogsBytes)
                    zip.closeEntry()
                }

                if (includeMedia) {
                    val mediaDir = File(app.filesDir, "custom_media")
                    val customFiles = mediaDir.listFiles()
                        ?.filter { it.isFile }
                        ?.sortedBy { it.name }
                        ?.take(60)
                        .orEmpty()
                    val rootFiles = app.filesDir.listFiles()
                        ?.filter { f -> f.isFile && ZipBackupSafety.isAllowedRootMediaName(f.name) }
                        ?.sortedBy { it.name }
                        ?.take(60)
                        .orEmpty()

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
        }
        Result.success(Unit)
    } catch (e: OutOfMemoryError) {
        Result.failure(IllegalStateException("Backup is too large to export", e))
    } catch (e: StackOverflowError) {
        Result.failure(IllegalStateException("Backup data is too deeply nested", e))
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun importZip(
        context: Context,
        source: Uri,
        restoreCallLogs: Boolean
    ): Result<ZipSummary> {
        val app = context.applicationContext
        BackgroundManager.registerFilesDir(app)
        sweepStaleStageDirs(app.cacheDir)

        var jsonText: String? = null
        var callLogsText: String? = null
        var mediaCount = 0
        var totalBytes = 0L
        var entryCount = 0

        val filesRootCanonical = app.filesDir.canonicalPath
        val outMediaDir = File(app.filesDir, "custom_media")
        val outMediaCanonical = outMediaDir.canonicalPath
        val stageDir = File(
            app.cacheDir,
            "zip_restore_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"
        ).apply { mkdirs() }
        val stageDirCanonical = stageDir.canonicalPath

        val seenEntries = HashSet<String>()
        val seenRootNames = HashSet<String>()
        val seenCustomNames = HashSet<String>()
        val stagedRoot = mutableListOf<Pair<String, File>>()
        val stagedCustom = mutableListOf<Pair<String, File>>()

        return try {
            app.contentResolver.openInputStream(source)?.use { rawIn ->
                ZipInputStream(BufferedInputStream(rawIn)).use { zip ->
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        entryCount++
                        require(entryCount <= ZipBackupSafety.MAX_ENTRIES) { "Backup ZIP has too many files" }
                        val remainingBudget = (ZipBackupSafety.MAX_TOTAL_BYTES - totalBytes).coerceAtLeast(0L)
                        val compressedSize = entry.compressedSize
                        if (entry.isDirectory) {
                            val dirCap = minOf(ZipBackupSafety.MAX_MEDIA_FILE_BYTES, remainingBudget)
                            totalBytes += drainEntryBounded(zip, dirCap, compressedSize)
                            continue
                        }
                        val entryName = entry.name
                        if (!ZipBackupSafety.isSafeEntryName(entryName)) {
                            error("Blocked unsafe ZIP entry: $entryName")
                        }
                        if (!seenEntries.add(entryName)) {
                            error("Blocked duplicate ZIP entry: $entryName")
                        }
                        val entryCap = if (entryName.endsWith(".json")) {
                            minOf(ZipBackupSafety.MAX_JSON_BYTES, remainingBudget)
                        } else {
                            minOf(ZipBackupSafety.MAX_MEDIA_FILE_BYTES, remainingBudget)
                        }

                        when {
                            entryName == "backup.json" -> {
                                val bytes = readJsonBounded(zip, entryCap, compressedSize)
                                totalBytes += bytes.size
                                jsonText = String(bytes, Charsets.UTF_8)
                            }
                            entryName == "call_logs.json" -> {
                                val bytes = readJsonBounded(zip, entryCap, compressedSize)
                                totalBytes += bytes.size
                                callLogsText = String(bytes, Charsets.UTF_8)
                            }
                            entryName.startsWith("media/") -> {
                                val rawBase = entryName.removePrefix("media/")
                                if (rawBase.startsWith("root__")) {
                                    val candidate = rawBase.removePrefix("root__")
                                    require(ZipBackupSafety.isAllowedRootMediaName(candidate)) {
                                        "Blocked disallowed root media file: $candidate"
                                    }
                                    require(seenRootNames.add(candidate)) {
                                        "Blocked duplicate root media file: $candidate"
                                    }
                                    val tmp = File(stageDir, "root__$candidate")
                                    require(tmp.canonicalPath.startsWith(stageDirCanonical + File.separator)) {
                                        "Blocked unsafe staged media path"
                                    }
                                    val written = streamEntryToFile(zip, tmp, entryCap, compressedSize)
                                    totalBytes += written
                                    stagedRoot.add(candidate to tmp)
                                } else {
                                    val fileName = ZipBackupSafety.safeMediaBasename(rawBase)
                                    require(seenCustomNames.add(fileName)) {
                                        "Blocked duplicate media file: $fileName"
                                    }
                                    val tmp = File(stageDir, "custom__$fileName")
                                    require(tmp.canonicalPath.startsWith(stageDirCanonical + File.separator)) {
                                        "Blocked unsafe staged media path"
                                    }
                                    val written = streamEntryToFile(zip, tmp, entryCap, compressedSize)
                                    totalBytes += written
                                    stagedCustom.add(fileName to tmp)
                                }
                            }
                            else -> {
                                totalBytes += drainEntryBounded(zip, entryCap, compressedSize)
                            }
                        }
                        require(totalBytes <= ZipBackupSafety.MAX_TOTAL_BYTES) {
                            "Backup ZIP exceeds max allowed size"
                        }
                    }
                }
            } ?: error("Could not open backup ZIP")

            // Parse backup.json ONCE and release raw text immediately.
            var body: String? = jsonText ?: error("ZIP archive missing backup.json")
            jsonText = null
            val parsed = BackupManager.parseBackup(body!!)
            body = null
            val restoredBgType = parsed.backgroundType

            // Parse call_logs.json (when requested) before committing any files, and release raw text.
            val callLogsArray = if (restoreCallLogs && !callLogsText.isNullOrBlank()) {
                val rawLogs = callLogsText!!
                callLogsText = null
                JSONArray(rawLogs)
            } else {
                callLogsText = null
                null
            }

            // Verify destination canonical paths and pre-validate customization BEFORE overwriting files.
            val plannedRootPaths = HashMap<String, String>()
            for ((name, _) in stagedRoot) {
                val dest = File(app.filesDir, name)
                val destCanonical = dest.canonicalPath
                require(destCanonical.startsWith(filesRootCanonical + File.separator)) {
                    "Blocked unsafe root destination: $name"
                }
                plannedRootPaths[name] = destCanonical
            }
            val plannedCustomPaths = HashMap<String, String>()
            for ((name, _) in stagedCustom) {
                val dest = File(outMediaDir, name)
                val destCanonical = dest.canonicalPath
                require(destCanonical.startsWith(outMediaCanonical + File.separator)) {
                    "Blocked unsafe media destination: $name"
                }
                plannedCustomPaths[name] = destCanonical
            }

            val customStore = CustomizationStore(app)
            val remappedCustom = parsed.customization?.let {
                remapMediaPaths(app, it, plannedRootPaths, plannedCustomPaths)
            }
            val allPlannedPaths = HashSet<String>().apply {
                addAll(plannedRootPaths.values)
                addAll(plannedCustomPaths.values)
            }
            val preparedCustom = remappedCustom?.let {
                customStore.prepareImport(it, extraAllowedPaths = allPlannedPaths)
            }

            // Snapshot existing state before committing any media files or store writes so failures roll back cleanly.
            val prefs = PrefsStore(app)
            val notesRepo = NotesRepository.get(app)
            val deletedRepo = RecentlyDeletedRepository.get(app)
            val prevFavourites = prefs.getFavourites()
            val prevSpeedDial = prefs.getSpeedDialNumbers()
            val prevThemeMode = prefs.themeMode
            val prevUiPrefs = prefs.getUiPrefs()
            val prevBackground = prefs.getBackground()
            val prevCustomData = customStore.load()
            val prevNotes = notesRepo.getAll()
            val prevDeleted = deletedRepo.getAll()

            val rollbackDir = File(stageDir, "rollback").apply { mkdirs() }
            val mediaRollbacks = mutableListOf<Pair<File, File?>>()
            val restoredCallBg = "call_background" in plannedRootPaths
            val restoredDefaultBg = File(app.filesDir, "call_background")

            fun backupForRollback(dest: File, tag: String) {
                val backup = if (dest.isFile) {
                    File(rollbackDir, tag).also { BackgroundManager.copyFileAtomic(app, dest, it) }
                } else {
                    null
                }
                mediaRollbacks.add(dest to backup)
            }

            var storesMutated = false
            try {
                // Commit staged media atomically only after ALL JSON and path validation succeeded.
                if (stagedCustom.isNotEmpty()) outMediaDir.mkdirs()
                for ((name, tmp) in stagedRoot) {
                    val dest = File(app.filesDir, name)
                    backupForRollback(dest, "root__$name")
                    BackgroundManager.copyFileAtomic(app, tmp, dest)
                    mediaCount++
                }
                for ((name, tmp) in stagedCustom) {
                    val dest = File(outMediaDir, name)
                    backupForRollback(dest, "custom__$name")
                    BackgroundManager.copyFileAtomic(app, tmp, dest)
                    mediaCount++
                }
                if (!restoredCallBg &&
                    (restoredBgType == BackgroundType.GRADIENT || restoredBgType == BackgroundType.NONE) &&
                    restoredDefaultBg.isFile
                ) {
                    backupForRollback(restoredDefaultBg, "root__call_background")
                }

                storesMutated = true
                prefs.saveFavourites(parsed.favourites)
                prefs.saveSpeedDialNumbers(parsed.speedDial)
                prefs.themeMode = parsed.themeMode
                parsed.uiPrefs?.let { prefs.saveUiPrefs(it) }
                preparedCustom?.let { customStore.save(it) }

                when (restoredBgType) {
                    BackgroundType.GRADIENT -> {
                        BackgroundManager.remove(app)
                        if (parsed.gradientWallpaperId != null) {
                            prefs.saveBackground(BackgroundConfig(BackgroundType.GRADIENT, parsed.gradientWallpaperId))
                        }
                    }
                    BackgroundType.NONE -> {
                        BackgroundManager.remove(app)
                    }
                    BackgroundType.IMAGE, BackgroundType.VIDEO -> {
                        if (restoredCallBg && restoredDefaultBg.isFile) {
                            prefs.saveBackground(BackgroundConfig(restoredBgType, restoredDefaultBg.absolutePath))
                        }
                    }
                }

                notesRepo.replaceAll(parsed.notes)
                deletedRepo.replaceAll(parsed.deleted)
            } catch (t: Throwable) {
                if (storesMutated) {
                    try { prefs.saveFavourites(prevFavourites) } catch (_: Throwable) {}
                    try { prefs.saveSpeedDialNumbers(prevSpeedDial) } catch (_: Throwable) {}
                    try { prefs.themeMode = prevThemeMode } catch (_: Throwable) {}
                    try { prefs.saveUiPrefs(prevUiPrefs) } catch (_: Throwable) {}
                    try { prefs.saveBackground(prevBackground) } catch (_: Throwable) {}
                    try { customStore.save(prevCustomData) } catch (_: Throwable) {}
                    try { notesRepo.replaceAll(prevNotes) } catch (_: Throwable) {}
                    try { deletedRepo.replaceAll(prevDeleted) } catch (_: Throwable) {}
                }
                for ((dest, backup) in mediaRollbacks.asReversed()) {
                    try {
                        if (backup != null && backup.isFile) {
                            BackgroundManager.copyFileAtomic(app, backup, dest)
                        } else {
                            dest.delete()
                        }
                    } catch (_: Throwable) {}
                }
                throw t
            }

            var restoredLogs = 0
            if (callLogsArray != null) {
                val canWriteCallLog = SystemState.isDefaultDialer(app) ||
                    SystemState.isGranted(app, Manifest.permission.WRITE_CALL_LOG)
                if (canWriteCallLog) {
                    val limit = minOf(callLogsArray.length(), CALL_LOG_BACKUP_LIMIT)
                    val now = System.currentTimeMillis()
                    for (i in 0 until limit) {
                        val o = callLogsArray.optJSONObject(i) ?: continue
                        val number = BackupManager.optCleanString(o, "number").trim()
                        val date = o.optLong("date", 0L)
                        if (number.isEmpty() || date <= 0L) continue
                        val deleted = RecentlyDeletedRepository.DeletedCall(
                            id = 0L,
                            number = number,
                            cachedName = BackupManager.optCleanString(o, "cachedName")
                                .trim()
                                .takeIf { it.isNotEmpty() },
                            date = date,
                            durationSec = o.optLong("durationSec", 0L),
                            type = o.optInt("type", CallLog.Calls.INCOMING_TYPE),
                            deletedAt = now
                        )
                        if (CallLogRepository.restoreToSystem(app, deleted)) restoredLogs++
                    }
                }
            }

            Result.success(
                ZipSummary(
                    importedJson = true,
                    restoredCallLogs = restoredLogs,
                    restoredMediaFiles = mediaCount
                )
            )
        } catch (e: OutOfMemoryError) {
            Result.failure(IllegalStateException("Backup ZIP is too large to import", e))
        } catch (e: StackOverflowError) {
            Result.failure(IllegalStateException("Backup ZIP contains deeply nested JSON", e))
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            stageDir.deleteRecursively()
        }
    }

    private fun sweepStaleStageDirs(cacheDir: File) {
        try {
            val cutoff = System.currentTimeMillis() - STALE_STAGE_MAX_AGE_MS
            cacheDir.listFiles()?.forEach { f ->
                if (f.isDirectory && f.name.startsWith("zip_restore_") && f.lastModified() < cutoff) {
                    f.deleteRecursively()
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun remapMediaPaths(
        app: Context,
        root: JSONObject,
        plannedRootPaths: Map<String, String>,
        plannedCustomPaths: Map<String, String>
    ): JSONObject {
        val rootDir = app.filesDir
        val customDir = File(rootDir, "custom_media")

        fun remap(raw: String?): String? {
            if (raw.isNullOrBlank()) return raw
            val rawBase = raw.substringAfterLast('/').substringAfterLast('\\')
            val prefersCustom = raw.contains("/custom_media/") || rawBase.startsWith("custom__")
            val prefersRoot = !prefersCustom && (rawBase.startsWith("root__") || raw.contains("/files/"))
            val base = ZipBackupSafety.safeMediaBasename(
                rawBase.removePrefix("root__").removePrefix("custom__")
            )

            val candidates = if (prefersCustom) {
                listOf(
                    plannedCustomPaths[base],
                    File(customDir, base).takeIf { it.isFile }?.absolutePath,
                    plannedRootPaths[base]
                )
            } else if (prefersRoot) {
                listOf(
                    plannedRootPaths[base],
                    File(rootDir, base).takeIf { it.isFile }?.absolutePath,
                    plannedCustomPaths[base]
                )
            } else {
                listOf(
                    plannedRootPaths[base],
                    plannedCustomPaths[base],
                    File(rootDir, base).takeIf { it.isFile }?.absolutePath,
                    File(customDir, base).takeIf { it.isFile }?.absolutePath
                )
            }
            return candidates.firstOrNull { !it.isNullOrBlank() } ?: raw
        }

        fun remapArray(arr: JSONArray?) {
            if (arr == null) return
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                listOf("backgroundPath", "ringtonePath", "videoRingtonePath").forEach { key ->
                    if (!obj.isNull(key)) {
                        val updated = remap(BackupManager.optCleanString(obj, key))
                        if (updated != null) obj.put(key, updated)
                    }
                }
            }
        }
        root.optJSONObject("settings")?.let { s ->
            val ring = BackupManager.optCleanString(s, "defaultRingtoneUri")
            if (ring.isNotBlank()) s.put("defaultRingtoneUri", remap(ring) ?: ring)
        }
        remapArray(root.optJSONArray("contacts"))
        remapArray(root.optJSONArray("groups"))
        remapArray(root.optJSONArray("profiles"))
        return root
    }

    private fun checkCompressionRatio(written: Long, compressedSize: Long) {
        if (compressedSize > 0L && written > RATIO_CHECK_MIN_BYTES && written > compressedSize * MAX_COMPRESSION_RATIO) {
            error("ZIP entry exceeds safe compression ratio")
        }
    }

    private fun drainEntryBounded(
        zip: ZipInputStream,
        maxBytes: Long,
        compressedSize: Long
    ): Long {
        val buf = ByteArray(8192)
        var readTotal = 0L
        while (true) {
            val n = zip.read(buf)
            if (n < 0) break
            if (n == 0) continue
            readTotal += n
            require(readTotal <= maxBytes) { "ZIP entry exceeds safe size limit" }
            checkCompressionRatio(readTotal, compressedSize)
        }
        return readTotal
    }

    private fun readJsonBounded(
        zip: ZipInputStream,
        maxBytes: Long,
        compressedSize: Long
    ): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var readTotal = 0L
        while (true) {
            val n = zip.read(buf)
            if (n < 0) break
            if (n == 0) continue
            readTotal += n
            require(readTotal <= maxBytes) { "ZIP entry exceeds safe size limit" }
            checkCompressionRatio(readTotal, compressedSize)
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    private fun streamEntryToFile(
        zip: ZipInputStream,
        dest: File,
        maxBytes: Long,
        compressedSize: Long
    ): Long {
        val buf = ByteArray(16 * 1024)
        var written = 0L
        try {
            dest.outputStream().use { out ->
                while (true) {
                    val n = zip.read(buf)
                    if (n < 0) break
                    if (n == 0) continue
                    written += n
                    require(written <= maxBytes) { "ZIP entry exceeds safe size limit" }
                    checkCompressionRatio(written, compressedSize)
                    out.write(buf, 0, n)
                }
            }
            return written
        } catch (t: Throwable) {
            dest.delete()
            throw t
        }
    }
}
