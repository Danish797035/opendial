package com.danish.opendial.util

/**
 * Pure-Kotlin safety validation for local ZIP backups (path-traversal & zip-bomb guards).
 */
object ZipBackupSafety {

    const val MAX_ENTRIES = 200
    const val MAX_JSON_BYTES = 16L * 1024L * 1024L       // 16 MB
    const val MAX_MEDIA_FILE_BYTES = 16L * 1024L * 1024L // 16 MB per file
    const val MAX_TOTAL_BYTES = 64L * 1024L * 1024L      // 64 MB total extracted

    /**
     * Validates a ZIP entry name and rejects absolute paths, parent traversal (`..`),
     * backslashes, null bytes, or entries outside allowed backup paths.
     */
    fun isSafeEntryName(rawName: String): Boolean {
        if (rawName.isBlank() || rawName.contains('\u0000')) return false
        if (rawName.startsWith("/") || rawName.startsWith("\\")) return false
        if (rawName.contains("\\")) return false
        val segments = rawName.split("/")
        if (segments.any { it == ".." || it.isEmpty() || it == "." }) return false
        return when {
            rawName == "backup.json" || rawName == "call_logs.json" -> true
            rawName.startsWith("media/") && segments.size == 2 && segments[1].length <= 120 -> true
            else -> false
        }
    }

    /** Produces a safe flat filename for storing a custom media file under `media/`. */
    fun safeMediaBasename(rawPath: String): String {
        val rawBase = rawPath.substringAfterLast('/').substringAfterLast('\\')
        val cleaned = rawBase.replace(Regex("[^A-Za-z0-9._-]"), "_").trim('.')
        return cleaned.take(80).ifEmpty { "asset.bin" }
    }

    private val ROOT_MEDIA_NAME_REGEX = Regex(
        "^(call_background|(contact_bg|group_bg|profile_bg|ringtone|video_ringtone|default_ringtone|group_ringtone|profile_ringtone)_[A-Za-z0-9_-]+\\.bin)$"
    )

    /** Allowlist for files permitted directly inside `context.filesDir` during ZIP restore. */
    fun isAllowedRootMediaName(rawName: String): Boolean {
        val clean = safeMediaBasename(rawName)
        if (clean != rawName || clean.contains('/') || clean.contains('\\')) return false
        return ROOT_MEDIA_NAME_REGEX.matches(clean)
    }
}
