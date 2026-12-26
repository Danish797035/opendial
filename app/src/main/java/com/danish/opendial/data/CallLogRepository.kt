package com.danish.opendial.data

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.provider.CallLog
import com.danish.opendial.util.PhoneUtils
import com.danish.opendial.util.SystemState

object CallLogRepository {

    fun loadCallLog(context: Context, limit: Int = 500): List<CallLogItem> {
        if (!SystemState.isGranted(context, Manifest.permission.READ_CALL_LOG)) return emptyList()
        val result = mutableListOf<CallLogItem>()
        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.NUMBER,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION,
            CallLog.Calls.TYPE,
            CallLog.Calls.GEOCODED_LOCATION,
            CallLog.Calls.PHONE_ACCOUNT_ID
        )
        try {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                projection,
                null,
                null,
                "${CallLog.Calls.DATE} DESC"
            )?.use { cursor ->
                val idIndex = cursor.getColumnIndexOrThrow(CallLog.Calls._ID)
                val numberIndex = cursor.getColumnIndexOrThrow(CallLog.Calls.NUMBER)
                val nameIndex = cursor.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME)
                val dateIndex = cursor.getColumnIndexOrThrow(CallLog.Calls.DATE)
                val durationIndex = cursor.getColumnIndexOrThrow(CallLog.Calls.DURATION)
                val typeIndex = cursor.getColumnIndexOrThrow(CallLog.Calls.TYPE)
                val locationIndex = cursor.getColumnIndex(CallLog.Calls.GEOCODED_LOCATION)
                val accountIndex = cursor.getColumnIndex(CallLog.Calls.PHONE_ACCOUNT_ID)
                while (cursor.moveToNext() && result.size < limit) {
                    result.add(
                        CallLogItem(
                            id = cursor.getLong(idIndex),
                            number = cursor.getString(numberIndex)?.trim().orEmpty(),
                            cachedName = cursor.getString(nameIndex)?.trim()?.takeIf { it.isNotEmpty() },
                            date = cursor.getLong(dateIndex),
                            durationSec = cursor.getLong(durationIndex),
                            type = cursor.getInt(typeIndex),
                            location = if (locationIndex >= 0) {
                                cursor.getString(locationIndex)?.trim()?.takeIf { it.isNotEmpty() }
                            } else null,
                            viaNumber = if (accountIndex >= 0) {
                                cursor.getString(accountIndex)?.trim()?.takeIf { it.isNotEmpty() }
                            } else null
                        )
                    )
                }
            }
        } catch (_: Exception) {
            return emptyList()
        }
        return result
    }

    fun loadForNumber(context: Context, rawNumber: String, limit: Int = 100): List<CallLogItem> {
        val key = PhoneUtils.normalize(rawNumber)
        if (key.isEmpty()) return emptyList()
        return loadCallLog(context, 1000).filter { PhoneUtils.normalize(it.number) == key }.take(limit)
    }

    /** Deletes one entry from the system call log. The default dialer role (or WRITE_CALL_LOG) is required. */
    fun deleteFromSystem(context: Context, id: Long): Boolean {
        if (!SystemState.isDefaultDialer(context) &&
            !SystemState.isGranted(context, Manifest.permission.WRITE_CALL_LOG)
        ) return false
        return try {
            context.contentResolver.delete(
                CallLog.Calls.CONTENT_URI,
                "${CallLog.Calls._ID} = ?",
                arrayOf(id.toString())
            ) > 0
        } catch (_: Exception) {
            false
        }
    }

    /** Re-inserts a previously deleted call into the system call log. */
    fun restoreToSystem(context: Context, call: RecentlyDeletedRepository.DeletedCall): Boolean {
        if (!SystemState.isDefaultDialer(context) &&
            !SystemState.isGranted(context, Manifest.permission.WRITE_CALL_LOG)
        ) return false
        return try {
            val values = ContentValues().apply {
                put(CallLog.Calls.NUMBER, call.number)
                put(CallLog.Calls.DATE, call.date)
                put(CallLog.Calls.DURATION, call.durationSec)
                put(CallLog.Calls.TYPE, call.type)
                put(CallLog.Calls.NEW, 1)
            }
            context.contentResolver.insert(CallLog.Calls.CONTENT_URI, values) != null
        } catch (_: Exception) {
            false
        }
    }
}
