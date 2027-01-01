package com.danish.opendial.ui.components

import android.media.MediaPlayer
import android.widget.VideoView
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.danish.opendial.R
import com.danish.opendial.ui.theme.LocalAccentColor
import com.danish.opendial.data.BackgroundManager
import com.danish.opendial.data.BackgroundType
import com.danish.opendial.data.ContactItem
import com.danish.opendial.data.ContactsRepository
import com.danish.opendial.util.AnimatedThemeCatalog
import com.danish.opendial.util.PhoneUtils
import com.danish.opendial.util.RecentsStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val AvatarPalette = listOf(
    Color(0xFFFF365A),
    Color(0xFF7C3AED),
    Color(0xFF2563EB),
    Color(0xFF0891B2),
    Color(0xFF16A34A),
    Color(0xFFEA580C),
    Color(0xFFDB2777)
)

// ---- built-in call-screen wallpapers ------------------------------------

data class Wallpaper(val id: String, val label: String, val colors: List<Color>)

val BuiltInWallpapers: List<Wallpaper> = listOf(
    Wallpaper("rose", "Rose", listOf(Color(0xFFFF365A), Color(0xFFB3123A), Color(0xFF3A0614))),
    Wallpaper("sunset", "Sunset", listOf(Color(0xFFFF7E5F), Color(0xFFFEB47B), Color(0xFF6B2D5C))),
    Wallpaper("violet", "Violet", listOf(Color(0xFF7C3AED), Color(0xFF4C1D95), Color(0xFF140726))),
    Wallpaper("ocean", "Ocean", listOf(Color(0xFF0EA5E9), Color(0xFF1D4ED8), Color(0xFF0A1A3F))),
    Wallpaper("mint", "Mint", listOf(Color(0xFF34D399), Color(0xFF0F766E), Color(0xFF04221F))),
    Wallpaper("peach", "Peach", listOf(Color(0xFFFFB4A2), Color(0xFFE5989B), Color(0xFF6D2E46))),
    Wallpaper("midnight", "Midnight", listOf(Color(0xFF1F2937), Color(0xFF0F172A), Color(0xFF000000))),
    Wallpaper("lime", "Lime", listOf(Color(0xFFA3E635), Color(0xFF4D7C0F), Color(0xFF14200A))),
    Wallpaper("coral", "Coral", listOf(Color(0xFFFF6F91), Color(0xFFFF9671), Color(0xFF5B1A3A))),
    Wallpaper("lavender", "Lavender", listOf(Color(0xFFC084FC), Color(0xFF7E22CE), Color(0xFF2A0B45))),
    Wallpaper("sky", "Sky", listOf(Color(0xFF7DD3FC), Color(0xFF2563EB), Color(0xFF0B1E4B))),
    Wallpaper("graphite", "Graphite", listOf(Color(0xFF6B7280), Color(0xFF374151), Color(0xFF111827)))
)

fun wallpaperById(id: String?): Wallpaper? = BuiltInWallpapers.firstOrNull { it.id == id }

fun wallpaperLabel(id: String?): String? =
    AnimatedThemeCatalog.labelFor(id) ?: wallpaperById(id)?.label

@Composable
fun GradientWallpaper(wallpaper: Wallpaper, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(
            Brush.linearGradient(colors = wallpaper.colors)
        )
    )
}

// ---- avatar --------------------------------------------------------------

private val BlueAvatarGradient = listOf(Color(0xFF00C8FC), Color(0xFF00A0F7), Color(0xFF5848F1))
private val PinkAvatarGradient = listOf(Color(0xFFF86290), Color(0xFFF34082), Color(0xFFE51F76))
private val UnknownDarkGradient = listOf(Color(0xFF283444), Color(0xFF1D2632))
private val UnknownLightGradient = listOf(Color(0xFFEAF1FB), Color(0xFFDCE7F7))

@Composable
fun ContactAvatar(
    name: String?,
    number: String,
    contactId: Long,
    size: Dp,
    modifier: Modifier = Modifier,
    gradient: Boolean = false
) {
    val context = LocalContext.current
    val image by produceState<ImageBitmap?>(
        initialValue = if (contactId > 0) ContactsRepository.peekAvatar(contactId) else null,
        contactId
    ) {
        value = if (contactId > 0) {
            withContext(Dispatchers.IO) { ContactsRepository.loadAvatar(context, contactId) }
        } else {
            null
        }
    }
    val cleanName = name?.trim().orEmpty()
    val isUnknownNumber = contactId <= 0L && (
        cleanName.isEmpty() ||
            cleanName.none { it.isLetter() } ||
            cleanName.equals("Unknown", ignoreCase = true)
        )
    val darkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val displayName = cleanName.ifEmpty { number }
    val color = AvatarPalette[(displayName.hashCode() and 0x7fffffff) % AvatarPalette.size]
    val initial = PhoneUtils.initials(name, number)
    val gradientColors = if (RecentsStyle.avatarGradient(initial) == "blue") BlueAvatarGradient else PinkAvatarGradient
    val bgModifier = when {
        gradient -> Modifier.background(Brush.linearGradient(gradientColors))
        isUnknownNumber -> Modifier
            .background(Brush.linearGradient(if (darkSurface) UnknownDarkGradient else UnknownLightGradient))
            .border(
                width = 1.dp,
                color = if (darkSurface) Color.White.copy(alpha = 0.10f) else Color(0xFF2563EB).copy(alpha = 0.12f),
                shape = CircleShape
            )
        else -> Modifier.background(color)
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .then(bgModifier),
        contentAlignment = Alignment.Center
    ) {
        when {
            image != null -> Image(
                bitmap = image!!,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            isUnknownNumber -> Icon(
                painter = painterResource(R.drawable.ic_person),
                contentDescription = null,
                tint = when {
                    gradient -> Color.White
                    darkSurface -> Color(0xFFAFC6E6)
                    else -> Color(0xFF3E5B82)
                },
                modifier = Modifier.size((size.value * 0.56f).dp)
            )
            else -> {
                val initialFontSize = with(LocalDensity.current) {
                    (size * if (gradient) 0.42f else 0.4f).toSp()
                }
                Text(
                    text = initial,
                    color = Color.White,
                    fontWeight = if (gradient) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = initialFontSize
                )
            }
        }
    }
}

// ---- call background -----------------------------------------------------

@Composable
fun CallBackgroundView(
    path: String?,
    type: BackgroundType,
    modifier: Modifier = Modifier,
    allowVideo: Boolean = true,
    blurRadius: Int = 0,
    tintPercent: Int = 0,
    wallpaperId: String? = null
) {
    Box(
        modifier = modifier.background(Color(0xFF0F131A))
    ) {
        when {
            type == BackgroundType.IMAGE && path != null -> {
                val bitmap by produceState<ImageBitmap?>(initialValue = null, path) {
                    value = withContext(Dispatchers.IO) {
                        BackgroundManager.loadImageBitmap(path, 1600)
                    }
                }
                bitmap?.let {
                    Image(
                        bitmap = it,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (blurRadius > 0) Modifier.blur(blurRadius.dp) else Modifier)
                    )
                }
            }
            type == BackgroundType.VIDEO && path != null && allowVideo -> {
                key(path) {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (blurRadius > 0) Modifier.blur(blurRadius.dp) else Modifier),
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                setVideoPath(path)
                                setOnPreparedListener { mp ->
                                    mp.isLooping = true
                                    mp.setVolume(0f, 0f)
                                    mp.setVideoScalingMode(MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING)
                                    start()
                                }
                                setOnErrorListener { _, _, _ -> true }
                            }
                        },
                        onRelease = { view ->
                            try {
                                view.stopPlayback()
                            } catch (_: Exception) {
                            }
                        }
                    )
                }
            }
            type == BackgroundType.VIDEO && path != null -> {
                val bitmap by produceState<ImageBitmap?>(initialValue = null, path) {
                    value = withContext(Dispatchers.IO) {
                        var retriever: android.media.MediaMetadataRetriever? = null
                        try {
                            retriever = android.media.MediaMetadataRetriever()
                            retriever.setDataSource(path)
                            val frame = retriever.getFrameAtTime(0)
                            frame?.asImageBitmap()
                        } catch (_: Exception) {
                            null
                        } finally {
                            try {
                                retriever?.release()
                            } catch (_: Exception) {
                            }
                        }
                    }
                }
                bitmap?.let {
                    Image(
                        bitmap = it,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            type == BackgroundType.GRADIENT &&
                (AnimatedThemeCatalog.isAnimated(wallpaperId) || AnimatedThemeCatalog.isAnimated(path)) -> {
                val animId = wallpaperId?.takeIf { AnimatedThemeCatalog.isAnimated(it) }
                    ?: path?.takeIf { AnimatedThemeCatalog.isAnimated(it) }
                    ?: AnimatedThemeCatalog.themes.first().id
                AnimatedCallBackground(
                    themeId = animId,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                val wall = wallpaperById(wallpaperId) ?: BuiltInWallpapers.first()
                GradientWallpaper(wall, Modifier.fillMaxSize())
            }
        }
        if (tintPercent > 0) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = tintPercent / 100f))
            )
        }
    }
}

// ---- generic building blocks --------------------------------------------

@Composable
fun TopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .height(64.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        } else {
            Spacer(Modifier.width(16.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        actions()
        Spacer(Modifier.width(4.dp))
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = LocalAccentColor.current,
        fontWeight = FontWeight.Medium,
        modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 8.dp)
    )
}

/**
 * Material 3 preference row, matching the reference dialer's settings list:
 * 26dp icon in a 56dp leading column, 16sp title, 14sp grey summary.
 */
@Composable
fun SettingRow(
    title: String,
    subtitle: String? = null,
    @DrawableRes iconRes: Int? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    enabled: Boolean = true,
    showChevron: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null && enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (iconRes != null) {
            Box(
                modifier = Modifier.width(56.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = if (enabled) iconTint else iconTint.copy(alpha = 0.38f),
                    modifier = Modifier.size(26.dp)
                )
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        } else if (showChevron) {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SwitchRow(
    title: String,
    subtitle: String? = null,
    @DrawableRes iconRes: Int? = null,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    SettingRow(
        title = title,
        subtitle = subtitle,
        iconRes = iconRes,
        iconTint = iconTint,
        enabled = enabled,
        onClick = { if (enabled) onCheckedChange(!checked) },
        trailing = {
            Switch(checked = checked, enabled = enabled, onCheckedChange = onCheckedChange)
        }
    )
}

@Composable
fun RadioRow(
    title: String,
    subtitle: String? = null,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceContainerHighest
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Box(
                    Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onPrimary)
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun EmptyState(
    @DrawableRes iconRes: Int,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Button(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@Composable
fun PermissionPrompt(
    @DrawableRes iconRes: Int,
    title: String,
    message: String,
    buttonText: String,
    onButtonClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        Button(onClick = onButtonClick) { Text(buttonText) }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = "Delete",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// ---- dialogs -------------------------------------------------------------

@Composable
fun ContactPickerDialog(
    contacts: List<ContactItem>,
    title: String,
    onPick: (ContactItem) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(contacts, query) {
        val q = query.trim()
        if (q.isEmpty()) contacts
        else {
            val digits = q.filter { it.isDigit() }
            contacts.filter { c ->
                c.name.contains(q, ignoreCase = true) ||
                    c.number.contains(q, ignoreCase = true) ||
                    (digits.isNotEmpty() && c.normalized.contains(digits))
            }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search contacts") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                if (contacts.isEmpty()) {
                    Text(
                        text = "No contacts available. Allow contacts permission and refresh first.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (filtered.isEmpty()) {
                    Text(
                        text = "No matching contact.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp)
                    ) {
                        items(filtered, key = { "${it.contactId}:${it.normalized}" }) { contact ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onPick(contact) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ContactAvatar(
                                    name = contact.name,
                                    number = contact.number,
                                    contactId = contact.contactId,
                                    size = 40.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = contact.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = contact.number,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun MultiContactPickerDialog(
    contacts: List<ContactItem>,
    title: String,
    initiallySelected: Set<String> = emptySet(),
    confirmLabel: String = "Done",
    onConfirm: (List<ContactItem>) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(initiallySelected) }
    val matchedSelected = remember(contacts, selected) {
        contacts.filter { it.normalized in selected }.distinctBy { it.normalized }
    }
    val unmatchedCount = remember(contacts, selected) {
        val known = contacts.map { it.normalized }.toSet()
        selected.count { it !in known }
    }
    val filtered = remember(contacts, query) {
        val q = query.trim()
        if (q.isEmpty()) contacts
        else contacts.filter {
            it.name.contains(q, ignoreCase = true) || it.number.contains(q, ignoreCase = true)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search contacts") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (unmatchedCount > 0) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "$unmatchedCount selected number${if (unmatchedCount == 1) "" else "s"} not in contacts will be omitted.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(8.dp))
                if (filtered.isEmpty()) {
                    Text(
                        text = "No matching contact.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp)) {
                        items(filtered, key = { "${it.contactId}:${it.normalized}" }) { contact ->
                            val checked = contact.normalized in selected
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selected = if (checked) selected - contact.normalized
                                        else selected + contact.normalized
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { value ->
                                        selected = if (value) selected + contact.normalized
                                        else selected - contact.normalized
                                    }
                                )
                                ContactAvatar(contact.name, contact.number, contact.contactId, 36.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(contact.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                                    Text(
                                        contact.number,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onConfirm(matchedSelected)
            }) { Text("$confirmLabel (${matchedSelected.size})") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun TextEntryDialog(
    title: String,
    label: String,
    initialValue: String = "",
    confirmLabel: String = "Save",
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember(initialValue) { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text(label) },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(text.trim()) },
                enabled = text.isNotBlank()
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
