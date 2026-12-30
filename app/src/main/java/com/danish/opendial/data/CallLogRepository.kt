package com.danish.opendial.data

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.database.ContentObserver
import android.net.Uri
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

    fun loadCallLog(context: Context, limit: Int = 500): List<CallLogItem> =
        loadCallLogResult(context, limit).items

    fun loadCallLogResult(context: Context, limit: Int = 500): CallLogResult {
        if (!SystemState.isGranted(context, Manifest.permission.READ_CALL_LOG)) {
            return CallLogResult(emptyList(), CallLogAccess.NO_PERMISSION)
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
        } catch (_: SecurityException) {
            return CallLogResult(emptyList(), CallLogAccess.RESTRICTED)
        } catch (_: Exception) {
            return CallLogResult(emptyList(), CallLogAccess.RESTRICTED)
        }
        return CallLogResult(result, CallLogAccess.OK)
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
