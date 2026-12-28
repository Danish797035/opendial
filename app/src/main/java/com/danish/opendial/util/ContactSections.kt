package com.danish.opendial.util

import java.text.Normalizer

/**
 * Groups contacts into A–Z sections with a final "#" section for numbers,
 * symbols and names that do not start with a Latin letter.
 */
object ContactSections {

    const val OTHER = "#"

    /**
     * Returns "A".."Z" when the first non-whitespace character of [name] is a Latin
     * letter (accented letters like "é" count as their base letter), otherwise "#".
     */
    fun sectionKey(name: String): String {
        val first = name.trim().firstOrNull() ?: return OTHER
        val decomposed = Normalizer.normalize(first.toString(), Normalizer.Form.NFD)
        val latin = decomposed.firstOrNull { it in 'A'..'Z' || it in 'a'..'z' } ?: return OTHER
        return latin.uppercaseChar().toString()
    }

    /**
     * Groups [items] by [nameOf] into sections ordered A..Z, with "#" always last.
     * Items inside each section are sorted case-insensitively by name.
     */
    fun <T> grouped(items: List<T>, nameOf: (T) -> String): List<Pair<String, List<T>>> {
        return items
            .groupBy { sectionKey(nameOf(it)) }
            .mapValues { (_, values) -> values.sortedBy { nameOf(it).lowercase() } }
            .entries
            .sortedWith(
                compareBy<Map.Entry<String, List<T>>> { if (it.key == OTHER) 1 else 0 }
                    .thenBy { it.key }
            )
            .map { it.key to it.value }
    }
}
