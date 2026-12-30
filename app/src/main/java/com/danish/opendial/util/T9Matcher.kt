package com.danish.opendial.util

import com.danish.opendial.data.ContactItem

/**
 * Pure-Kotlin T9 contact matcher for instant keypad dialing.
 * Matches both phone number digits and contact name letters (2=ABC .. 9=WXYZ),
 * plus word initials (e.g. "Danish Khan" -> "35").
 */
object T9Matcher {

    data class Match(
        val contact: ContactItem,
        val score: Int,
        val matchReason: Reason
    )

    enum class Reason {
        EXACT_NUMBER,
        NUMBER_PREFIX,
        NUMBER_SUBSTRING,
        NAME_PREFIX,
        NAME_INITIALS,
        NAME_WORD_PREFIX
    }

    fun charToDigit(ch: Char): Char? = when (ch.lowercaseChar()) {
        'a', 'b', 'c' -> '2'
        'd', 'e', 'f' -> '3'
        'g', 'h', 'i' -> '4'
        'j', 'k', 'l' -> '5'
        'm', 'n', 'o' -> '6'
        'p', 'q', 'r', 's' -> '7'
        't', 'u', 'v' -> '8'
        'w', 'x', 'y', 'z' -> '9'
        else -> if (ch.isDigit()) ch else null
    }

    fun toT9Digits(text: String): String = buildString(text.length) {
        for (ch in text) {
            charToDigit(ch)?.let { append(it) }
        }
    }

    fun wordDigits(text: String): List<String> = text
        .split(' ', '-', '_', '.', '/', '(', ')')
        .map { toT9Digits(it) }
        .filter { it.isNotEmpty() }

    fun initialsDigits(text: String): String = buildString {
        wordDigits(text).forEach { append(it[0]) }
    }

    /**
     * Searches [contacts] by a keypad [rawQuery] (digits, `+`, `*`, `#`).
     * Returns up to [limit] deduplicated matches ordered from strongest to weakest match.
     */
    fun search(rawQuery: String, contacts: List<ContactItem>, limit: Int = 5): List<Match> {
        val query = rawQuery.filter { it.isDigit() }
        if (query.length < 2 || limit <= 0 || contacts.isEmpty()) return emptyList()

        val seenNumbers = mutableSetOf<String>()
        val results = mutableListOf<Match>()

        for (contact in contacts) {
            val match = evaluate(query, contact) ?: continue
            val dedupeKey = contact.normalized.ifBlank { contact.number.filter { it.isDigit() } }
            if (dedupeKey.isNotEmpty() && !seenNumbers.add(dedupeKey)) continue
            results.add(match)
        }

        return results
            .sortedWith(compareBy<Match> { it.score }.thenBy { it.contact.name.lowercase() })
            .take(limit)
    }

    private fun evaluate(query: String, contact: ContactItem): Match? {
        val digits = contact.number.filter { it.isDigit() }
        val normalized = contact.normalized.ifBlank { PhoneUtils.normalize(contact.number) }

        if (normalized == query || digits == query) {
            return Match(contact, 0, Reason.EXACT_NUMBER)
        }
        if (normalized.startsWith(query) || digits.startsWith(query)) {
            return Match(contact, 1, Reason.NUMBER_PREFIX)
        }

        val words = wordDigits(contact.name)
        val joinedName = words.joinToString("")
        if (joinedName.startsWith(query)) {
            return Match(contact, 2, Reason.NAME_PREFIX)
        }
        val initials = initialsDigits(contact.name)
        if (initials.length >= query.length && initials.startsWith(query)) {
            return Match(contact, 3, Reason.NAME_INITIALS)
        }
        if (words.drop(1).any { it.startsWith(query) }) {
            return Match(contact, 4, Reason.NAME_WORD_PREFIX)
        }
        if (query.length >= 3 && (normalized.contains(query) || digits.contains(query))) {
            return Match(contact, 5, Reason.NUMBER_SUBSTRING)
        }
        return null
    }
}
