package com.danish.opendial.data

import android.Manifest
import android.content.Context
import android.provider.CallLog
import com.danish.opendial.util.SystemState

object CallLogRepository {

    fun loadCallLog(context: Context, limit: Int = 300): List<CallLogItem> {
        if (!SystemState.isGranted(context, Manifest.permission.READ_CALL_LOG)) return emptyList()
        val result = mutableListOf<CallLogItem>()
        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.NUMBER,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION,
            CallLog.Calls.TYPE,
            CallLog.Calls.GEOCODED_LOCATION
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
}
