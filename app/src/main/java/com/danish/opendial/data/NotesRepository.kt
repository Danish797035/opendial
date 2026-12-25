package com.danish.opendial.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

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
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Schema version 1: no migrations yet.
    }

    fun getAll(): List<Note> {
        val result = mutableListOf<Note>()
        readableDatabase.query(
            TABLE_NOTES,
            arrayOf("id", "number", "name", "note", "created_at"),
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
            while (cursor.moveToNext()) {
                result.add(
                    Note(
                        id = cursor.getLong(idIndex),
                        number = cursor.getString(numberIndex).orEmpty(),
                        name = cursor.getString(nameIndex).orEmpty(),
                        text = cursor.getString(noteIndex).orEmpty(),
                        createdAt = cursor.getLong(createdIndex)
                    )
                )
            }
        }
        return result
    }

    fun insert(number: String, name: String, text: String, createdAt: Long = System.currentTimeMillis()): Long {
        val values = ContentValues().apply {
            put("number", number.trim())
            put("name", name.trim())
            put("note", text.trim())
            put("created_at", createdAt)
        }
        return writableDatabase.insertOrThrow(TABLE_NOTES, null, values)
    }

    fun update(id: Long, number: String, name: String, text: String) {
        val values = ContentValues().apply {
            put("number", number.trim())
            put("name", name.trim())
            put("note", text.trim())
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
        private const val DB_VERSION = 1
        private const val TABLE_NOTES = "notes"

        @Volatile
        private var instance: NotesRepository? = null

        fun get(context: Context): NotesRepository =
            instance ?: synchronized(this) {
                instance ?: NotesRepository(context.applicationContext).also { instance = it }
            }
    }
}
