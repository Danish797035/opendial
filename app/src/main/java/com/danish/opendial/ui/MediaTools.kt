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
    var hFocus by remember { mutableFloatStateOf(0.5f) }
    var vFocus by remember { mutableFloatStateOf(0.5f) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var busy by remember { mutableStateOf(false) }
    var previewSource by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

    LaunchedEffect(sourceUri) {
        previewSource = withContext(Dispatchers.IO) {
            try {
                MediaTrimmer.decodeSampledBitmap(context, sourceUri, maxDimension = 640)
            } catch (_: Exception) {
                null
            }
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            try { previewSource?.recycle() } catch (_: Exception) {}
            previewSource = null
        }
    }
    val previewCrop = remember(previewSource, hFocus, vFocus, zoom) {
        val src = previewSource ?: return@remember null
        if (src.isRecycled) return@remember null
        try {
            MediaTrimmer.cropRegionBitmap(src, hFocus, vFocus, zoom).asImageBitmap()
        } catch (_: Exception) {
            null
        }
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
    var durationMs by remember { mutableLongStateOf(30_000L) }
    var startFrac by remember { mutableFloatStateOf(0f) }
    var endFrac by remember { mutableFloatStateOf(1f) }
    var busy by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(false) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }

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
        durationMs = dur.coerceAtLeast(1000L)
        endFrac = minOf(1f, 30_000f / durationMs.toFloat())
    }

    DisposableEffect(Unit) {
        onDispose {
            try { player?.release() } catch (_: Exception) {}
            player = null
        }
    }

    val startMs = (durationMs * startFrac).toLong()
    val endMs = (durationMs * endFrac).toLong().coerceAtLeast(startMs + 500L)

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
                    onValueChange = { startFrac = it.coerceAtMost((endFrac - 0.05f).coerceAtLeast(0f)) }
                )
                Text("End point", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = endFrac,
                    onValueChange = { endFrac = it.coerceAtLeast((startFrac + 0.05f).coerceAtMost(1f)) }
                )
                OutlinedButton(
                    onClick = {
                        if (playing) {
                            try { player?.stop(); player?.release() } catch (_: Exception) {}
                            player = null
                            playing = false
                        } else {
                            try {
                                val mp = MediaPlayer().apply {
                                    setDataSource(context, sourceUri)
                                    prepare()
                                    seekTo(startMs.toInt())
                                    setOnCompletionListener { playing = false }
                                    start()
                                }
                                player = mp
                                playing = true
                            } catch (e: Exception) {
                                Toast.makeText(context, "Preview failed: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (playing) "Stop preview" else "Preview from start") }
            }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(
                enabled = !busy,
                onClick = {
                    try { player?.stop(); player?.release() } catch (_: Exception) {}
                    player = null
                    playing = false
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
