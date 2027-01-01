package com.danish.opendial.data

import android.Manifest
import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.database.ContentObserver
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.CallLog
import com.danish.opendial.util.PhoneUtils
import com.danish.opendial.util.SystemState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest

/** Result of a call-log read, keeping "no permission", "restricted" and "empty log" separate. */
enum class CallLogAccess { OK, NO_PERMISSION, RESTRICTED }

data class CallLogResult(
    val items: List<CallLogItem>,
    val access: CallLogAccess
) {
    val hasPermission: Boolean get() = access != CallLogAccess.NO_PERMISSION
    val isRestricted: Boolean get() = access == CallLogAccess.RESTRICTED
}

object CallLogRepository {

    private val DIALABLE_NUMBER_REGEX = Regex("^[+0-9*#()\\- ,;]{1,64}$")
    private val CONTROL_AND_BIDI_REGEX = Regex("[\\p{Cntrl}\\u200E\\u200F\\u202A-\\u202E\\u2066-\\u2069]")

    fun loadCallLog(context: Context, limit: Int = 500): List<CallLogItem> =
        loadCallLogResult(context, limit).items

    fun loadCallLogResult(context: Context, limit: Int = 500): CallLogResult {
        if (!SystemState.isGranted(context, Manifest.permission.READ_CALL_LOG)) {
            return CallLogResult(emptyList(), CallLogAccess.NO_PERMISSION)
        }
        if (limit <= 0) {
            return CallLogResult(emptyList(), CallLogAccess.OK)
        }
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
            queryCallLogCursor(context.contentResolver, projection, limit)?.use { cursor ->
                val idIndex = cursor.getColumnIndex(CallLog.Calls._ID)
                val numberIndex = cursor.getColumnIndex(CallLog.Calls.NUMBER)
                if (idIndex < 0 || numberIndex < 0) {
                    return CallLogResult(emptyList(), CallLogAccess.RESTRICTED)
                }
                val nameIndex = cursor.getColumnIndex(CallLog.Calls.CACHED_NAME)
                val dateIndex = cursor.getColumnIndex(CallLog.Calls.DATE)
                val durationIndex = cursor.getColumnIndex(CallLog.Calls.DURATION)
                val typeIndex = cursor.getColumnIndex(CallLog.Calls.TYPE)
                val locationIndex = cursor.getColumnIndex(CallLog.Calls.GEOCODED_LOCATION)
                val accountIndex = cursor.getColumnIndex(CallLog.Calls.PHONE_ACCOUNT_ID)
                while (cursor.moveToNext() && result.size < limit) {
                    result.add(
                        CallLogItem(
                            id = cursor.getLong(idIndex),
                            number = cursor.getString(numberIndex)?.trim().orEmpty(),
                            cachedName = if (nameIndex >= 0) {
                                cursor.getString(nameIndex)?.trim()?.takeIf { it.isNotEmpty() }
                            } else null,
                            date = if (dateIndex >= 0) cursor.getLong(dateIndex) else 0L,
                            durationSec = if (durationIndex >= 0) cursor.getLong(durationIndex) else 0L,
                            type = if (typeIndex >= 0) cursor.getInt(typeIndex) else CallLog.Calls.INCOMING_TYPE,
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
        } catch (_: SecurityException) {
            return CallLogResult(emptyList(), CallLogAccess.RESTRICTED)
        } catch (_: Exception) {
            return CallLogResult(emptyList(), CallLogAccess.RESTRICTED)
        }
        return CallLogResult(result, CallLogAccess.OK)
    }

    private fun queryCallLogCursor(
        resolver: ContentResolver,
        projection: Array<String>,
        limit: Int
    ): Cursor? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val args = Bundle().apply {
                putInt(ContentResolver.QUERY_ARG_LIMIT, limit)
                putStringArray(
                    ContentResolver.QUERY_ARG_SORT_COLUMNS,
                    arrayOf(CallLog.Calls.DATE)
                )
                putInt(
                    ContentResolver.QUERY_ARG_SORT_DIRECTION,
                    ContentResolver.QUERY_SORT_DIRECTION_DESCENDING
                )
            }
            try {
                return resolver.query(CallLog.Calls.CONTENT_URI, projection, args, null)
            } catch (e: SecurityException) {
                throw e
            } catch (_: IllegalArgumentException) {
                // Fall back to the legacy sortOrder query for OEM providers that reject Bundle args.
            }
        }
        return resolver.query(
            CallLog.Calls.CONTENT_URI,
            projection,
            null,
            null,
            "${CallLog.Calls.DATE} DESC"
        )
    }

    /**
     * Live call-log stream: registers a ContentObserver on CallLog.Calls.CONTENT_URI and
     * re-queries off the main thread whenever the system call log changes. The observer is
     * unregistered when the collector's lifecycle scope is cancelled.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeCallLog(context: Context, limit: Int = 500): Flow<CallLogResult> {
        val app = context.applicationContext
        return callbackFlow {
            val resolver = app.contentResolver
            val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    trySend(Unit)
                }

                override fun onChange(selfChange: Boolean, uri: Uri?) {
                    trySend(Unit)
                }
            }
            try {
                resolver.registerContentObserver(CallLog.Calls.CONTENT_URI, true, observer)
            } catch (_: Exception) {
                // Permission revoked or provider unavailable: let the query report the state.
                trySend(Unit)
                close()
                return@callbackFlow
            }
            trySend(Unit)
            awaitClose {
                try {
                    resolver.unregisterContentObserver(observer)
                } catch (_: Exception) {
                }
            }
        }.mapLatest {
            loadCallLogResult(app, limit)
        }.flowOn(Dispatchers.IO)
    }

    fun loadForNumber(context: Context, rawNumber: String, limit: Int = 100): List<CallLogItem> {
        if (limit <= 0) return emptyList()
        val key = PhoneUtils.normalize(rawNumber)
        if (key.isEmpty()) return emptyList()
        return loadCallLog(context, 1000).filter { PhoneUtils.normalize(it.number) == key }.take(limit)
    }

    /** Deletes one entry from the system call log. The default dialer role (or WRITE_CALL_LOG) is required. */
    fun deleteFromSystem(context: Context, id: Long): Boolean {
        if (id < 0L) return false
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

    /** Re-inserts a previously deleted or restored call into the system call log with bounds and dedup checks. */
    fun restoreToSystem(context: Context, call: RecentlyDeletedRepository.DeletedCall): Boolean {
        if (!SystemState.isDefaultDialer(context) &&
            !SystemState.isGranted(context, Manifest.permission.WRITE_CALL_LOG)
        ) return false
        val safeNumber = call.number.trim()
        if (safeNumber.isEmpty() || safeNumber.length > 64 || !DIALABLE_NUMBER_REGEX.matches(safeNumber)) {
            return false
        }
        val now = System.currentTimeMillis().coerceAtLeast(1L)
        if (call.date <= 0L) return false
        val safeDate = call.date.coerceIn(1L, now)
        if (!isValidCallType(call.type)) return false
        val safeDuration = call.durationSec.coerceIn(0L, 86_400L * 7L)
        val safeName = call.cachedName
            ?.let { CONTROL_AND_BIDI_REGEX.replace(it, "") }
            ?.trim()
            ?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
            ?.take(120)

        if (callLogEntryExists(context, safeNumber, safeDate, safeDuration, call.type)) {
            return false
        }

        return try {
            val values = ContentValues().apply {
                put(CallLog.Calls.NUMBER, safeNumber)
                if (safeName != null) {
                    put(CallLog.Calls.CACHED_NAME, safeName)
                }
                put(CallLog.Calls.DATE, safeDate)
                put(CallLog.Calls.DURATION, safeDuration)
                put(CallLog.Calls.TYPE, call.type)
                put(CallLog.Calls.NEW, 0)
            }
            context.contentResolver.insert(CallLog.Calls.CONTENT_URI, values) != null
        } catch (_: Exception) {
            false
        }
    }

    private fun isValidCallType(type: Int): Boolean = when (type) {
        CallLog.Calls.INCOMING_TYPE,
        CallLog.Calls.OUTGOING_TYPE,
        CallLog.Calls.MISSED_TYPE,
        CallLog.Calls.REJECTED_TYPE,
        CallLog.Calls.BLOCKED_TYPE,
        CallLog.Calls.VOICEMAIL_TYPE -> true
        else -> Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1 &&
            type == CallLog.Calls.ANSWERED_EXTERNALLY_TYPE
    }

    private fun callLogEntryExists(
        context: Context,
        number: String,
        date: Long,
        durationSec: Long,
        type: Int
    ): Boolean {
        if (!SystemState.isGranted(context, Manifest.permission.READ_CALL_LOG)) return false
        val targetNorm = PhoneUtils.normalize(number).ifEmpty { number }
        return try {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                arrayOf(CallLog.Calls.NUMBER),
                "${CallLog.Calls.DATE} = ? AND ${CallLog.Calls.DURATION} = ? AND ${CallLog.Calls.TYPE} = ?",
                arrayOf(date.toString(), durationSec.toString(), type.toString()),
                null
            )?.use { cursor ->
                val numIdx = cursor.getColumnIndex(CallLog.Calls.NUMBER)
                if (numIdx < 0) return false
                while (cursor.moveToNext()) {
                    val existing = cursor.getString(numIdx)?.trim().orEmpty()
                    val existingNorm = PhoneUtils.normalize(existing).ifEmpty { existing }
                    if (existingNorm == targetNorm) return true
                }
                false
            } ?: false
        } catch (_: Exception) {
            false
        }
    }
}
