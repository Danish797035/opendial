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

    /** Last 10 digits, matching PhoneUtils.normalize for number comparison. */
    private fun normalizedDigits(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return if (digits.length > 10) digits.takeLast(10) else digits
    }

    /**
     * True when a saved recording's label belongs to the given number/contact.
     * Recordings are named with the caller name when known, otherwise with the number,
     * so both cases are checked.
     */
    fun matchesNumber(label: String, rawNumber: String, contactName: String? = null): Boolean {
        val numberDigits = normalizedDigits(rawNumber)
        if (numberDigits.length >= 3) {
            val looksLikeNumber = label.isNotEmpty() && label.all {
                it.isDigit() || it == '+' || it == ' ' || it == '-' || it == '(' || it == ')'
            }
            if (looksLikeNumber && normalizedDigits(label) == numberDigits) return true
        }
        if (!contactName.isNullOrBlank()) {
            val labelKey = sanitizeLabel(label)
            val nameKey = sanitizeLabel(contactName)
            if (labelKey != "unknown" && nameKey != "unknown" && labelKey == nameKey) return true
        }
        return false
    }

    data class CallWindow(val id: Long, val startMillis: Long, val endMillis: Long)
    data class RecordingStamp(val key: String, val atMillis: Long)

    /**
     * Assigns each recording to the call whose time window it belongs to. A recording's time
     * (its save/stop time) is compared with the call interval plus [toleranceMs]; the nearest
     * call wins. Recordings with no nearby call are grouped under the null key.
     */
    fun assignRecordingsToCalls(
        recordings: List<RecordingStamp>,
        calls: List<CallWindow>,
        toleranceMs: Long = 120_000L
    ): Map<Long?, List<String>> {
        val assigned = LinkedHashMap<Long?, MutableList<String>>()
        for (recording in recordings) {
            var bestCall: CallWindow? = null
            var bestDistance = Long.MAX_VALUE
            for (call in calls) {
                val start = minOf(call.startMillis, call.endMillis)
                val end = maxOf(call.startMillis, call.endMillis)
                val distance = when {
                    recording.atMillis < start -> start - recording.atMillis
                    recording.atMillis > end -> recording.atMillis - end
                    else -> 0L
                }
                if (distance > toleranceMs) continue
                val nearer = distance < bestDistance
                val sameDistanceNewer = distance == bestDistance &&
                    bestCall != null && call.startMillis > bestCall.startMillis
                if (bestCall == null || nearer || sameDistanceNewer) {
                    bestDistance = distance
                    bestCall = call
                }
            }
            assigned.getOrPut(bestCall?.id) { mutableListOf() }.add(recording.key)
        }
        return assigned
    }
}
