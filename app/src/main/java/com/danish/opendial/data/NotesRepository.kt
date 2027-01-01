package com.danish.opendial.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.danish.opendial.util.NoteReminders
import com.danish.opendial.util.PhoneUtils

class NotesRepository private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    private val appContext = context.applicationContext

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
        createIndexes(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE $TABLE_NOTES ADD COLUMN reminder_at INTEGER NOT NULL DEFAULT 0")
        }
        if (oldVersion < 3) {
            createIndexes(db)
        }
    }

    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Keep existing data intact instead of crashing when reverting to an older build.
    }

    private fun createIndexes(db: SQLiteDatabase) {
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_notes_number ON $TABLE_NOTES(number)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_notes_created_at ON $TABLE_NOTES(created_at DESC)")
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
            val idIndex = cursor.getColumnIndex("id")
            val numberIndex = cursor.getColumnIndex("number")
            val nameIndex = cursor.getColumnIndex("name")
            val noteIndex = cursor.getColumnIndex("note")
            val createdIndex = cursor.getColumnIndex("created_at")
            val reminderIndex = cursor.getColumnIndex("reminder_at")
            if (idIndex < 0 || noteIndex < 0) return emptyList()
            while (cursor.moveToNext()) {
                result.add(
                    Note(
                        id = cursor.getLong(idIndex),
                        number = if (numberIndex >= 0) cursor.getString(numberIndex).orEmpty() else "",
                        name = if (nameIndex >= 0) cursor.getString(nameIndex).orEmpty() else "",
                        text = cursor.getString(noteIndex).orEmpty(),
                        createdAt = if (createdIndex >= 0) cursor.getLong(createdIndex) else 0L,
                        reminderAt = if (reminderIndex >= 0) cursor.getLong(reminderIndex) else 0L
                    )
                )
            }
        }
        return result
    }

    /** Newest note attached to a phone number (indexed exact match first, then normalised match). */
    fun getForNumber(rawNumber: String): Note? {
        val trimmed = rawNumber.trim()
        val key = PhoneUtils.normalize(trimmed)
        if (key.isEmpty()) return null

        // Fast indexed path for exact matches on trimmed or normalised number.
        val exact = querySingleNote(
            selection = "number = ? OR number = ?",
            selectionArgs = arrayOf(trimmed, key)
        )
        if (exact != null) return exact

        // Fallback: scan only (id, number) columns so large note bodies never bloat CursorWindow.
        val matchedId = readableDatabase.query(
            TABLE_NOTES,
            arrayOf("id", "number"),
            null,
            null,
            null,
            null,
            "created_at DESC, id DESC"
        ).use { cursor ->
            val idIdx = cursor.getColumnIndex("id")
            val numIdx = cursor.getColumnIndex("number")
            if (idIdx < 0 || numIdx < 0) return null
            while (cursor.moveToNext()) {
                val num = cursor.getString(numIdx).orEmpty()
                if (PhoneUtils.normalize(num) == key) return@use cursor.getLong(idIdx)
            }
            null
        } ?: return null

        return querySingleNote(
            selection = "id = ?",
            selectionArgs = arrayOf(matchedId.toString())
        )
    }

    private fun querySingleNote(selection: String, selectionArgs: Array<String>): Note? =
        readableDatabase.query(
            TABLE_NOTES,
            arrayOf("id", "number", "name", "note", "created_at", "reminder_at"),
            selection,
            selectionArgs,
            null,
            null,
            "created_at DESC, id DESC",
            "1"
        ).use { cursor ->
            val idIndex = cursor.getColumnIndex("id")
            val numberIndex = cursor.getColumnIndex("number")
            val nameIndex = cursor.getColumnIndex("name")
            val noteIndex = cursor.getColumnIndex("note")
            val createdIndex = cursor.getColumnIndex("created_at")
            val reminderIndex = cursor.getColumnIndex("reminder_at")
            if (idIndex < 0 || noteIndex < 0 || !cursor.moveToFirst()) return null
            Note(
                id = cursor.getLong(idIndex),
                number = if (numberIndex >= 0) cursor.getString(numberIndex).orEmpty() else "",
                name = if (nameIndex >= 0) cursor.getString(nameIndex).orEmpty() else "",
                text = cursor.getString(noteIndex).orEmpty(),
                createdAt = if (createdIndex >= 0) cursor.getLong(createdIndex) else 0L,
                reminderAt = if (reminderIndex >= 0) cursor.getLong(reminderIndex) else 0L
            )
        }

    fun insert(
        number: String,
        name: String,
        text: String,
        createdAt: Long = System.currentTimeMillis(),
        reminderAt: Long = 0L
    ): Long {
        val cleanNumber = number.trim()
        val cleanName = name.trim()
        val cleanText = text.trim()
        require(cleanNumber.length <= MAX_NUMBER_LEN) { "Number exceeds maximum length ($MAX_NUMBER_LEN)" }
        require(cleanName.length <= MAX_NAME_LEN) { "Name exceeds maximum length ($MAX_NAME_LEN)" }
        require(cleanText.length <= MAX_NOTE_LEN) { "Note exceeds maximum length ($MAX_NOTE_LEN)" }
        val values = ContentValues().apply {
            put("number", cleanNumber)
            put("name", cleanName)
            put("note", cleanText)
            put("created_at", createdAt.coerceAtLeast(0L))
            put("reminder_at", reminderAt.coerceAtLeast(0L))
        }
        return writableDatabase.insertOrThrow(TABLE_NOTES, null, values)
    }

    fun update(id: Long, number: String, name: String, text: String, reminderAt: Long = 0L) {
        val cleanNumber = number.trim()
        val cleanName = name.trim()
        val cleanText = text.trim()
        require(cleanNumber.length <= MAX_NUMBER_LEN) { "Number exceeds maximum length ($MAX_NUMBER_LEN)" }
        require(cleanName.length <= MAX_NAME_LEN) { "Name exceeds maximum length ($MAX_NAME_LEN)" }
        require(cleanText.length <= MAX_NOTE_LEN) { "Note exceeds maximum length ($MAX_NOTE_LEN)" }
        val values = ContentValues().apply {
            put("number", cleanNumber)
            put("name", cleanName)
            put("note", cleanText)
            put("reminder_at", reminderAt.coerceAtLeast(0L))
        }
        writableDatabase.update(TABLE_NOTES, values, "id = ?", arrayOf(id.toString()))
    }

    fun delete(id: Long) {
        writableDatabase.delete(TABLE_NOTES, "id = ?", arrayOf(id.toString()))
    }

    fun replaceAll(notes: List<Note>) {
        val db = writableDatabase
        val oldIds = mutableListOf<Long>()
        var replaced = false
        db.beginTransaction()
        try {
            db.query(TABLE_NOTES, arrayOf("id"), null, null, null, null, null).use { cursor ->
                val idIdx = cursor.getColumnIndex("id")
                if (idIdx >= 0) {
                    while (cursor.moveToNext()) oldIds.add(cursor.getLong(idIdx))
                }
            }
            db.delete(TABLE_NOTES, null, null)
            notes.forEach { note ->
                val values = ContentValues().apply {
                    put("number", note.number.trim().take(MAX_NUMBER_LEN))
                    put("name", note.name.trim().take(MAX_NAME_LEN))
                    put("note", note.text.trim().take(MAX_NOTE_LEN))
                    put("created_at", note.createdAt.coerceAtLeast(0L))
                    put("reminder_at", note.reminderAt.coerceAtLeast(0L))
                }
                db.insertOrThrow(TABLE_NOTES, null, values)
            }
            db.setTransactionSuccessful()
            replaced = true
        } finally {
            db.endTransaction()
        }
        if (replaced) {
            oldIds.forEach { oldId -> NoteReminders.cancel(appContext, oldId) }
        }
    }

    companion object {
        private const val DB_NAME = "opendial.db"
        private const val DB_VERSION = 3
        private const val TABLE_NOTES = "notes"
        const val MAX_NUMBER_LEN = 64
        const val MAX_NAME_LEN = 120
        const val MAX_NOTE_LEN = 32_768

        @Volatile
        private var instance: NotesRepository? = null

        fun get(context: Context): NotesRepository =
            instance ?: synchronized(this) {
                instance ?: NotesRepository(context.applicationContext).also { instance = it }
            }
    }
}
