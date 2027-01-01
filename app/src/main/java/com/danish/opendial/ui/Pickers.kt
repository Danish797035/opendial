package com.danish.opendial.ui

import android.content.ActivityNotFoundException
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.danish.opendial.ui.components.BuiltInWallpapers
import com.danish.opendial.ui.components.Wallpaper
import androidx.compose.ui.unit.sp
import com.danish.opendial.data.BackgroundType
import com.danish.opendial.ui.components.AnimatedCallBackground
import com.danish.opendial.ui.components.GradientWallpaper
import com.danish.opendial.util.AnimatedThemeCatalog
import java.io.File

/**
 * Lets the user choose a built-in gradient, an image or a video as a call-screen
 * background. The media launchers use the Storage Access Framework, so OpenDial
 * needs no storage permission and the file is copied into app-private storage.
 */
@Composable
fun BackgroundPickerDialog(
    title: String,
    currentType: BackgroundType,
    currentPath: String?,
    onPickGradient: (String) -> Unit,
    onPickMedia: (Uri, BackgroundType) -> Unit,
    onRemove: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val imageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            onPickMedia(uri, BackgroundType.IMAGE)
            onDismiss()
        }
    }
    val videoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            onPickMedia(uri, BackgroundType.VIDEO)
            onDismiss()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    "Live Animated · 0 MB Offline",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                AnimatedThemeCatalog.themes.chunked(4).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { spec ->
                            val selected = currentType == BackgroundType.GRADIENT && currentPath == spec.id
                            val shape = RoundedCornerShape(12.dp)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        onPickGradient(spec.id)
                                        onDismiss()
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(0.74f)
                                        .clip(shape)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.onSurface
                                            else Color.White.copy(alpha = 0.14f),
                                            shape = shape
                                        )
                                ) {
                                    AnimatedCallBackground(
                                        themeId = spec.id,
                                        modifier = Modifier.fillMaxSize(),
                                        animate = true
                                    )
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(4.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(Color.Black.copy(alpha = 0.56f))
                                            .padding(horizontal = 4.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(Color(spec.accent1Hex))
                                        )
                                        Text(
                                            text = "LIVE",
                                            color = Color.White,
                                            fontSize = 7.sp,
                                            lineHeight = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.4.sp
                                        )
                                    }
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = spec.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        repeat(4 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Built-in gradients",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                BuiltInWallpapers.chunked(4).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { wall ->
                            val selected = currentType == BackgroundType.GRADIENT && currentPath == wall.id
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        onPickGradient(wall.id)
                                        onDismiss()
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                GradientWallpaper(
                                    wallpaper = wall,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .then(
                                            if (selected) Modifier.border(
                                                3.dp,
                                                MaterialTheme.colorScheme.onSurface,
                                                RoundedCornerShape(14.dp)
                                            ) else Modifier
                                        )
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    wall.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        repeat(4 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Your own media",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            try {
                                imageLauncher.launch("image/*")
                            } catch (_: ActivityNotFoundException) {
                                Toast.makeText(context, "No file picker app available", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Image", maxLines = 1) }
                    OutlinedButton(
                        onClick = {
                            try {
                                videoLauncher.launch("video/*")
                            } catch (_: ActivityNotFoundException) {
                                Toast.makeText(context, "No file picker app available", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Video", maxLines = 1) }
                }
                if (currentType != BackgroundType.NONE && onRemove != null) {
                    Spacer(Modifier.height(4.dp))
                    TextButton(
                        onClick = {
                            onRemove()
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Remove background", color = MaterialTheme.colorScheme.error) }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    "Picked files are copied into OpenDial's private storage. Up to 100 MB.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun RingtonePickerDialog(
    title: String,
    subtitle: String,
    mime: String,
    currentPath: String?,
    onPick: (Uri) -> Unit,
    onRemove: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            onPick(uri)
            onDismiss()
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Text(
                    currentPath?.let { "Current: ${File(it).name}" } ?: "Current: system default",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                try {
                    launcher.launch(mime)
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(context, "No file picker app available", Toast.LENGTH_SHORT).show()
                }
            }) { Text("Choose file") }
        },
        dismissButton = {
            Row {
                if (currentPath != null && onRemove != null) {
                    TextButton(onClick = {
                        onRemove()
                        onDismiss()
                    }) { Text("Remove", color = MaterialTheme.colorScheme.error) }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

private val QuickEmojis = listOf("❤️", "😍", "😎", "🥳", "🔥", "✨", "💯", "🥰", "😂", "🤩", "😇", "🚀", "🎧", "☕", "🍕", "🌙", "💼", "🏠")

@Composable
fun EmojiStatusDialog(
    initialEmoji: String,
    initialText: String,
    onSave: (String, String) -> Unit,
    onRemove: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    var emoji by remember { mutableStateOf(initialEmoji) }
    var text by remember { mutableStateOf(initialText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Call status") },
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    "This emoji and text appear on the call screen when this contact calls.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                LivePreviewCard(label = "Live preview", frameWidth = 108.dp) {
                    CallStatusLivePreview(emoji = emoji, text = text)
                }
                Spacer(Modifier.height(10.dp))
                QuickEmojis.chunked(6).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        row.forEach { item ->
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (emoji == item) MaterialTheme.colorScheme.primaryContainer
                                        else Color.Transparent
                                    )
                                    .clickable { emoji = if (emoji == item) "" else item },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(item, fontSize = 20.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = emoji,
                    onValueChange = { emoji = it.take(8) },
                    label = { Text("Emoji") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(60) },
                    label = { Text("Status text") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(emoji.trim(), text.trim())
                    onDismiss()
                },
                enabled = emoji.isNotBlank() || text.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = {
            Row {
                if (onRemove != null) {
                    TextButton(onClick = {
                        onRemove()
                        onDismiss()
                    }) { Text("Remove", color = MaterialTheme.colorScheme.error) }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

@Composable
fun StatusChip(emoji: String, text: String, modifier: Modifier = Modifier) {
    val label = listOf(emoji, text).filter { it.isNotBlank() }.joinToString(" ")
    if (label.isBlank()) return
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color.Black.copy(alpha = 0.28f))
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
