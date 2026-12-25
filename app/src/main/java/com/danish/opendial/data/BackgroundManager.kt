package com.danish.opendial.data

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File

object BackgroundManager {

    private const val FILE_NAME = "call_background"
    const val MAX_COPY_BYTES = 80L * 1024L * 1024L
    const val MAX_BACKUP_IMAGE_BYTES = 4L * 1024L * 1024L

    fun file(context: Context): File = File(context.applicationContext.filesDir, FILE_NAME)

    fun saveFromUri(context: Context, uri: Uri, type: BackgroundType): Result<BackgroundConfig> {
        return runCatching {
            require(type == BackgroundType.IMAGE || type == BackgroundType.VIDEO) { "Unsupported background type" }
            val app = context.applicationContext
            val target = file(app)
            val temp = File(app.filesDir, "$FILE_NAME.tmp")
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
                        if (total > MAX_COPY_BYTES) {
                            error("File is larger than 80 MB")
                        }
                        sink.write(buffer, 0, read)
                    }
                    if (total == 0L) error("The selected file is empty")
                }
            }
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) {
                temp.delete()
                error("Could not store the background file")
            }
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
