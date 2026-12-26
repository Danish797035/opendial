package com.danish.opendial.data

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File

object BackgroundManager {

    private const val FILE_NAME = "call_background"
    const val MAX_COPY_BYTES = 100L * 1024L * 1024L
    const val MAX_BACKUP_IMAGE_BYTES = 4L * 1024L * 1024L

    fun file(context: Context): File = File(context.applicationContext.filesDir, FILE_NAME)

    /** Default call background (used when no contact / group / profile override applies). */
    fun saveFromUri(context: Context, uri: Uri, type: BackgroundType): Result<BackgroundConfig> {
        return runCatching {
            require(type == BackgroundType.IMAGE || type == BackgroundType.VIDEO) { "Unsupported background type" }
            val app = context.applicationContext
            val target = file(app)
            copyUriToFile(app, uri, target, MAX_COPY_BYTES)
            val config = BackgroundConfig(type, target.absolutePath)
            PrefsStore(app).saveBackground(config)
            config
        }
    }

    fun remove(context: Context) {
        val app = context.applicationContext
        file(app).delete()
        File(app.filesDir, "$FILE_NAME.tmp").delete()
        PrefsStore(app).saveBackground(BackgroundConfig())
    }

    /**
     * Copies a picked media file into the app's private files directory.
     * Returns the absolute path of the stored copy.
     */
    fun copyToPrivate(context: Context, uri: Uri, prefix: String, maxBytes: Long = MAX_COPY_BYTES): Result<String> {
        return runCatching {
            val app = context.applicationContext
            val safePrefix = prefix.filter { it.isLetterOrDigit() || it == '_' }
            val target = File(app.filesDir, "${safePrefix}_${System.currentTimeMillis()}.bin")
            copyUriToFile(app, uri, target, maxBytes)
            target.absolutePath
        }
    }

    private fun copyUriToFile(app: Context, uri: Uri, target: File, maxBytes: Long) {
        val temp = File(app.filesDir, "${target.name}.tmp")
        if (temp.exists()) temp.delete()
        val input = app.contentResolver.openInputStream(uri)
            ?: error("Could not open the selected file")
        input.use { source ->
            temp.outputStream().use { sink ->
                val buffer = ByteArray(64 * 1024)
                var total = 0L
                while (true) {
                    val read = source.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > maxBytes) error("File is larger than ${maxBytes / (1024 * 1024)} MB")
                    sink.write(buffer, 0, read)
                }
                if (total == 0L) error("The selected file is empty")
            }
        }
        if (target.exists()) target.delete()
        if (!temp.renameTo(target)) {
            temp.delete()
            error("Could not store the file")
        }
    }

    /** Deletes a private media file we created earlier. */
    fun deletePrivate(context: Context, path: String?) {
        if (path.isNullOrBlank()) return
        try {
            val f = File(path)
            val dir = context.applicationContext.filesDir.absolutePath
            if (f.exists() && f.canonicalPath.startsWith(dir + File.separator)) f.delete()
        } catch (_: Exception) {
        }
    }

    fun loadImageBitmap(path: String, maxSize: Int = 1280): ImageBitmap? {
        return try {
            val file = File(path)
            if (!file.exists()) return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (bounds.outWidth / sample > maxSize || bounds.outHeight / sample > maxSize) {
                sample *= 2
            }
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(path, options)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }
}
