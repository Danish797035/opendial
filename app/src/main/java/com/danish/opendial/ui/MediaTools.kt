package com.danish.opendial.ui

import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.danish.opendial.util.MediaTrimmer
import com.danish.opendial.util.PhoneUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Pure-Android offline 9:16 portrait cropper dialog for call-screen background photos.
 */
@Composable
fun PortraitCropDialog(
    sourceUri: Uri,
    onSaved: (File) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var hFocus by remember(sourceUri) { mutableFloatStateOf(0.5f) }
    var vFocus by remember(sourceUri) { mutableFloatStateOf(0.5f) }
    var zoom by remember(sourceUri) { mutableFloatStateOf(1f) }
    var busy by remember { mutableStateOf(false) }
    var previewSource by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

    DisposableEffect(previewSource) {
        val bmp = previewSource
        onDispose {
            if (bmp != null && !bmp.isRecycled) {
                try { bmp.recycle() } catch (_: Exception) {}
            }
        }
    }
    LaunchedEffect(sourceUri) {
        var decoded: android.graphics.Bitmap? = null
        var assigned = false
        try {
            decoded = withContext(Dispatchers.IO) {
                try {
                    MediaTrimmer.decodeSampledBitmap(context, sourceUri, maxDimension = 640)
                } catch (_: Exception) {
                    null
                }
            }
            previewSource = decoded
            assigned = true
        } finally {
            if (!assigned && decoded != null && !decoded.isRecycled) {
                try { decoded.recycle() } catch (_: Exception) {}
            }
        }
    }
    val croppedBitmap = remember(previewSource, hFocus, vFocus, zoom) {
        val src = previewSource ?: return@remember null
        if (src.isRecycled) return@remember null
        try {
            MediaTrimmer.cropRegionBitmap(src, hFocus, vFocus, zoom)
        } catch (_: Exception) {
            null
        }
    }
    DisposableEffect(croppedBitmap) {
        val bmp = croppedBitmap
        val src = previewSource
        onDispose {
            if (bmp != null && bmp !== src && !bmp.isRecycled) {
                try { bmp.recycle() } catch (_: Exception) {}
            }
        }
    }
    val previewCrop = remember(croppedBitmap) {
        croppedBitmap?.takeUnless { it.isRecycled }?.asImageBitmap()
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Crop portrait background (9:16)") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (previewCrop != null) {
                    Image(
                        bitmap = previewCrop,
                        contentDescription = "Crop preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(126.dp)
                            .aspectRatio(9f / 16f)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(Modifier.height(10.dp))
                }
                Text(
                    "Adjust framing offline and save as a sharp 9:16 portrait JPEG inside OpenDial.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Text("Zoom: ${"%.1f".format(zoom)}x", style = MaterialTheme.typography.labelMedium)
                Slider(value = zoom, onValueChange = { zoom = it }, valueRange = 1f..3f)
                Text("Horizontal position: ${(hFocus * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                Slider(value = hFocus, onValueChange = { hFocus = it }, valueRange = 0f..1f)
                Text("Vertical position: ${(vFocus * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                Slider(value = vFocus, onValueChange = { vFocus = it }, valueRange = 0f..1f)
            }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(
                enabled = !busy,
                onClick = {
                    busy = true
                    scope.launch {
                        val res = withContext(Dispatchers.IO) {
                            MediaTrimmer.cropPortraitBackground(context, sourceUri, hFocus, vFocus, zoom)
                        }
                        busy = false
                        res.onSuccess { onSaved(it) }
                            .onFailure {
                                Toast.makeText(context, "Crop failed: ${it.message}", Toast.LENGTH_LONG).show()
                            }
                    }
                }
            ) { Text(if (busy) "Saving..." else "Save crop") }
        }
    )
}

/**
 * Pure-Android offline lossless AAC/M4A ringtone trimmer dialog with live preview playback.
 */
@Composable
fun RingtoneTrimmerDialog(
    sourceUri: Uri,
    onTrimmed: (File) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var durationMs by remember(sourceUri) { mutableLongStateOf(30_000L) }
    var startFrac by remember(sourceUri) { mutableFloatStateOf(0f) }
    var endFrac by remember(sourceUri) { mutableFloatStateOf(1f) }
    var userEditedRange by remember(sourceUri) { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var playing by remember(sourceUri) { mutableStateOf(false) }
    var preparing by remember(sourceUri) { mutableStateOf(false) }
    var player by remember(sourceUri) { mutableStateOf<MediaPlayer?>(null) }
    var previewToken by remember(sourceUri) { mutableLongStateOf(0L) }

    fun stopPlayer() {
        previewToken++
        val current = player
        player = null
        playing = false
        preparing = false
        if (current != null) {
            try { current.stop() } catch (_: Exception) {}
            try { current.release() } catch (_: Exception) {}
        }
    }

    LaunchedEffect(sourceUri) {
        val dur = withContext(Dispatchers.IO) {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(context, sourceUri)
                r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 30_000L
            } catch (_: Exception) {
                30_000L
            } finally {
                try { r.release() } catch (_: Exception) {}
            }
        }
        val oldDur = durationMs.coerceAtLeast(1000L)
        val newDur = dur.coerceAtLeast(1000L)
        if (userEditedRange) {
            val prevStartMs = (oldDur * startFrac).toLong().coerceIn(0L, (newDur - 500L).coerceAtLeast(0L))
            val prevEndMs = (oldDur * endFrac).toLong().coerceIn((prevStartMs + 500L).coerceAtMost(newDur), newDur)
            durationMs = newDur
            startFrac = (prevStartMs.toFloat() / newDur.toFloat()).coerceIn(0f, 1f)
            endFrac = (prevEndMs.toFloat() / newDur.toFloat()).coerceIn(0f, 1f)
        } else {
            durationMs = newDur
            startFrac = 0f
            endFrac = minOf(1f, 30_000f / newDur.toFloat())
        }
    }

    DisposableEffect(sourceUri) {
        onDispose { stopPlayer() }
    }

    val safeDuration = durationMs.coerceAtLeast(500L)
    val startMs = (safeDuration * startFrac).toLong().coerceIn(0L, (safeDuration - 500L).coerceAtLeast(0L))
    val endMs = (safeDuration * endFrac).toLong().coerceIn((startMs + 500L).coerceAtMost(safeDuration), safeDuration)

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Trim ringtone (M4A / AAC)") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    "Lossless offline clip trimmer. Works best with M4A / AAC audio files.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Start: ${PhoneUtils.formatDuration(startMs / 1000L)}",
                        fontWeight = FontWeight.Medium,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "End: ${PhoneUtils.formatDuration(endMs / 1000L)}",
                        fontWeight = FontWeight.Medium,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text("Start point", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = startFrac,
                    onValueChange = {
                        userEditedRange = true
                        startFrac = it.coerceAtMost((endFrac - 0.05f).coerceAtLeast(0f))
                    }
                )
                Text("End point", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = endFrac,
                    onValueChange = {
                        userEditedRange = true
                        endFrac = it.coerceAtLeast((startFrac + 0.05f).coerceAtMost(1f))
                    }
                )
                OutlinedButton(
                    onClick = {
                        if (playing || preparing) {
                            stopPlayer()
                        } else {
                            val token = ++previewToken
                            val seekTarget = startMs
                            val endTarget = endMs
                            preparing = true
                            val appContext = context.applicationContext
                            scope.launch {
                                val setupResult = withContext(Dispatchers.IO) {
                                    var created: MediaPlayer? = null
                                    try {
                                        val mp = MediaPlayer()
                                        created = mp
                                        mp.setDataSource(appContext, sourceUri)
                                        Result.success(mp)
                                    } catch (e: Exception) {
                                        try { created?.release() } catch (_: Exception) {}
                                        Result.failure(e)
                                    }
                                }
                                val mp = setupResult.getOrElse { e ->
                                    if (previewToken == token) {
                                        preparing = false
                                        playing = false
                                        Toast.makeText(context, "Preview failed: ${e.message}", Toast.LENGTH_SHORT).show()
                                    }
                                    return@launch
                                }
                                if (previewToken != token) {
                                    try { mp.release() } catch (_: Exception) {}
                                    return@launch
                                }
                                try {
                                    player = mp
                                    mp.setOnPreparedListener { ready ->
                                        if (player !== ready || previewToken != token) {
                                            try { ready.release() } catch (_: Exception) {}
                                            return@setOnPreparedListener
                                        }
                                        try {
                                            val actualDur = ready.duration.coerceAtLeast(0)
                                            if (actualDur > 0) {
                                                val newDur = actualDur.toLong().coerceAtLeast(1000L)
                                                val clampedStart = seekTarget.coerceIn(0L, (newDur - 500L).coerceAtLeast(0L))
                                                val clampedEnd = endTarget.coerceIn((clampedStart + 500L).coerceAtMost(newDur), newDur)
                                                durationMs = newDur
                                                startFrac = (clampedStart.toFloat() / newDur.toFloat()).coerceIn(0f, 1f)
                                                endFrac = (clampedEnd.toFloat() / newDur.toFloat()).coerceIn(0f, 1f)
                                            }
                                            val clampedSeek = if (actualDur > 0) {
                                                seekTarget.toInt().coerceIn(0, (actualDur - 1).coerceAtLeast(0))
                                            } else 0
                                            ready.seekTo(clampedSeek)
                                            ready.start()
                                            preparing = false
                                            playing = true
                                        } catch (e: Exception) {
                                            stopPlayer()
                                            Toast.makeText(context, "Preview failed: ${e.message}", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    mp.setOnCompletionListener {
                                        if (player === mp) stopPlayer()
                                    }
                                    mp.setOnErrorListener { _, _, _ ->
                                        if (player === mp) {
                                            stopPlayer()
                                            Toast.makeText(context, "Preview failed", Toast.LENGTH_SHORT).show()
                                        }
                                        true
                                    }
                                    mp.prepareAsync()
                                } catch (e: Exception) {
                                    try { mp.release() } catch (_: Exception) {}
                                    if (previewToken == token) {
                                        stopPlayer()
                                        Toast.makeText(context, "Preview failed: ${e.message}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (playing || preparing) "Stop preview" else "Preview from start") }
            }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(
                enabled = !busy,
                onClick = {
                    stopPlayer()
                    busy = true
                    scope.launch {
                        val res = withContext(Dispatchers.IO) {
                            MediaTrimmer.trimAudio(context, sourceUri, startMs, endMs)
                        }
                        busy = false
                        res.onSuccess { onTrimmed(it) }
                            .onFailure {
                                Toast.makeText(context, "Trim failed: ${it.message}", Toast.LENGTH_LONG).show()
                            }
                    }
                }
            ) { Text(if (busy) "Trimming..." else "Save ringtone") }
        }
    )
}
