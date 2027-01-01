package com.danish.opendial.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer

/**
 * Pure Android-SDK offline media tools (zero third-party cropper/FFmpeg dependencies):
 *  - Portrait 9:16 crop & JPEG export for call-screen backgrounds
 *  - Lossless AAC/M4A ringtone trimming via MediaExtractor + MediaMuxer
 */
object MediaTrimmer {

    /**
     * Decodes a memory-safe down-sampled bitmap using two-pass inJustDecodeBounds/inSampleSize
     * and applies EXIF orientation so 12MP-50MP gallery photos never trigger OutOfMemoryError
     * or appear rotated.
     */
    fun decodeSampledBitmap(context: Context, sourceUri: Uri, maxDimension: Int = 2048): Bitmap? {
        require(maxDimension > 0) { "maxDimension must be positive" }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(sourceUri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: return null
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxDimension || bounds.outHeight / sample > maxDimension) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(sourceUri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        } ?: return null

        val orientation = try {
            context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        val matrix = Matrix().apply {
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    postRotate(90f)
                    postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    postRotate(270f)
                    postScale(-1f, 1f)
                }
                else -> return decoded
            }
        }
        return try {
            val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            if (rotated !== decoded && !decoded.isRecycled) decoded.recycle()
            rotated
        } catch (t: Throwable) {
            if (!decoded.isRecycled) decoded.recycle()
            throw t
        }
    }

    /** Crops a bitmap in memory using normalized focus (0f..1f) and zoom (1f..3f) at 9:16 portrait ratio. */
    fun cropRegionBitmap(
        source: Bitmap,
        horizontalFocus: Float,
        verticalFocus: Float,
        zoom: Float
    ): Bitmap {
        val targetRatio = 9f / 16f
        val safeZoom = zoom.coerceIn(1f, 3f)
        val srcW = source.width.toFloat()
        val srcH = source.height.toFloat()
        val baseCropW: Float
        val baseCropH: Float
        if (srcW / srcH > targetRatio) {
            baseCropH = srcH
            baseCropW = srcH * targetRatio
        } else {
            baseCropW = srcW
            baseCropH = srcW / targetRatio
        }
        val cropW = (baseCropW / safeZoom).toInt().coerceIn(1, source.width)
        val cropH = (baseCropH / safeZoom).toInt().coerceIn(1, source.height)
        val maxX = (source.width - cropW).coerceAtLeast(0)
        val maxY = (source.height - cropH).coerceAtLeast(0)
        val x = (maxX * horizontalFocus.coerceIn(0f, 1f)).toInt()
        val y = (maxY * verticalFocus.coerceIn(0f, 1f)).toInt()
        return Bitmap.createBitmap(source, x, y, cropW, cropH)
    }

    /**
     * Crops a source image URI to a clean 9:16 portrait JPEG using normalized
     * [horizontalFocus] (0f=left, 0.5f=center, 1f=right) and [verticalFocus] (0f=top..1f=bottom),
     * plus optional [zoom] (1f..3f). Saved inside app-private filesDir.
     */
    fun cropPortraitBackground(
        context: Context,
        sourceUri: Uri,
        horizontalFocus: Float = 0.5f,
        verticalFocus: Float = 0.5f,
        zoom: Float = 1f
    ): Result<File> = runCatching {
        var raw: Bitmap? = null
        var cropped: Bitmap? = null
        var finalBmp: Bitmap? = null
        try {
            val decoded = decodeSampledBitmap(context, sourceUri, maxDimension = 2048)
                ?: error("Could not decode image")
            raw = decoded
            val region = cropRegionBitmap(decoded, horizontalFocus, verticalFocus, zoom)
            cropped = region
            val maxH = 1920
            val scaled = if (region.height > maxH) {
                val w = (region.width.toFloat() * maxH / region.height).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(region, w, maxH, true)
            } else region
            finalBmp = scaled

            val outDir = File(context.filesDir, "custom_media").apply { mkdirs() }
            val outFile = File(outDir, "cropped_bg_${System.nanoTime()}.jpg")
            val compressed = FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 90, fos)
            }
            if (!compressed) {
                if (outFile.exists()) outFile.delete()
                error("Could not encode cropped image")
            }
            outFile
        } finally {
            finalBmp?.let { if (it !== cropped && !it.isRecycled) it.recycle() }
            cropped?.let { if (it !== raw && !it.isRecycled) it.recycle() }
            raw?.let { if (!it.isRecycled) it.recycle() }
        }
    }

    /**
     * Trims an audio URI to [[startMs], [endMs]] without re-encoding into an M4A container
     * (works with AAC/M4A/MP4 audio tracks on Android SDK 24+).
     */
    fun trimAudio(
        context: Context,
        sourceUri: Uri,
        startMs: Long,
        endMs: Long
    ): Result<File> = runCatching {
        require(startMs >= 0L) { "Start time must be non-negative" }
        require(endMs >= startMs + 500L) { "Clip must be at least 0.5 seconds long" }
        require(startMs <= Long.MAX_VALUE / 1000L && endMs <= Long.MAX_VALUE / 1000L) {
            "Clip timestamps are too large"
        }
        val extractor = MediaExtractor()
        val outDir = File(context.filesDir, "custom_media").apply { mkdirs() }
        val outFile = File(outDir, "ringtone_trim_${System.nanoTime()}.m4a")
        var muxer: MediaMuxer? = null
        try {
            extractor.setDataSource(context, sourceUri, null)
            var audioTrack = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrack = i
                    format = f
                    break
                }
            }
            if (audioTrack < 0 || format == null) error("No audio track found")
            val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
            if (!mime.contains("mp4a", ignoreCase = true) && !mime.contains("aac", ignoreCase = true)) {
                error("Select an M4A/AAC audio file for lossless trimming")
            }

            extractor.selectTrack(audioTrack)
            val startUs = startMs * 1000L
            val endUs = endMs * 1000L
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)

            val rawMaxInput = if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                try {
                    format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
                } catch (_: Exception) {
                    256 * 1024
                }
            } else {
                256 * 1024
            }
            val bufferSize = rawMaxInput.coerceIn(64 * 1024, 2 * 1024 * 1024)

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val outTrack = muxer.addTrack(format)
            muxer.start()

            val buffer = ByteBuffer.allocate(bufferSize)
            val info = MediaCodec.BufferInfo()
            var wroteSamples = 0
            while (true) {
                buffer.clear()
                info.offset = 0
                info.size = extractor.readSampleData(buffer, 0)
                if (info.size < 0) break
                val sampleTime = extractor.sampleTime
                if (sampleTime > endUs) break
                if (sampleTime >= startUs) {
                    info.presentationTimeUs = (sampleTime - startUs).coerceAtLeast(0L)
                    info.flags = extractor.sampleFlags
                    muxer.writeSampleData(outTrack, buffer, info)
                    wroteSamples++
                }
                extractor.advance()
            }
            if (wroteSamples == 0) error("No audio samples found in the selected range")
            muxer.stop()
            outFile
        } catch (t: Throwable) {
            if (outFile.exists()) outFile.delete()
            throw t
        } finally {
            try { muxer?.release() } catch (_: Exception) {}
            try { extractor.release() } catch (_: Exception) {}
        }
    }
}
