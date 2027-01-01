package com.danish.opendial.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.danish.opendial.util.CallbackReminder
import com.danish.opendial.util.CallbackReminderLogic

class CallbackReminderRepository private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_CALLBACKS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                number TEXT NOT NULL DEFAULT '',
                normalized_number TEXT NOT NULL DEFAULT '',
                name TEXT NOT NULL DEFAULT '',
                remind_at INTEGER NOT NULL DEFAULT 0,
                status TEXT NOT NULL DEFAULT '${CallbackReminder.STATUS_PENDING}',
                missed_count INTEGER NOT NULL DEFAULT 1,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_callbacks_normalized ON $TABLE_CALLBACKS(normalized_number)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_callbacks_status ON $TABLE_CALLBACKS(status)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Version 1 schema.
    }

    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Keep existing callback reminders intact when reverting to an older build.
    }

    fun getAll(): List<CallbackReminder> {
        val result = mutableListOf<CallbackReminder>()
        readableDatabase.query(
            TABLE_CALLBACKS,
            COLUMNS,
            null,
            null,
            null,
            null,
            "remind_at ASC, created_at DESC, id DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                readRow(cursor)?.let(result::add)
            }
        }
        return result
    }

    fun getPending(): List<CallbackReminder> {
        val result = mutableListOf<CallbackReminder>()
        readableDatabase.query(
            TABLE_CALLBACKS,
            COLUMNS,
            "status = ?",
            arrayOf(CallbackReminder.STATUS_PENDING),
            null,
            null,
            "remind_at ASC, id DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                readRow(cursor)?.let(result::add)
            }
        }
        return result
    }

    fun getById(id: Long): CallbackReminder? {
        if (id <= 0L) return null
        readableDatabase.query(
            TABLE_CALLBACKS,
            COLUMNS,
            "id = ?",
            arrayOf(id.toString()),
            null,
            null,
            null,
            "1"
        ).use { cursor ->
            return if (cursor.moveToFirst()) readRow(cursor) else null
        }
    }

    fun upsertReminder(
        number: String,
        name: String,
        remindAt: Long,
        missedCount: Int = 1
    ): Long {
        val cleanNumber = number.trim().take(MAX_NUMBER_LEN)
        val normalized = CallbackReminderLogic.normalizeNumber(cleanNumber)
        if (cleanNumber.isEmpty() || normalized.isEmpty()) return -1L
        val cleanName = name.trim().take(MAX_NAME_LEN)
        val safeRemindAt = remindAt.coerceAtLeast(0L)
        val safeMissed = missedCount.coerceAtLeast(1)
        val now = System.currentTimeMillis()

        val db = writableDatabase
        db.beginTransaction()
        try {
            var existingId = -1L
            var existingName = ""
            var existingMissed = 1
            val duplicateIds = mutableListOf<Long>()
            db.query(
                TABLE_CALLBACKS,
                arrayOf("id", "name", "missed_count"),
                "normalized_number = ? AND status = ?",
                arrayOf(normalized, CallbackReminder.STATUS_PENDING),
                null,
                null,
                "created_at DESC, id DESC"
            ).use { cursor ->
                val idIdx = cursor.getColumnIndex("id")
                val nameIdx = cursor.getColumnIndex("name")
                val missedIdx = cursor.getColumnIndex("missed_count")
                while (idIdx >= 0 && cursor.moveToNext()) {
                    val rowId = cursor.getLong(idIdx)
                    if (existingId < 0L) {
                        existingId = rowId
                        if (nameIdx >= 0) existingName = cursor.getString(nameIdx).orEmpty()
                        if (missedIdx >= 0) existingMissed = cursor.getInt(missedIdx).coerceAtLeast(1)
                    } else {
                        duplicateIds.add(rowId)
                    }
                }
            }

            val finalId = if (existingId > 0L) {
                val values = ContentValues().apply {
                    put("number", cleanNumber)
                    put("normalized_number", normalized)
                    put("name", cleanName.ifBlank { existingName }.take(MAX_NAME_LEN))
                    put("remind_at", safeRemindAt)
                    put("status", CallbackReminder.STATUS_PENDING)
                    put("missed_count", maxOf(existingMissed, safeMissed))
                    put("created_at", now)
                }
                db.update(TABLE_CALLBACKS, values, "id = ?", arrayOf(existingId.toString()))
                duplicateIds.forEach { dupId ->
                    db.delete(TABLE_CALLBACKS, "id = ?", arrayOf(dupId.toString()))
                }
                existingId
            } else {
                val values = ContentValues().apply {
                    put("number", cleanNumber)
                    put("normalized_number", normalized)
                    put("name", cleanName)
                    put("remind_at", safeRemindAt)
                    put("status", CallbackReminder.STATUS_PENDING)
                    put("missed_count", safeMissed)
                    put("created_at", now)
                }
                db.insertOrThrow(TABLE_CALLBACKS, null, values)
            }
            db.setTransactionSuccessful()
            return finalId
        } finally {
            db.endTransaction()
        }
    }

    fun snooze(id: Long, newRemindAt: Long): Boolean {
        if (id <= 0L) return false
        val values = ContentValues().apply {
            put("remind_at", newRemindAt.coerceAtLeast(0L))
            put("status", CallbackReminder.STATUS_PENDING)
        }
        val updated = writableDatabase.update(
            TABLE_CALLBACKS,
            values,
            "id = ? AND status = ?",
            arrayOf(id.toString(), CallbackReminder.STATUS_PENDING)
        )
        return updated > 0
    }

    fun markDone(id: Long): Boolean {
        if (id <= 0L) return false
        val values = ContentValues().apply {
            put("status", CallbackReminder.STATUS_DONE)
            put("created_at", System.currentTimeMillis())
        }
        val updated = writableDatabase.update(
            TABLE_CALLBACKS,
            values,
            "id = ?",
            arrayOf(id.toString())
        )
        return updated > 0
    }

    /**
     * Marks all PENDING reminders matching [rawNumber] as DONE and returns their IDs
     * so callers can cancel pending alarms and notifications.
     */
    fun markDoneForNumber(rawNumber: String): List<Long> {
        val normalized = CallbackReminderLogic.normalizeNumber(rawNumber.trim())
        if (normalized.isEmpty()) return emptyList()
        val now = System.currentTimeMillis()
        val affectedIds = mutableListOf<Long>()
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.query(
                TABLE_CALLBACKS,
                arrayOf("id"),
                "normalized_number = ? AND status = ?",
                arrayOf(normalized, CallbackReminder.STATUS_PENDING),
                null,
                null,
                null
            ).use { cursor ->
                val idIdx = cursor.getColumnIndex("id")
                while (idIdx >= 0 && cursor.moveToNext()) {
                    affectedIds.add(cursor.getLong(idIdx))
                }
            }
            if (affectedIds.isNotEmpty()) {
                val values = ContentValues().apply {
                    put("status", CallbackReminder.STATUS_DONE)
                    put("created_at", now)
                }
                db.update(
                    TABLE_CALLBACKS,
                    values,
                    "normalized_number = ? AND status = ?",
                    arrayOf(normalized, CallbackReminder.STATUS_PENDING)
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return affectedIds
    }

    fun delete(id: Long) {
        if (id <= 0L) return
        writableDatabase.delete(TABLE_CALLBACKS, "id = ?", arrayOf(id.toString()))
    }

    private fun readRow(cursor: Cursor): CallbackReminder? {
        val idIdx = cursor.getColumnIndex("id")
        val numberIdx = cursor.getColumnIndex("number")
        val normalizedIdx = cursor.getColumnIndex("normalized_number")
        val nameIdx = cursor.getColumnIndex("name")
        val remindAtIdx = cursor.getColumnIndex("remind_at")
        val statusIdx = cursor.getColumnIndex("status")
        val missedIdx = cursor.getColumnIndex("missed_count")
        val createdIdx = cursor.getColumnIndex("created_at")
        if (idIdx < 0 || numberIdx < 0) return null
        return CallbackReminder(
            id = cursor.getLong(idIdx),
            number = cursor.getString(numberIdx).orEmpty(),
            normalizedNumber = if (normalizedIdx >= 0) cursor.getString(normalizedIdx).orEmpty() else "",
            name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else "",
            remindAt = if (remindAtIdx >= 0) cursor.getLong(remindAtIdx) else 0L,
            status = if (statusIdx >= 0) cursor.getString(statusIdx).orEmpty().ifBlank { CallbackReminder.STATUS_PENDING }
            else CallbackReminder.STATUS_PENDING,
            missedCount = if (missedIdx >= 0) cursor.getInt(missedIdx).coerceAtLeast(1) else 1,
            createdAt = if (createdIdx >= 0) cursor.getLong(createdIdx) else 0L
        )
    }

    companion object {
        private const val DB_NAME = "opendial_callbacks.db"
        private const val DB_VERSION = 1
        private const val TABLE_CALLBACKS = "callback_reminders"
        const val MAX_NUMBER_LEN = 64
        const val MAX_NAME_LEN = 120

        private val COLUMNS = arrayOf(
            "id",
            "number",
            "normalized_number",
            "name",
            "remind_at",
            "status",
            "missed_count",
            "created_at"
        )

        @Volatile
        private var instance: CallbackReminderRepository? = null

        fun get(context: Context): CallbackReminderRepository =
            instance ?: synchronized(this) {
                instance ?: CallbackReminderRepository(context.applicationContext).also { instance = it }
            }
    }
}
