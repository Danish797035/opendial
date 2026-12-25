package com.danish.opendial.data

data class ContactItem(
    val contactId: Long,
    val name: String,
    val number: String,
    val normalized: String
)

data class CallLogItem(
    val id: Long,
    val number: String,
    val cachedName: String?,
    val date: Long,
    val durationSec: Long,
    val type: Int,
    val location: String?
)

data class Favourite(
    val contactId: Long,
    val name: String,
    val number: String
)

data class Note(
    val id: Long,
    val number: String,
    val name: String,
    val text: String,
    val createdAt: Long
)

enum class BackgroundType {
    NONE, IMAGE, VIDEO;

    companion object {
        fun fromKey(key: String?): BackgroundType =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: NONE
    }
}

data class BackgroundConfig(
    val type: BackgroundType = BackgroundType.NONE,
    val path: String? = null
)
