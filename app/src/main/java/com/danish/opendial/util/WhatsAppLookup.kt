package com.danish.opendial.util

/**
 * Pure-Kotlin offline WhatsApp contact index built from Android's synced
 * ContactsContract.Data rows (standard WhatsApp + WhatsApp Business).
 *
 * Uses O(1) hash lookups so DialPad typing stays instant while never
 * flagging unknown or non-WhatsApp numbers.
 */
data class WhatsAppIndex(
    val exactDigits: Set<String>,
    val last10ToExact: Map<String, String>
) {
    companion object {
        val EMPTY = WhatsAppIndex(emptySet(), emptyMap())
    }
}

object WhatsAppLookup {

    val WHATSAPP_MIMETYPES: List<String> = listOf(
        "vnd.android.cursor.item/vnd.com.whatsapp.profile",
        "vnd.android.cursor.item/vnd.com.whatsapp.voip.call",
        "vnd.android.cursor.item/vnd.com.whatsapp.video.call",
        "vnd.android.cursor.item/vnd.com.whatsapp.w4b.profile",
        "vnd.android.cursor.item/vnd.com.whatsapp.w4b.voip.call",
        "vnd.android.cursor.item/vnd.com.whatsapp.w4b.video.call"
    )

    /**
     * Extracts phone digits from a WhatsApp ContactsContract.Data.DATA1 cell.
     * Accepts JIDs like `919876543210@s.whatsapp.net` and raw phone strings,
     * rejecting `@lid` identifiers and unrelated free text.
     */
    fun extractDigitsFromData1(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        val candidate = if (trimmed.contains('@')) {
            val domain = trimmed.substringAfter('@').lowercase()
            if (domain != "s.whatsapp.net") return null
            trimmed.substringBefore('@').trim()
        } else {
            if (!trimmed.all { it.isDigit() || it in "+-(). " }) return null
            trimmed
        }
        val digits = candidate.filter { it.isDigit() }
        return if (digits.length in 7..15) digits else null
    }

    /**
     * Builds an immutable O(1) lookup index from synced WhatsApp rows.
     *
     * When a row has a parseable phone number in DATA1, only that exact number is indexed
     * (so a contact's non-WhatsApp second SIM number stays hidden). If a contact has
     * WhatsApp rows with no parseable DATA1, its number is only added as a fallback when
     * the contact has exactly one distinct phone number.
     */
    fun buildIndex(
        rows: Iterable<Pair<Long, String?>>,
        contactsById: Map<Long, List<String>>
    ): WhatsAppIndex {
        val exact = HashSet<String>()
        val last10 = HashMap<String, String>()
        val waContactIds = HashSet<Long>()
        val parsedContactIds = HashSet<Long>()

        fun addDigits(digits: String) {
            exact.add(digits)
            if (digits.length >= 10) {
                val tail = digits.takeLast(10)
                val existing = last10[tail]
                // Prefer full international digits (e.g. 919876543210) over bare 10-digit values.
                if (existing == null || digits.length > existing.length) {
                    last10[tail] = digits
                }
            }
        }

        for ((contactId, data1) in rows) {
            if (contactId > 0L) waContactIds.add(contactId)
            val digits = extractDigitsFromData1(data1) ?: continue
            if (contactId > 0L) parsedContactIds.add(contactId)
            addDigits(digits)
        }

        for (contactId in waContactIds) {
            if (contactId in parsedContactIds) continue
            val numbers = contactsById[contactId].orEmpty()
                .map { it.filter { ch -> ch.isDigit() } }
                .filter { it.length in 7..15 }
                .distinctBy { if (it.length > 10) it.takeLast(10) else it }
            if (numbers.size == 1) {
                addDigits(numbers.first())
            }
        }

        return if (exact.isEmpty()) WhatsAppIndex.EMPTY else WhatsAppIndex(exact, last10)
    }

    /**
     * Resolves [rawNumber] to its exact WhatsApp digits (with country code when known),
     * or returns `null` if it is not present in [index].
     *
     * Suffix matching on the last 10 digits is restricted to realistic phone formats
     * (10-digit local, leading `0` trunk, `+`/`00` international, or 12-digit `91...`)
     * so long random strings like `985553578888888` never collide with a saved contact.
     */
    fun resolvePhone(rawNumber: String, index: WhatsAppIndex): String? {
        if (index.exactDigits.isEmpty() || rawNumber.length < 7) return null
        val trimmed = rawNumber.trimStart()
        val digits = rawNumber.filter { it.isDigit() }
        if (digits.length !in 7..15) return null
        // For 10-digit local input, prefer a full international JID (e.g. 919876543210)
        // over a bare 10-digit entry when both exist.
        if (digits.length == 10) return index.last10ToExact[digits]
        if (digits in index.exactDigits) return digits

        return when {
            digits.length == 11 && digits.startsWith("0") -> index.last10ToExact[digits.substring(1)]
            trimmed.startsWith("+") || digits.startsWith("00") -> {
                val intlDigits = if (digits.startsWith("00")) digits.substring(2) else digits
                when {
                    intlDigits.length in 7..15 && intlDigits in index.exactDigits -> intlDigits
                    // Only fall back to a bare 10-digit stored entry (no country code) so
                    // explicit country codes like +44 never collide with +91 entries.
                    intlDigits.length >= 10 ->
                        index.last10ToExact[intlDigits.takeLast(10)]?.takeIf { it.length == 10 }
                    else -> null
                }
            }
            digits.length == 12 && digits.startsWith("91") ->
                index.last10ToExact[digits.takeLast(10)]?.takeIf { it.length == 10 }
            else -> null
        }
    }
}
