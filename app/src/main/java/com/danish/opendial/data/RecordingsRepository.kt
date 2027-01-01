package com.danish.opendial.data

import android.content.Context
import android.os.Environment
import com.danish.opendial.util.RecordingNaming
import java.io.File

data class RecordingItem(
    val file: File,
    val title: String,
    val createdAtMillis: Long,
    val sizeBytes: Long
) {
    val path: String get() = file.absolutePath
}

/**
 * Lists and deletes local call recordings.
 * New recordings are stored inside app-private internal storage (`filesDir/recordings`),
 * while legacy recordings under `getExternalFilesDir(MUSIC)/Recordings` remain readable.
 */
object RecordingsRepository {

    private const val PRIVATE_DIR_NAME = "recordings"
    private const val LEGACY_DIR_NAME = "Recordings"
    private const val NOMEDIA_FILE = ".nomedia"

    @Volatile
    private var cachedPrivateDirCanonical: String? = null

    @Volatile
    private var cachedLegacyInternalDirCanonical: String? = null

    @Volatile
    private var cachedLegacyDirCanonical: String? = null

    private fun privateDir(context: Context): File =
        File(context.applicationContext.filesDir, PRIVATE_DIR_NAME)

    private fun legacyInternalDir(context: Context): File =
        File(context.applicationContext.filesDir, LEGACY_DIR_NAME)

    private fun legacyExternalDir(context: Context): File? =
        context.applicationContext.getExternalFilesDir(Environment.DIRECTORY_MUSIC)
            ?.let { File(it, LEGACY_DIR_NAME) }

    private fun cacheAllowedDirs(context: Context): Triple<String?, String?, String?> {
        val priv = try {
            privateDir(context).canonicalPath
        } catch (_: Exception) {
            null
        }
        val legInternal = try {
            legacyInternalDir(context).canonicalPath
        } catch (_: Exception) {
            null
        }
        val leg = try {
            legacyExternalDir(context)?.canonicalPath
        } catch (_: Exception) {
            null
        }
        if (priv != null) cachedPrivateDirCanonical = priv
        if (legInternal != null) cachedLegacyInternalDirCanonical = legInternal
        if (leg != null) cachedLegacyDirCanonical = leg
        return Triple(priv, legInternal, leg)
    }

    private fun ensureNoMedia(dir: File) {
        try {
            val nomedia = File(dir, NOMEDIA_FILE)
            if (!nomedia.exists()) nomedia.createNewFile()
        } catch (_: Exception) {
        }
    }

    /** Returns the internal app-private directory for new recordings, creating it and `.nomedia` on demand. */
    fun recordingsDir(context: Context): File {
        val dir = privateDir(context)
        dir.mkdirs()
        ensureNoMedia(dir)
        cacheAllowedDirs(context)
        return dir
    }

    fun list(context: Context): List<RecordingItem> {
        cacheAllowedDirs(context)
        val dirs = mutableListOf<File>()
        val priv = privateDir(context)
        if (priv.isDirectory) {
            dirs.add(priv)
        }
        val legacyInternal = legacyInternalDir(context)
        if (legacyInternal.isDirectory) {
            ensureNoMedia(legacyInternal)
            dirs.add(legacyInternal)
        }
        val legacy = legacyExternalDir(context)
        if (legacy != null && legacy.isDirectory) {
            // Keep existing legacy recordings hidden from media scanners without creating or deleting files.
            ensureNoMedia(legacy)
            dirs.add(legacy)
        }
        if (dirs.isEmpty()) return emptyList()

        val seenPaths = HashSet<String>()
        val items = mutableListOf<RecordingItem>()
        for (dir in dirs) {
            val files = dir.listFiles() ?: continue
            for (file in files) {
                if (!file.isFile || !file.name.endsWith(RecordingNaming.EXTENSION)) continue
                val size = file.length()
                if (size <= 0L) continue
                val canonical = try {
                    file.canonicalPath
                } catch (_: Exception) {
                    continue
                }
                if (!seenPaths.add(canonical)) continue
                items.add(
                    RecordingItem(
                        file = file,
                        title = RecordingNaming.labelFromFileName(file.name),
                        createdAtMillis = file.lastModified(),
                        sizeBytes = size
                    )
                )
            }
        }
        return items.sortedByDescending { it.createdAtMillis }
    }

    /** Recordings whose label matches the number or the saved contact name. */
    fun listForNumber(context: Context, rawNumber: String, contactName: String? = null): List<RecordingItem> =
        list(context).filter { RecordingNaming.matchesNumber(it.title, rawNumber, contactName) }

    fun delete(item: RecordingItem, context: Context? = null): Boolean =
        try {
            val (privRoot, legacyInternalRoot, legacyRoot) = if (context != null) {
                cacheAllowedDirs(context)
            } else {
                Triple(cachedPrivateDirCanonical, cachedLegacyInternalDirCanonical, cachedLegacyDirCanonical)
            }
            val file = item.file
            if (!file.isFile || !file.name.endsWith(RecordingNaming.EXTENSION)) {
                false
            } else {
                val canonical = file.canonicalPath
                val allowed = (privRoot != null && canonical.startsWith(privRoot + File.separator)) ||
                    (legacyInternalRoot != null && canonical.startsWith(legacyInternalRoot + File.separator)) ||
                    (legacyRoot != null && canonical.startsWith(legacyRoot + File.separator))
                if (!allowed) false else file.delete()
            }
        } catch (_: Exception) {
            false
        }
}
