package com.danish.opendial.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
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

object ContactsRepository {

    private val avatarCache = LruCache<Long, ImageBitmap>(64)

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
                val idIndex = cursor.getColumnIndexOrThrow(Phone.CONTACT_ID)
                val nameIndex = cursor.getColumnIndexOrThrow(Phone.DISPLAY_NAME)
                val numberIndex = cursor.getColumnIndexOrThrow(Phone.NUMBER)
                while (cursor.moveToNext()) {
                    val contactId = cursor.getLong(idIndex)
                    val number = cursor.getString(numberIndex)?.trim().orEmpty()
                    if (number.isEmpty()) continue
                    val name = cursor.getString(nameIndex)?.trim().orEmpty().ifEmpty { number }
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
        return loadContacts(context).firstOrNull { it.normalized == key }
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
            // Beta v2.1.30-beta.9: preferHighRes = true returns the full-size contact photo
            // (or the largest available) instead of the tiny thumbnail that looked blurry.
            ContactsContract.Contacts.openContactPhotoInputStream(
                context.contentResolver,
                contactUri,
                true
            )?.use { stream ->
                val image = decodeAvatar(stream.readBytes()) ?: return null
                avatarCache.put(contactId, image)
                image
            }
        } catch (_: Exception) {
            null
        }
    }

    /** Largest decoded avatar edge kept in memory; big enough for HD caller/contact rings at 3x. */
    private const val AVATAR_MAX_DIM = 1024

    /** Decodes a contact photo scaled down by power-of-two sampling so huge originals stay HD but safe. */
    private fun decodeAvatar(bytes: ByteArray): ImageBitmap? {
        if (bytes.isEmpty()) return null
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
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
    }

    fun clearAvatarCache() = avatarCache.evictAll()
}
