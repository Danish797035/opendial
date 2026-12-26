package com.danish.opendial.util

/**
 * Tiny dependency-free matcher used by the Settings search bar. A query matches when
 * every whitespace-separated word appears somewhere in the entry's title, subtitle,
 * section name or search keywords (case-insensitive).
 */
object SettingsSearch {
    fun matches(query: String, vararg fields: String?): Boolean {
        val tokens = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return true
        val haystack = fields.joinToString(" ") { it.orEmpty() }.lowercase()
        return tokens.all { it in haystack }
    }
}
