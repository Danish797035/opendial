package com.danish.opendial.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
     * so 12MP-50MP gallery photos never trigger OutOfMemoryError.
     */
    fun decodeSampledBitmap(context: Context, sourceUri: Uri, maxDimension: Int = 2048): Bitmap? {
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
        return context.contentResolver.openInputStream(sourceUri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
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
        val raw = decodeSampledBitmap(context, sourceUri, maxDimension = 2048)
            ?: error("Could not decode image")
        val cropped = cropRegionBitmap(raw, horizontalFocus, verticalFocus, zoom)
        val maxH = 1920
        val finalBmp = if (cropped.height > maxH) {
            val w = (cropped.width.toFloat() * maxH / cropped.height).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(cropped, w, maxH, true)
        } else cropped

        val outDir = File(context.filesDir, "custom_media").apply { mkdirs() }
        val outFile = File(outDir, "cropped_bg_${System.currentTimeMillis()}.jpg")
        FileOutputStream(outFile).use { fos ->
            finalBmp.compress(Bitmap.CompressFormat.JPEG, 90, fos)
        }
        if (finalBmp !== cropped) finalBmp.recycle()
        if (cropped !== raw) cropped.recycle()
        raw.recycle()
        outFile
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
        require(endMs > startMs + 500L) { "Clip must be at least 0.5 seconds long" }
        val extractor = MediaExtractor()
        val outDir = File(context.filesDir, "custom_media").apply { mkdirs() }
        val outFile = File(outDir, "ringtone_trim_${System.currentTimeMillis()}.m4a")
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

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val outTrack = muxer.addTrack(format)
            muxer.start()

            val buffer = ByteBuffer.allocate(256 * 1024)
            val info = MediaCodec.BufferInfo()
            while (true) {
                info.offset = 0
                info.size = extractor.readSampleData(buffer, 0)
                if (info.size < 0) break
                val sampleTime = extractor.sampleTime
                if (sampleTime > endUs) break
                if (sampleTime >= startUs) {
                    info.presentationTimeUs = (sampleTime - startUs).coerceAtLeast(0L)
                    info.flags = extractor.sampleFlags
                    muxer.writeSampleData(outTrack, buffer, info)
                }
                extractor.advance()
            }
            outFile
        } catch (t: Throwable) {
            if (outFile.exists()) outFile.delete()
            throw t
        } finally {
            try { muxer?.stop() } catch (_: Exception) {}
            try { muxer?.release() } catch (_: Exception) {}
            try { extractor.release() } catch (_: Exception) {}
        }
    }
}
