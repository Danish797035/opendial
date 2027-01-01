package com.danish.opendial.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/** Local recycle bin for call log entries deleted from the Recents tab. */
class RecentlyDeletedRepository private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    data class DeletedCall(
        val id: Long,
        val number: String,
        val cachedName: String?,
        val date: Long,
        val durationSec: Long,
        val type: Int,
        val deletedAt: Long
    )

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                number TEXT NOT NULL,
                cached_name TEXT,
                date INTEGER NOT NULL,
                duration INTEGER NOT NULL,
                type INTEGER NOT NULL,
                deleted_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        createIndexes(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            createIndexes(db)
        }
    }

    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Keep existing data intact instead of crashing when reverting to an older build.
    }

    private fun createIndexes(db: SQLiteDatabase) {
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_deleted_calls_deleted_at ON $TABLE(deleted_at DESC)")
    }

    fun getAll(): List<DeletedCall> {
        val result = mutableListOf<DeletedCall>()
        readableDatabase.query(
            TABLE,
            arrayOf("id", "number", "cached_name", "date", "duration", "type", "deleted_at"),
            null, null, null, null, "deleted_at DESC, id DESC"
        ).use { cursor ->
            val idIdx = cursor.getColumnIndex("id")
            val numberIdx = cursor.getColumnIndex("number")
            val nameIdx = cursor.getColumnIndex("cached_name")
            val dateIdx = cursor.getColumnIndex("date")
            val durIdx = cursor.getColumnIndex("duration")
            val typeIdx = cursor.getColumnIndex("type")
            val delIdx = cursor.getColumnIndex("deleted_at")
            if (idIdx < 0 || numberIdx < 0) return emptyList()
            while (cursor.moveToNext()) {
                result.add(
                    DeletedCall(
                        id = cursor.getLong(idIdx),
                        number = cursor.getString(numberIdx).orEmpty(),
                        cachedName = if (nameIdx >= 0 && !cursor.isNull(nameIdx)) cursor.getString(nameIdx) else null,
                        date = if (dateIdx >= 0) cursor.getLong(dateIdx) else 0L,
                        durationSec = if (durIdx >= 0) cursor.getLong(durIdx) else 0L,
                        type = if (typeIdx >= 0) cursor.getInt(typeIdx) else 0,
                        deletedAt = if (delIdx >= 0) cursor.getLong(delIdx) else 0L
                    )
                )
            }
        }
        return result
    }

    fun insert(item: CallLogItem, deletedAt: Long = System.currentTimeMillis()): Long {
        val now = System.currentTimeMillis().coerceAtLeast(0L)
        val values = ContentValues().apply {
            put("number", item.number.trim().take(MAX_NUMBER_LEN))
            put("cached_name", item.cachedName?.trim()?.take(MAX_NAME_LEN)?.takeIf { it.isNotEmpty() && it != "null" })
            put("date", item.date.coerceAtLeast(0L))
            put("duration", item.durationSec.coerceAtLeast(0L))
            put("type", item.type)
            put("deleted_at", deletedAt.coerceIn(0L, now))
        }
        return writableDatabase.insertOrThrow(TABLE, null, values)
    }

    fun delete(id: Long) {
        writableDatabase.delete(TABLE, "id = ?", arrayOf(id.toString()))
    }

    fun clear() {
        writableDatabase.delete(TABLE, null, null)
    }

    fun replaceAll(items: List<DeletedCall>) {
        val now = System.currentTimeMillis().coerceAtLeast(0L)
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE, null, null)
            items.forEach { item ->
                val values = ContentValues().apply {
                    put("number", item.number.trim().take(MAX_NUMBER_LEN))
                    put(
                        "cached_name",
                        item.cachedName?.trim()?.take(MAX_NAME_LEN)?.takeIf { it.isNotEmpty() && it != "null" }
                    )
                    put("date", item.date.coerceAtLeast(0L))
                    put("duration", item.durationSec.coerceAtLeast(0L))
                    put("type", item.type)
                    put("deleted_at", item.deletedAt.coerceIn(0L, now))
                }
                db.insertOrThrow(TABLE, null, values)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    companion object {
        private const val DB_NAME = "opendial_deleted.db"
        private const val DB_VERSION = 2
        private const val TABLE = "deleted_calls"
        const val MAX_NUMBER_LEN = 64
        const val MAX_NAME_LEN = 120

        @Volatile
        private var instance: RecentlyDeletedRepository? = null

        fun get(context: Context): RecentlyDeletedRepository =
            instance ?: synchronized(this) {
                instance ?: RecentlyDeletedRepository(context.applicationContext).also { instance = it }
            }
    }
}
