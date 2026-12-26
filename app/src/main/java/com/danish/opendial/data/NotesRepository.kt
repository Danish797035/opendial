package com.danish.opendial.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.danish.opendial.util.PhoneUtils

class NotesRepository private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_NOTES (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                number TEXT NOT NULL DEFAULT '',
                name TEXT NOT NULL DEFAULT '',
                note TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                reminder_at INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE $TABLE_NOTES ADD COLUMN reminder_at INTEGER NOT NULL DEFAULT 0")
        }
    }

    fun getAll(): List<Note> {
        val result = mutableListOf<Note>()
        readableDatabase.query(
            TABLE_NOTES,
            arrayOf("id", "number", "name", "note", "created_at", "reminder_at"),
            null,
            null,
            null,
            null,
            "created_at DESC, id DESC"
        ).use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow("id")
            val numberIndex = cursor.getColumnIndexOrThrow("number")
            val nameIndex = cursor.getColumnIndexOrThrow("name")
            val noteIndex = cursor.getColumnIndexOrThrow("note")
            val createdIndex = cursor.getColumnIndexOrThrow("created_at")
            val reminderIndex = cursor.getColumnIndexOrThrow("reminder_at")
            while (cursor.moveToNext()) {
                result.add(
                    Note(
                        id = cursor.getLong(idIndex),
                        number = cursor.getString(numberIndex).orEmpty(),
                        name = cursor.getString(nameIndex).orEmpty(),
                        text = cursor.getString(noteIndex).orEmpty(),
                        createdAt = cursor.getLong(createdIndex),
                        reminderAt = cursor.getLong(reminderIndex)
                    )
                )
            }
        }
        return result
    }

    /** Newest note attached to a phone number (normalised match), if any. */
    fun getForNumber(rawNumber: String): Note? {
        val key = PhoneUtils.normalize(rawNumber)
        if (key.isEmpty()) return null
        return getAll().firstOrNull { PhoneUtils.normalize(it.number) == key }
    }

    fun insert(
        number: String,
        name: String,
        text: String,
        createdAt: Long = System.currentTimeMillis(),
        reminderAt: Long = 0L
    ): Long {
        val values = ContentValues().apply {
            put("number", number.trim())
            put("name", name.trim())
            put("note", text.trim())
            put("created_at", createdAt)
            put("reminder_at", reminderAt)
        }
        return writableDatabase.insertOrThrow(TABLE_NOTES, null, values)
    }

    fun update(id: Long, number: String, name: String, text: String, reminderAt: Long = 0L) {
        val values = ContentValues().apply {
            put("number", number.trim())
            put("name", name.trim())
            put("note", text.trim())
            put("reminder_at", reminderAt)
        }
        writableDatabase.update(TABLE_NOTES, values, "id = ?", arrayOf(id.toString()))
    }

    fun delete(id: Long) {
        writableDatabase.delete(TABLE_NOTES, "id = ?", arrayOf(id.toString()))
    }

    fun replaceAll(notes: List<Note>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_NOTES, null, null)
            notes.forEach { note ->
                val values = ContentValues().apply {
                    put("number", note.number.trim())
                    put("name", note.name.trim())
                    put("note", note.text.trim())
                    put("created_at", note.createdAt)
                    put("reminder_at", note.reminderAt)
                }
                db.insertOrThrow(TABLE_NOTES, null, values)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    companion object {
        private const val DB_NAME = "opendial.db"
        private const val DB_VERSION = 2
        private const val TABLE_NOTES = "notes"

        @Volatile
        private var instance: NotesRepository? = null

        fun get(context: Context): NotesRepository =
            instance ?: synchronized(this) {
                instance ?: NotesRepository(context.applicationContext).also { instance = it }
            }
    }
}
