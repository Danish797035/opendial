package com.danish.opendial.data

import android.content.Context
import android.os.Environment
import com.danish.opendial.util.RecordingNaming
import java.io.File

data class RecordingItem(
    val file: File,
    val title: String,
    val createdAtMillis: Long,
    val sizeBytes: Long
) {
    val path: String get() = file.absolutePath
}

/** Lists and deletes local call recordings saved in the app's own files directory. */
object RecordingsRepository {

    fun recordingsDir(context: Context): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir
        return File(base, "Recordings").apply { mkdirs() }
    }

    fun list(context: Context): List<RecordingItem> {
        val dir = recordingsDir(context)
        return dir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(RecordingNaming.EXTENSION) }
            ?.sortedByDescending { it.lastModified() }
            ?.map {
                RecordingItem(
                    file = it,
                    title = RecordingNaming.labelFromFileName(it.name),
                    createdAtMillis = it.lastModified(),
                    sizeBytes = it.length()
                )
            }
            .orEmpty()
    }

    /** Recordings whose label matches the number or the saved contact name. */
    fun listForNumber(context: Context, rawNumber: String, contactName: String? = null): List<RecordingItem> =
        list(context).filter { RecordingNaming.matchesNumber(it.title, rawNumber, contactName) }

    fun delete(item: RecordingItem): Boolean =
        try {
            item.file.delete()
        } catch (_: Exception) {
            false
        }
}
