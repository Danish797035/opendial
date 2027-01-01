package com.danish.opendial.util

/**
 * Pure-Kotlin vCard 3.0 and plain-text contact share card builder.
 * Zero Android dependencies so it runs offline with no FileProvider or network access
 * and can be unit-tested directly on the JVM.
 */
object VCardBuilder {

    // Strips ASCII control characters (excluding CR/LF so callers can escape or replace newlines)
    // and Unicode bidi control/isolate marks.
    private val NON_NEWLINE_CONTROL_AND_BIDI = Regex(
        "[\\x00-\\x09\\x0B\\x0C\\x0E-\\x1F\\x7F\\u200E\\u200F\\u202A-\\u202E\\u2066-\\u2069]"
    )

    // Strips all \p{Cntrl} characters and Unicode bidi control/isolate marks.
    private val CONTROL_AND_BIDI = Regex(
        "[\\p{Cntrl}\\u200E\\u200F\\u202A-\\u202E\\u2066-\\u2069]"
    )

    private val NEWLINES = Regex("\\r\\n|\\r|\\n")
    private val REPEATED_SPACES = Regex(" {2,}")

    /**
     * Builds an RFC 2426-safe vCard 3.0 payload for [name], [phone], and optional [email].
     * Escapes `\`, `;`, `,`, and newlines, and strips control/bidi characters.
     */
    fun buildVCard(name: String, phone: String, email: String? = null): String {
        val cleanName = sanitizeForVCard(name)
        val cleanPhone = sanitizeForVCard(phone)
        val cleanEmail = email?.let(::sanitizeForVCard).orEmpty()

        val displayName = cleanName.ifEmpty { cleanPhone.ifEmpty { "Unknown" } }
        val escapedName = escapeVCardValue(displayName)

        return buildList {
            add("BEGIN:VCARD")
            add("VERSION:3.0")
            add("FN:$escapedName")
            add("N:$escapedName;;;;")
            if (cleanPhone.isNotEmpty()) {
                add("TEL;TYPE=CELL:${escapeVCardValue(cleanPhone)}")
            }
            if (cleanEmail.isNotEmpty()) {
                add("EMAIL:${escapeVCardValue(cleanEmail)}")
            }
            add("END:VCARD")
        }.joinToString("\r\n")
    }

    /**
     * Builds a concise offline human-readable share card suitable for `ACTION_SEND` `text/plain`.
     * Control characters, bidi marks, and embedded line breaks are sanitized so each field
     * occupies at most one line.
     */
    fun buildShareText(name: String, phone: String, email: String? = null): String {
        val cleanName = sanitizeSingleLine(name)
        val cleanPhone = sanitizeSingleLine(phone)
        val cleanEmail = email?.let(::sanitizeSingleLine).orEmpty()

        val lines = buildList {
            if (cleanName.isNotEmpty()) add(cleanName)
            if (cleanPhone.isNotEmpty()) add("Phone: $cleanPhone")
            if (cleanEmail.isNotEmpty()) add("Email: $cleanEmail")
        }
        return if (lines.isEmpty()) "Unknown" else lines.joinToString("\n")
    }

    private fun sanitizeForVCard(value: String): String =
        value.replace(NON_NEWLINE_CONTROL_AND_BIDI, "").trim()

    private fun escapeVCardValue(value: String): String =
        value
            .replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace("\r\n", "\\n")
            .replace("\r", "\\n")
            .replace("\n", "\\n")

    private fun sanitizeSingleLine(value: String): String =
        value
            .replace(NEWLINES, " ")
            .replace(CONTROL_AND_BIDI, "")
            .replace(REPEATED_SPACES, " ")
            .trim()
}
