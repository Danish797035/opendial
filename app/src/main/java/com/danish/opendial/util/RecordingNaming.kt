package com.danish.opendial.util

/** Pure filename/label rules for locally saved call recordings. */
object RecordingNaming {

    const val PREFIX = "call_"
    const val EXTENSION = ".m4a"

    fun sanitizeLabel(raw: String): String {
        val cleaned = raw.trim()
            .map { ch -> if (ch.isLetterOrDigit() || ch == '+' || ch == '-') ch else '_' }
            .joinToString("")
            .replace(Regex("_+"), "_")
            .take(40)
            .trim('_')
        return cleaned.ifEmpty { "unknown" }
    }

    fun fileName(label: String, stamp: String): String =
        "$PREFIX${sanitizeLabel(label)}_$stamp$EXTENSION"

    fun labelFromFileName(fileName: String): String {
        val base = fileName.removeSuffix(EXTENSION)
        val withoutPrefix = base.removePrefix(PREFIX)
        val match = Regex("^(.*)_\\d{8}_\\d{6}_\\d{3}$").matchEntire(withoutPrefix)
        val raw = match?.groupValues?.get(1) ?: withoutPrefix
        return raw.replace('_', ' ').trim().ifEmpty { "Unknown" }
    }
}
