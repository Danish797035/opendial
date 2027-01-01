package com.danish.opendial.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.danish.opendial.util.PhoneUtils
import com.danish.opendial.util.SystemState
import com.danish.opendial.util.WhatsAppIndex
import com.danish.opendial.util.WhatsAppLookup
import java.io.ByteArrayOutputStream
import java.io.InputStream

object ContactsRepository {

    private const val AVATAR_CACHE_MAX_KB = 12 * 1024
    private const val AVATAR_MAX_BYTES = 4 * 1024 * 1024
    private const val AVATAR_MAX_DIM = 512

    private val avatarCache = object : LruCache<Long, ImageBitmap>(AVATAR_CACHE_MAX_KB) {
        override fun sizeOf(key: Long, value: ImageBitmap): Int {
            val kb = (value.width.toLong() * value.height.toLong() * 4L / 1024L).coerceAtLeast(1L)
            return kb.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        }
    }

    fun loadContacts(context: Context): List<ContactItem> {
        if (!SystemState.isGranted(context, Manifest.permission.READ_CONTACTS)) return emptyList()
        val result = mutableListOf<ContactItem>()
        val seen = HashSet<String>()
        val projection = arrayOf(
            Phone.CONTACT_ID,
            Phone.DISPLAY_NAME,
            Phone.NUMBER
        )
        try {
            context.contentResolver.query(
                Phone.CONTENT_URI,
                projection,
                null,
                null,
                null
            )?.use { cursor ->
                val idIndex = cursor.getColumnIndex(Phone.CONTACT_ID)
                val nameIndex = cursor.getColumnIndex(Phone.DISPLAY_NAME)
                val numberIndex = cursor.getColumnIndex(Phone.NUMBER)
                if (idIndex < 0 || numberIndex < 0) return emptyList()
                while (cursor.moveToNext()) {
                    val contactId = cursor.getLong(idIndex)
                    val number = cursor.getString(numberIndex)?.trim().orEmpty()
                    if (number.isEmpty()) continue
                    val name = if (nameIndex >= 0) {
                        cursor.getString(nameIndex)?.trim().orEmpty().ifEmpty { number }
                    } else {
                        number
                    }
                    val normalized = PhoneUtils.normalize(number)
                    if (normalized.isEmpty()) continue
                    val key = "$contactId:$normalized"
                    if (!seen.add(key)) continue
                    result.add(ContactItem(contactId, name, number, normalized))
                }
            }
        } catch (_: Exception) {
            return emptyList()
        }
        return result.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
    }

    fun lookupName(context: Context, number: String): String? {
        if (number.isBlank() || !SystemState.isGranted(context, Manifest.permission.READ_CONTACTS)) return null
        return try {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(number)
            )
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0)?.trim()?.takeIf { it.isNotEmpty() } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun findContactByNumber(context: Context, rawNumber: String): ContactItem? {
        if (rawNumber.isBlank() || !SystemState.isGranted(context, Manifest.permission.READ_CONTACTS)) return null
        val key = PhoneUtils.normalize(rawNumber)
        if (key.isEmpty()) return null
        return try {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(rawNumber.trim())
            )
            val projection = arrayOf(
                ContactsContract.PhoneLookup.CONTACT_ID,
                ContactsContract.PhoneLookup.DISPLAY_NAME,
                ContactsContract.PhoneLookup.NUMBER
            )
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(ContactsContract.PhoneLookup.CONTACT_ID)
                val nameIdx = cursor.getColumnIndex(ContactsContract.PhoneLookup.DISPLAY_NAME)
                val numberIdx = cursor.getColumnIndex(ContactsContract.PhoneLookup.NUMBER)
                if (idIdx < 0) return null
                if (!cursor.moveToFirst()) return null
                val contactId = cursor.getLong(idIdx)
                if (contactId <= 0L) return null
                val matchedNumber = if (numberIdx >= 0) {
                    cursor.getString(numberIdx)?.trim().orEmpty().ifEmpty { rawNumber.trim() }
                } else {
                    rawNumber.trim()
                }
                val name = if (nameIdx >= 0) {
                    cursor.getString(nameIdx)?.trim().orEmpty().ifEmpty { matchedNumber }
                } else {
                    matchedNumber
                }
                val normalized = PhoneUtils.normalize(matchedNumber).ifEmpty { key }
                ContactItem(contactId, name, matchedNumber, normalized)
            }
        } catch (_: Exception) {
            loadContacts(context).firstOrNull { it.normalized == key }
        }
    }

    fun loadEmail(context: Context, contactId: Long): String? {
        if (contactId <= 0 || !SystemState.isGranted(context, Manifest.permission.READ_CONTACTS)) return null
        return try {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Email.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Email.DATA),
                "${ContactsContract.CommonDataKinds.Email.CONTACT_ID} = ?",
                arrayOf(contactId.toString()),
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0)?.trim()?.takeIf { it.isNotEmpty() } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun peekAvatar(contactId: Long): ImageBitmap? = avatarCache.get(contactId)

    fun loadAvatar(context: Context, contactId: Long): ImageBitmap? {
        if (contactId <= 0) return null
        avatarCache.get(contactId)?.let { return it }
        if (!SystemState.isGranted(context, Manifest.permission.READ_CONTACTS)) return null
        return try {
            val contactUri = ContentUris.withAppendedId(
                ContactsContract.Contacts.CONTENT_URI,
                contactId
            )
            val image = decodeContactPhoto(context, contactUri, preferHighRes = true)
                ?: decodeContactPhoto(context, contactUri, preferHighRes = false)
                ?: return null
            avatarCache.put(contactId, image)
            image
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeContactPhoto(
        context: Context,
        contactUri: Uri,
        preferHighRes: Boolean
    ): ImageBitmap? =
        ContactsContract.Contacts.openContactPhotoInputStream(
            context.contentResolver,
            contactUri,
            preferHighRes
        )?.use { stream ->
            val bytes = readBoundedBytes(stream, AVATAR_MAX_BYTES) ?: return null
            decodeAvatar(bytes)
        }

    private fun readBoundedBytes(stream: InputStream, maxBytes: Int): ByteArray? {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        var total = 0
        while (true) {
            val n = stream.read(buf)
            if (n < 0) break
            if (n == 0) continue
            total += n
            if (total > maxBytes) return null
            out.write(buf, 0, n)
        }
        return if (total == 0) null else out.toByteArray()
    }

    /** Decodes a contact photo scaled down by power-of-two sampling so huge originals stay crisp and safe. */
    private fun decodeAvatar(bytes: ByteArray): ImageBitmap? {
        if (bytes.isEmpty()) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val maxEdge = maxOf(bounds.outWidth, bounds.outHeight)
            if (maxEdge <= 0) return null
            var sample = 1
            while (maxEdge / sample > AVATAR_MAX_DIM) sample *= 2
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Queries Android's indexed ContactsContract.Data table once for synced WhatsApp
     * and WhatsApp Business rows. Streams cursor rows directly without intermediate Pair boxing.
     * Runs offline with READ_CONTACTS only (zero INTERNET).
     */
    fun loadWhatsAppIndex(context: Context, contacts: List<ContactItem>): WhatsAppIndex {
        if (!SystemState.isGranted(context, Manifest.permission.READ_CONTACTS)) return WhatsAppIndex.EMPTY
        val mimeTypes = WhatsAppLookup.WHATSAPP_MIMETYPES
        val placeholders = mimeTypes.joinToString(",") { "?" }
        val projection = arrayOf(
            ContactsContract.Data.CONTACT_ID,
            ContactsContract.Data.DATA1
        )
        return try {
            context.contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                projection,
                "${ContactsContract.Data.MIMETYPE} IN ($placeholders)",
                mimeTypes.toTypedArray(),
                null
            )?.use { cursor ->
                val idIndex = cursor.getColumnIndex(ContactsContract.Data.CONTACT_ID)
                val data1Index = cursor.getColumnIndex(ContactsContract.Data.DATA1)
                if (idIndex < 0 || data1Index < 0) return WhatsAppIndex.EMPTY
                streamWhatsAppIndex(cursor, idIndex, data1Index, contacts)
            } ?: WhatsAppIndex.EMPTY
        } catch (_: Exception) {
            WhatsAppIndex.EMPTY
        }
    }

    private fun streamWhatsAppIndex(
        cursor: Cursor,
        idIndex: Int,
        data1Index: Int,
        contacts: List<ContactItem>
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
                if (existing == null || digits.length > existing.length) {
                    last10[tail] = digits
                }
            }
        }

        while (cursor.moveToNext()) {
            val contactId = cursor.getLong(idIndex)
            if (contactId > 0L) waContactIds.add(contactId)
            val data1 = if (cursor.isNull(data1Index)) null else cursor.getString(data1Index)
            val digits = WhatsAppLookup.extractDigitsFromData1(data1) ?: continue
            if (contactId > 0L) parsedContactIds.add(contactId)
            addDigits(digits)
        }

        if (waContactIds.isEmpty()) return WhatsAppIndex.EMPTY

        val contactsById = HashMap<Long, MutableList<String>>()
        for (contact in contacts) {
            if (contact.contactId in waContactIds && contact.contactId !in parsedContactIds) {
                contactsById.getOrPut(contact.contactId) { mutableListOf() }.add(contact.number)
            }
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

    fun clearAvatarCache() = avatarCache.evictAll()
}
