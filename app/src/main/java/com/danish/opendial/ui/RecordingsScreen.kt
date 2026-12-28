package com.danish.opendial.ui

import android.content.Context
import android.media.MediaPlayer
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danish.opendial.R
import com.danish.opendial.data.RecordingItem
import com.danish.opendial.data.RecordingsRepository
import com.danish.opendial.ui.components.ConfirmDialog
import com.danish.opendial.ui.components.EmptyState
import com.danish.opendial.ui.components.TopBar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Stable
class RecordingPlayback internal constructor(private val context: Context) {
    var playingPath by mutableStateOf<String?>(null)
        private set

    private var player: MediaPlayer? = null

    fun release() {
        try {
            player?.stop()
        } catch (_: Exception) {
        }
        try {
            player?.release()
        } catch (_: Exception) {
        }
        player = null
        playingPath = null
    }

    fun toggle(item: RecordingItem) {
        if (playingPath == item.path) {
            release()
            return
        }
        release()
        try {
            val mp = MediaPlayer()
            mp.setDataSource(item.path)
            mp.prepare()
            mp.setOnCompletionListener {
                release()
            }
            mp.start()
            player = mp
            playingPath = item.path
        } catch (_: Exception) {
            release()
            Toast.makeText(context, "Could not play this recording", Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
fun rememberRecordingPlayback(): RecordingPlayback {
    val context = LocalContext.current
    val playback = remember(context) { RecordingPlayback(context) }
    DisposableEffect(playback) {
        onDispose { playback.release() }
    }
    return playback
}

@Composable
fun RecordingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var recordings by remember { mutableStateOf(RecordingsRepository.list(context)) }
    val playback = rememberRecordingPlayback()
    var pendingDelete by remember { mutableStateOf<RecordingItem?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopBar(title = "Recordings", onBack = onBack)
        if (recordings.isEmpty()) {
            EmptyState(
                iconRes = R.drawable.ic_record,
                title = "No recordings",
                message = "During an active call tap More → Record. Recordings are saved only on this phone and appear here to play or delete."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 24.dp)
            ) {
                item(key = "recording_note") {
                    Text(
                        text = "Saved only on this phone. Android blocks third-party apps from the direct call audio stream, so recordings use the microphone — keep Speaker on for the best chance of capturing both sides.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                    )
                }
                items(recordings, key = { it.path }) { item ->
                    RecordingRow(
                        item = item,
                        playing = playback.playingPath == item.path,
                        onPlay = { playback.toggle(item) },
                        onDelete = { pendingDelete = item }
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }

    pendingDelete?.let { item ->
        ConfirmDialog(
            title = "Delete recording?",
            message = "${item.title} will be permanently deleted from this phone.",
            onConfirm = {
                if (playback.playingPath == item.path) playback.release()
                val deleted = RecordingsRepository.delete(item)
                recordings = RecordingsRepository.list(context)
                Toast.makeText(
                    context,
                    if (deleted) "Recording deleted" else "Could not delete recording",
                    Toast.LENGTH_SHORT
                ).show()
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
internal fun RecordingRow(
    item: RecordingItem,
    playing: Boolean,
    onPlay: () -> Unit,
    onDelete: () -> Unit
) {
    val date = remember(item.createdAtMillis) {
        SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(item.createdAtMillis))
    }
    val size = remember(item.sizeBytes) {
        if (item.sizeBytes >= 1_048_576L) {
            String.format(Locale.US, "%.1f MB", item.sizeBytes / 1_048_576.0)
        } else {
            "${(item.sizeBytes / 1024L).coerceAtLeast(1L)} KB"
        }
    }
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_record),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = item.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "$date · $size",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (playing) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Playing…",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        IconButton(onClick = onPlay) {
            Icon(
                painter = painterResource(if (playing) R.drawable.ic_stop else R.drawable.ic_play_arrow),
                contentDescription = if (playing) "Stop playback" else "Play recording",
                tint = MaterialTheme.colorScheme.primary
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                painter = painterResource(R.drawable.ic_delete),
                contentDescription = "Delete recording",
                tint = MaterialTheme.colorScheme.error
            )
        }
    }
}
