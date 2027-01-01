package com.danish.opendial.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.util.UUID

object BackgroundManager {

    private const val FILE_NAME = "call_background"
    const val MAX_COPY_BYTES = 100L * 1024L * 1024L
    const val MAX_BACKUP_IMAGE_BYTES = 4L * 1024L * 1024L

    private val FILE_LOCK = Any()

    @Volatile
    private var knownFilesDirCanonical: String? = null

    private enum class MediaKind { IMAGE, VIDEO, IMAGE_OR_VIDEO, RINGTONE_OR_MEDIA }

    internal fun registerFilesDir(context: Context): String? = try {
        context.applicationContext.filesDir.canonicalPath.also { knownFilesDirCanonical = it }
    } catch (_: Exception) {
        knownFilesDirCanonical
    }

    internal fun isInsideFilesDir(context: Context, path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        return try {
            val root = registerFilesDir(context) ?: return false
            val target = File(path).canonicalPath
            target.startsWith(root + File.separator)
        } catch (_: Exception) {
            false
        }
    }

    fun file(context: Context): File {
        val app = context.applicationContext
        registerFilesDir(app)
        return File(app.filesDir, FILE_NAME)
    }

    /** Default call background (used when no contact / group / profile override applies). */
    fun saveFromUri(context: Context, uri: Uri, type: BackgroundType): Result<BackgroundConfig> {
        return runCatching {
            require(type == BackgroundType.IMAGE || type == BackgroundType.VIDEO) { "Unsupported background type" }
            val app = context.applicationContext
            registerFilesDir(app)
            val target = file(app)
            val kind = if (type == BackgroundType.IMAGE) MediaKind.IMAGE else MediaKind.VIDEO
            copyUriToFile(app, uri, target, MAX_COPY_BYTES, kind)
            val config = BackgroundConfig(type, target.absolutePath)
            PrefsStore(app).saveBackground(config)
            config
        }
    }

    fun remove(context: Context) {
        val app = context.applicationContext
        registerFilesDir(app)
        synchronized(FILE_LOCK) {
            file(app).delete()
            File(app.filesDir, "$FILE_NAME.tmp").delete()
        }
        PrefsStore(app).saveBackground(BackgroundConfig())
    }

    /**
     * Copies a picked media file into the app's private files directory.
     * Returns the absolute path of the stored copy.
     */
    fun copyToPrivate(context: Context, uri: Uri, prefix: String, maxBytes: Long = MAX_COPY_BYTES): Result<String> {
        return runCatching {
            val app = context.applicationContext
            registerFilesDir(app)
            val safePrefix = prefix.filter { it.isLetterOrDigit() || it == '_' }.ifEmpty { "media" }
            val suffix = UUID.randomUUID().toString().take(8)
            val target = File(app.filesDir, "${safePrefix}_${System.currentTimeMillis()}_$suffix.bin")
            val kind = classifyPrefix(safePrefix)
            copyUriToFile(app, uri, target, maxBytes, kind)
            target.absolutePath
        }
    }

    private fun classifyPrefix(safePrefix: String): MediaKind {
        val lower = safePrefix.lowercase()
        return when {
            "image" in lower || "img" in lower || "photo" in lower || "avatar" in lower -> MediaKind.IMAGE
            lower == "bg" || lower.endsWith("_bg") -> MediaKind.IMAGE_OR_VIDEO
            else -> MediaKind.RINGTONE_OR_MEDIA
        }
    }

    private fun copyUriToFile(app: Context, uri: Uri, target: File, maxBytes: Long, kind: MediaKind) {
        synchronized(FILE_LOCK) {
            val parent = target.parentFile ?: app.filesDir
            parent.mkdirs()
            val temp = File.createTempFile(target.name.ifBlank { "media" } + "_", ".tmp", parent)
            try {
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
                validateMediaFile(temp, kind)
                if (!temp.renameTo(target)) {
                    error("Could not store the file")
                }
            } catch (t: Throwable) {
                if (temp.exists()) temp.delete()
                throw t
            } finally {
                if (temp.exists()) temp.delete()
            }
        }
    }

    internal fun writeBytesAtomic(app: Context, target: File, bytes: ByteArray) {
        registerFilesDir(app)
        synchronized(FILE_LOCK) {
            val parent = target.parentFile ?: app.filesDir
            parent.mkdirs()
            val temp = File.createTempFile(target.name.ifBlank { "media" } + "_", ".tmp", parent)
            try {
                temp.writeBytes(bytes)
                if (!temp.renameTo(target)) {
                    error("Could not store the file")
                }
            } catch (t: Throwable) {
                if (temp.exists()) temp.delete()
                throw t
            } finally {
                if (temp.exists()) temp.delete()
            }
        }
    }

    internal fun copyFileAtomic(app: Context, source: File, target: File) {
        registerFilesDir(app)
        synchronized(FILE_LOCK) {
            val parent = target.parentFile ?: app.filesDir
            parent.mkdirs()
            val temp = File.createTempFile(target.name.ifBlank { "media" } + "_", ".tmp", parent)
            try {
                source.inputStream().use { input ->
                    temp.outputStream().use { output ->
                        input.copyTo(output, bufferSize = 64 * 1024)
                    }
                }
                if (!temp.renameTo(target)) {
                    error("Could not store the file")
                }
            } catch (t: Throwable) {
                if (temp.exists()) temp.delete()
                throw t
            } finally {
                if (temp.exists()) temp.delete()
            }
        }
    }

    internal fun isValidImageBytes(bytes: ByteArray): Boolean {
        if (bytes.size < 12 || !hasImageMagic(bytes, bytes.size)) return false
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            bounds.outWidth > 0 && bounds.outHeight > 0
        } catch (_: OutOfMemoryError) {
            false
        } catch (_: Exception) {
            false
        }
    }

    private fun validateMediaFile(file: File, kind: MediaKind) {
        val header = ByteArray(32)
        val headerLen = file.inputStream().use { input ->
            var offset = 0
            while (offset < header.size) {
                val n = input.read(header, offset, header.size - offset)
                if (n <= 0) break
                offset += n
            }
            offset
        }
        require(headerLen > 0) { "The selected file is empty" }
        when (kind) {
            MediaKind.IMAGE -> {
                require(hasImageMagic(header, headerLen) && hasDecodableImageBounds(file)) {
                    "Selected file is not a valid image"
                }
            }
            MediaKind.VIDEO -> {
                require(hasVideoMagic(header, headerLen)) {
                    "Selected file is not a supported video"
                }
            }
            MediaKind.IMAGE_OR_VIDEO -> {
                val isImg = hasImageMagic(header, headerLen) && hasDecodableImageBounds(file)
                val isVid = hasVideoMagic(header, headerLen)
                require(isImg || isVid) { "Selected file is not a valid image or video" }
            }
            MediaKind.RINGTONE_OR_MEDIA -> {
                require(!looksLikeDisallowedBinaryOrMarkup(header, headerLen)) {
                    "Selected file is not a supported media file"
                }
            }
        }
    }

    private fun hasDecodableImageBounds(file: File): Boolean = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        bounds.outWidth > 0 && bounds.outHeight > 0
    } catch (_: OutOfMemoryError) {
        false
    } catch (_: Exception) {
        false
    }

    private fun hasImageMagic(h: ByteArray, len: Int): Boolean {
        if (len < 2) return false
        // JPEG
        if (len >= 3 && (h[0].toInt() and 0xFF) == 0xFF && (h[1].toInt() and 0xFF) == 0xD8 && (h[2].toInt() and 0xFF) == 0xFF) {
            return true
        }
        // PNG
        if (len >= 8 &&
            (h[0].toInt() and 0xFF) == 0x89 && h[1] == 0x50.toByte() && h[2] == 0x4E.toByte() && h[3] == 0x47.toByte() &&
            h[4] == 0x0D.toByte() && h[5] == 0x0A.toByte() && h[6] == 0x1A.toByte() && h[7] == 0x0A.toByte()
        ) return true
        // GIF
        if (len >= 6 && h[0] == 'G'.code.toByte() && h[1] == 'I'.code.toByte() && h[2] == 'F'.code.toByte() &&
            h[3] == '8'.code.toByte() && (h[4] == '7'.code.toByte() || h[4] == '9'.code.toByte()) && h[5] == 'a'.code.toByte()
        ) return true
        // WebP: RIFF....WEBP
        if (len >= 12 &&
            h[0] == 'R'.code.toByte() && h[1] == 'I'.code.toByte() && h[2] == 'F'.code.toByte() && h[3] == 'F'.code.toByte() &&
            h[8] == 'W'.code.toByte() && h[9] == 'E'.code.toByte() && h[10] == 'B'.code.toByte() && h[11] == 'P'.code.toByte()
        ) return true
        // BMP
        if (h[0] == 'B'.code.toByte() && h[1] == 'M'.code.toByte()) return true
        // HEIF / AVIF / ISOBMFF image brands
        if (len >= 12 && isFtyp(h)) {
            val brand = String(h, 8, 4, Charsets.US_ASCII)
            if (brand in setOf("heic", "heix", "hevc", "hevx", "mif1", "msf1", "avif", "avis")) return true
        }
        return false
    }

    private fun hasVideoMagic(h: ByteArray, len: Int): Boolean {
        if (len < 4) return false
        // MP4 / 3GP / MOV (ftyp box)
        if (len >= 8 && isFtyp(h)) return true
        // Matroska / WebM (EBML)
        if ((h[0].toInt() and 0xFF) == 0x1A && (h[1].toInt() and 0xFF) == 0x45 &&
            (h[2].toInt() and 0xFF) == 0xDF && (h[3].toInt() and 0xFF) == 0xA3
        ) return true
        // AVI: RIFF....AVI 
        if (len >= 12 &&
            h[0] == 'R'.code.toByte() && h[1] == 'I'.code.toByte() && h[2] == 'F'.code.toByte() && h[3] == 'F'.code.toByte() &&
            h[8] == 'A'.code.toByte() && h[9] == 'V'.code.toByte() && h[10] == 'I'.code.toByte() && h[11] == ' '.code.toByte()
        ) return true
        // FLV
        if (h[0] == 'F'.code.toByte() && h[1] == 'L'.code.toByte() && h[2] == 'V'.code.toByte()) return true
        // ASF / WMV
        if ((h[0].toInt() and 0xFF) == 0x30 && (h[1].toInt() and 0xFF) == 0x26 &&
            (h[2].toInt() and 0xFF) == 0xB2 && (h[3].toInt() and 0xFF) == 0x75
        ) return true
        // MPEG PS
        if (h[0] == 0.toByte() && h[1] == 0.toByte() && h[2] == 1.toByte() &&
            ((h[3].toInt() and 0xFF) == 0xBA || (h[3].toInt() and 0xFF) == 0xB3)
        ) return true
        return false
    }

    private fun isFtyp(h: ByteArray): Boolean =
        h[4] == 'f'.code.toByte() && h[5] == 't'.code.toByte() && h[6] == 'y'.code.toByte() && h[7] == 'p'.code.toByte()

    private fun looksLikeDisallowedBinaryOrMarkup(h: ByteArray, len: Int): Boolean {
        if (len >= 4 && h[0] == 0x7F.toByte() && h[1] == 'E'.code.toByte() && h[2] == 'L'.code.toByte() && h[3] == 'F'.code.toByte()) return true
        if (len >= 2 && h[0] == 'M'.code.toByte() && h[1] == 'Z'.code.toByte()) return true
        if (len >= 4 && h[0] == 'd'.code.toByte() && h[1] == 'e'.code.toByte() && h[2] == 'x'.code.toByte() && h[3] == '\n'.code.toByte()) return true
        if (len >= 4 && h[0] == 'P'.code.toByte() && h[1] == 'K'.code.toByte() && h[2] == 0x03.toByte() && h[3] == 0x04.toByte()) return true
        if (len >= 4 && h[0] == '%'.code.toByte() && h[1] == 'P'.code.toByte() && h[2] == 'D'.code.toByte() && h[3] == 'F'.code.toByte()) return true
        // Allow #!AMR audio while blocking shell scripts
        if (len >= 2 && h[0] == '#'.code.toByte() && h[1] == '!'.code.toByte()) {
            val isAmr = len >= 5 && h[2] == 'A'.code.toByte() && h[3] == 'M'.code.toByte() && h[4] == 'R'.code.toByte()
            if (!isAmr) return true
        }
        val first = h[0].toInt().toChar()
        if (first == '<' || first == '{' || first == '[') return true
        return false
    }

    /** Deletes a private media file we created earlier. */
    fun deletePrivate(context: Context, path: String?) {
        if (path.isNullOrBlank()) return
        val app = context.applicationContext
        synchronized(FILE_LOCK) {
            try {
                val root = registerFilesDir(app) ?: return
                val f = File(path)
                if (f.exists() && f.isFile && f.canonicalPath.startsWith(root + File.separator)) {
                    f.delete()
                }
            } catch (_: Exception) {
            }
        }
    }

    fun loadImageBitmap(path: String, maxSize: Int = 1280, context: Context? = null): ImageBitmap? {
        if (maxSize <= 0 || path.isBlank()) return null
        return try {
            val allowedRoot = if (context != null) registerFilesDir(context) else knownFilesDirCanonical
            if (allowedRoot == null) return null
            val file = File(path)
            if (!file.isFile) return null
            val canonical = file.canonicalPath
            if (!canonical.startsWith(allowedRoot + File.separator)) return null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(canonical, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (bounds.outWidth / sample > maxSize || bounds.outHeight / sample > maxSize) {
                sample *= 2
            }
            val options = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeFile(canonical, options) ?: return null
            applyExifOrientation(canonical, decoded).asImageBitmap()
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun applyExifOrientation(path: String, bitmap: Bitmap): Bitmap {
        val orientation = try {
            ExifInterface(path).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.preScale(-1f, 1f)
                matrix.postRotate(90f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.preScale(-1f, 1f)
                matrix.postRotate(270f)
            }
            else -> return bitmap
        }
        return try {
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated !== bitmap) bitmap.recycle()
            rotated
        } catch (_: OutOfMemoryError) {
            bitmap
        } catch (_: Exception) {
            bitmap
        }
    }
}
