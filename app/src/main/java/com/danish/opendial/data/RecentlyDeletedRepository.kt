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
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Version 1: initial schema.
    }

    fun getAll(): List<DeletedCall> {
        val result = mutableListOf<DeletedCall>()
        readableDatabase.query(
            TABLE,
            arrayOf("id", "number", "cached_name", "date", "duration", "type", "deleted_at"),
            null, null, null, null, "deleted_at DESC, id DESC"
        ).use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow("id")
            val numberIdx = cursor.getColumnIndexOrThrow("number")
            val nameIdx = cursor.getColumnIndexOrThrow("cached_name")
            val dateIdx = cursor.getColumnIndexOrThrow("date")
            val durIdx = cursor.getColumnIndexOrThrow("duration")
            val typeIdx = cursor.getColumnIndexOrThrow("type")
            val delIdx = cursor.getColumnIndexOrThrow("deleted_at")
            while (cursor.moveToNext()) {
                result.add(
                    DeletedCall(
                        id = cursor.getLong(idIdx),
                        number = cursor.getString(numberIdx).orEmpty(),
                        cachedName = cursor.getString(nameIdx),
                        date = cursor.getLong(dateIdx),
                        durationSec = cursor.getLong(durIdx),
                        type = cursor.getInt(typeIdx),
                        deletedAt = cursor.getLong(delIdx)
                    )
                )
            }
        }
        return result
    }

    fun insert(item: CallLogItem, deletedAt: Long = System.currentTimeMillis()): Long {
        val values = ContentValues().apply {
            put("number", item.number)
            put("cached_name", item.cachedName)
            put("date", item.date)
            put("duration", item.durationSec)
            put("type", item.type)
            put("deleted_at", deletedAt)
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
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE, null, null)
            items.forEach { item ->
                val values = ContentValues().apply {
                    put("number", item.number)
                    put("cached_name", item.cachedName)
                    put("date", item.date)
                    put("duration", item.durationSec)
                    put("type", item.type)
                    put("deleted_at", item.deletedAt)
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
        private const val DB_VERSION = 1
        private const val TABLE = "deleted_calls"

        @Volatile
        private var instance: RecentlyDeletedRepository? = null

        fun get(context: Context): RecentlyDeletedRepository =
            instance ?: synchronized(this) {
                instance ?: RecentlyDeletedRepository(context.applicationContext).also { instance = it }
            }
    }
}
