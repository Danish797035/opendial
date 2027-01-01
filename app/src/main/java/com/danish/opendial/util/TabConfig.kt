package com.danish.opendial.util

/**
 * Pure-Kotlin configuration helpers for customizable home tabs (order, visibility, default tab).
 * Keeps at least one tab visible at all times and safely normalizes legacy/corrupted values.
 */
object TabConfig {

    val DEFAULT_ORDER: List<String> = listOf("FAVOURITES", "RECENTS", "CONTACTS", "NOTES")
    const val DEFAULT_TAB: String = "RECENTS"

    data class Config(
        val order: List<String> = DEFAULT_ORDER,
        val hidden: Set<String> = emptySet(),
        val defaultTab: String = DEFAULT_TAB
    ) {
        val visible: List<String>
            get() = order.filterNot { it in hidden }.ifEmpty { listOf(DEFAULT_TAB) }

        val effectiveDefaultTab: String
            get() = defaultTab.takeIf { it in visible } ?: visible.first()
    }

    fun normalize(rawOrder: List<String>, rawHidden: Set<String>, rawDefault: String): Config {
        val valid = DEFAULT_ORDER.toSet()
        val ordered = buildList {
            rawOrder.map { it.trim().uppercase() }
                .filter { it in valid }
                .distinct()
                .forEach { add(it) }
            DEFAULT_ORDER.forEach { if (it !in this) add(it) }
        }
        val hiddenClean = rawHidden.map { it.trim().uppercase() }.filter { it in valid }.toMutableSet()
        if (hiddenClean.size >= ordered.size) {
            hiddenClean.remove(DEFAULT_TAB)
        }
        val visible = ordered.filterNot { it in hiddenClean }
        val def = rawDefault.trim().uppercase().takeIf { it in visible } ?: visible.first()
        return Config(order = ordered, hidden = hiddenClean, defaultTab = def)
    }

    fun moveUp(config: Config, tab: String): Config {
        val key = tab.trim().uppercase()
        val idx = config.order.indexOf(key)
        if (idx <= 0) return config
        val next = config.order.toMutableList()
        val tmp = next[idx - 1]
        next[idx - 1] = next[idx]
        next[idx] = tmp
        return normalize(next, config.hidden, config.defaultTab)
    }

    fun moveDown(config: Config, tab: String): Config {
        val key = tab.trim().uppercase()
        val idx = config.order.indexOf(key)
        if (idx < 0 || idx >= config.order.lastIndex) return config
        val next = config.order.toMutableList()
        val tmp = next[idx + 1]
        next[idx + 1] = next[idx]
        next[idx] = tmp
        return normalize(next, config.hidden, config.defaultTab)
    }

    fun toggleVisibility(config: Config, tab: String): Config {
        val key = tab.trim().uppercase()
        val currentlyHidden = key in config.hidden
        return if (currentlyHidden) {
            normalize(config.order, config.hidden - key, config.defaultTab)
        } else {
            // Never allow hiding the last remaining visible tab.
            if (config.visible.size <= 1) return config
            normalize(config.order, config.hidden + key, config.defaultTab)
        }
    }

    fun encodeOrder(order: List<String>): String = order.joinToString(",")
    fun decodeOrder(raw: String?): List<String> =
        raw?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()

    fun encodeHidden(hidden: Set<String>): String = hidden.sorted().joinToString(",")
    fun decodeHidden(raw: String?): Set<String> =
        raw?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }?.toSet().orEmpty()

    fun labelFor(tab: String): String = when (tab.uppercase()) {
        "FAVOURITES" -> "Favourites"
        "RECENTS" -> "Recents"
        "CONTACTS" -> "Contacts"
        "NOTES" -> "Notes"
        else -> tab
    }
}
