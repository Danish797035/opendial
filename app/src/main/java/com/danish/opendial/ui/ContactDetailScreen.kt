package com.danish.opendial.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.CallLog
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danish.opendial.DialerViewModel
import com.danish.opendial.LocalPrivateLocked
import com.danish.opendial.LocalRequirePrivateAccess
import com.danish.opendial.R
import com.danish.opendial.data.BackgroundType
import com.danish.opendial.data.CallLogItem
import com.danish.opendial.data.ContactsRepository
import com.danish.opendial.data.RecordingItem
import com.danish.opendial.data.RecordingsRepository
import com.danish.opendial.ui.components.ConfirmDialog
import com.danish.opendial.ui.components.ContactAvatar
import com.danish.opendial.ui.components.EmptyState
import com.danish.opendial.ui.components.SettingRow
import com.danish.opendial.ui.components.TopBar
import com.danish.opendial.ui.components.wallpaperLabel
import com.danish.opendial.ui.theme.CallGreen
import com.danish.opendial.ui.theme.LocalUiStyle
import com.danish.opendial.ui.theme.MissedRed
import com.danish.opendial.ui.theme.OutgoingGreen
import com.danish.opendial.util.ContactShortcuts
import com.danish.opendial.util.PhoneUtils
import com.danish.opendial.util.RecentsStyle
import com.danish.opendial.util.RecordingNaming
import com.danish.opendial.util.VCardBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun ContactDetailScreen(
    vm: DialerViewModel,
    rawNumber: String,
    onBack: () -> Unit,
    onOpenHistory: (String) -> Unit,
    onRequestCallScreening: () -> Unit
) {
    val context = LocalContext.current
    val uiStyle = LocalUiStyle.current
    val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val privateLocked = LocalPrivateLocked.current
    val requirePrivateAccess = LocalRequirePrivateAccess.current

    val normalized = PhoneUtils.normalize(rawNumber)
    val contact = vm.findContact(rawNumber)
    val displayNumber = contact?.number ?: rawNumber
    val formattedNumber = PhoneUtils.formatDisplayNumber(displayNumber)
    val hasSavedName = contact != null && contact.name.isNotBlank()
    val displayName = if (hasSavedName) contact!!.name else formattedNumber.ifBlank { displayNumber.ifBlank { "Unknown" } }
    val custom = vm.custom.contacts.firstOrNull { it.number == normalized }
    val isFavourite = vm.isFavourite(rawNumber)
    val isBlocked = normalized.isNotEmpty() && normalized in vm.custom.blockedNumbers

    var pickerTarget by remember { mutableStateOf<String?>(null) }
    var showStatusDialog by remember { mutableStateOf(false) }
    var showGroupDialog by remember { mutableStateOf(false) }

    val email by produceState<String?>(initialValue = null, contact?.contactId) {
        val c = contact
        value = if (c != null) {
            withContext(Dispatchers.IO) { ContactsRepository.loadEmail(context, c.contactId) }
        } else null
    }
    val cleanEmail = email?.trim()?.takeIf { it.isNotEmpty() }

    val callLog by vm.callLog.collectAsState()
    val history = remember(callLog, normalized) {
        if (normalized.isEmpty()) emptyList()
        else callLog.filter { PhoneUtils.normalize(it.number) == normalized }
    }
    val matchingNotesCount = remember(vm.notes, normalized) {
        if (normalized.isEmpty()) 0
        else vm.notes.count { PhoneUtils.normalize(it.number) == normalized }
    }
    val waPhone = remember(displayNumber, vm.whatsAppIndex) { vm.whatsAppPhone(displayNumber) }

    val heroShape = RoundedCornerShape(uiStyle.cardCorner.coerceIn(18.dp, 26.dp))
    val sectionShape = RoundedCornerShape(uiStyle.cardCorner.coerceIn(16.dp, 22.dp))
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (darkTheme) 0.28f else 0.45f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopBar(
            title = "",
            onBack = onBack,
            actions = {
                if (contact != null) {
                    IconButton(onClick = { vm.toggleFavourite(contact) }) {
                        Icon(
                            painterResource(if (isFavourite) R.drawable.ic_star else R.drawable.ic_star_border),
                            contentDescription = if (isFavourite) "Remove favourite" else "Add favourite",
                            tint = if (isFavourite) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (displayNumber.isNotBlank() || cleanEmail != null) {
                    IconButton(
                        onClick = {
                            shareContact(
                                context = context,
                                name = contact?.name.orEmpty(),
                                phone = formattedNumber.ifBlank { displayNumber },
                                email = cleanEmail
                            )
                        }
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_share),
                            contentDescription = "Share contact",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (displayNumber.isNotBlank()) {
                    IconButton(
                        onClick = {
                            ContactShortcuts.pinContact(context, displayName, displayNumber)
                        }
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_ios_share_fill),
                            contentDescription = "Pin shortcut to home screen",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
        ) {
            Spacer(Modifier.height(4.dp))
            ProfileSurfaceCard(
                shape = heroShape,
                isGlass = uiStyle.isGlass,
                darkTheme = darkTheme,
                accentTint = MaterialTheme.colorScheme.primary
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(98.dp)
                            .border(
                                width = 2.dp,
                                brush = Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = if (darkTheme) 0.78f else 0.65f),
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.20f),
                                        CallGreen.copy(alpha = 0.45f)
                                    )
                                ),
                                shape = CircleShape
                            )
                            .padding(5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ContactAvatar(
                            name = contact?.name,
                            number = displayNumber,
                            contactId = contact?.contactId ?: -1L,
                            size = 88.dp
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (hasSavedName && formattedNumber.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = formattedNumber,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (custom != null && custom.hasStatus) {
                        Spacer(Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (uiStyle.isGlass) 0.85f else 1f))
                                .clickable { showStatusDialog = true }
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = listOf(custom.statusEmoji, custom.statusText)
                                    .filter { it.isNotBlank() }.joinToString(" "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DetailAction(
                            icon = R.drawable.ic_call,
                            label = "Call",
                            tint = CallGreen,
                            isGlass = uiStyle.isGlass,
                            darkTheme = darkTheme,
                            modifier = Modifier.weight(1f)
                        ) { PhoneUtils.call(context, displayNumber) }
                        DetailAction(
                            icon = R.drawable.ic_chat,
                            label = "Message",
                            isGlass = uiStyle.isGlass,
                            darkTheme = darkTheme,
                            modifier = Modifier.weight(1f)
                        ) { PhoneUtils.sendSms(context, displayNumber) }
                        if (waPhone != null) {
                            DetailAction(
                                icon = R.drawable.ic_whatsapp,
                                label = "WhatsApp",
                                tint = Color(0xFF25D366),
                                isGlass = uiStyle.isGlass,
                                darkTheme = darkTheme,
                                modifier = Modifier.weight(1f)
                            ) { PhoneUtils.openWhatsApp(context, displayNumber, waPhone) }
                        }
                        if (cleanEmail != null) {
                            DetailAction(
                                icon = R.drawable.ic_email,
                                label = "Mail",
                                isGlass = uiStyle.isGlass,
                                darkTheme = darkTheme,
                                modifier = Modifier.weight(1f)
                            ) { PhoneUtils.sendEmail(context, cleanEmail) }
                        }
                        DetailAction(
                            icon = if (contact == null) R.drawable.ic_person_add else R.drawable.ic_edit,
                            label = if (contact == null) "Save" else "Edit",
                            isGlass = uiStyle.isGlass,
                            darkTheme = darkTheme,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (contact == null) PhoneUtils.addToContacts(context, displayNumber)
                            else PhoneUtils.viewContact(context, contact.contactId)
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            SectionTitle("Contact info")
            ProfileSurfaceCard(
                shape = sectionShape,
                isGlass = uiStyle.isGlass,
                darkTheme = darkTheme
            ) {
                if (displayNumber.isNotBlank()) {
                    ContactInfoRow(
                        leadingIcon = R.drawable.ic_call,
                        label = "Mobile",
                        value = formattedNumber.ifBlank { displayNumber },
                        primaryActionIcon = R.drawable.ic_call,
                        primaryActionDesc = "Call $displayName",
                        primaryActionTint = CallGreen,
                        onCopy = {
                            copyToClipboard(
                                context = context,
                                label = "Phone number",
                                value = displayNumber,
                                okMessage = "Number copied",
                                errorMessage = "Could not copy number"
                            )
                        },
                        onPrimaryAction = { PhoneUtils.call(context, displayNumber) }
                    )
                }
                if (cleanEmail != null) {
                    if (displayNumber.isNotBlank()) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = dividerColor
                        )
                    }
                    ContactInfoRow(
                        leadingIcon = R.drawable.ic_email,
                        label = "Email",
                        value = cleanEmail,
                        primaryActionIcon = R.drawable.ic_email,
                        primaryActionDesc = "Send email to $cleanEmail",
                        primaryActionTint = MaterialTheme.colorScheme.primary,
                        onCopy = {
                            copyToClipboard(
                                context = context,
                                label = "Email",
                                value = cleanEmail,
                                okMessage = "Email copied",
                                errorMessage = "Could not copy email"
                            )
                        },
                        onPrimaryAction = { PhoneUtils.sendEmail(context, cleanEmail) }
                    )
                }
                if (displayNumber.isNotBlank() || cleanEmail != null) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = dividerColor
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent calls",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    if (history.isNotEmpty()) {
                        TextButton(onClick = { onOpenHistory(displayNumber) }) {
                            Text("See all →", maxLines = 1)
                        }
                    }
                }
                if (history.isEmpty()) {
                    Text(
                        text = "No calls with this number yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp)
                    )
                } else {
                    history.take(3).forEach { item ->
                        InlineRecentCallRow(
                            item = item,
                            onClick = { onOpenHistory(displayNumber) }
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                }
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = dividerColor
                )
                NotesSummaryRow(
                    privateLocked = privateLocked,
                    noteCount = matchingNotesCount,
                    onUnlock = { requirePrivateAccess {} }
                )
            }

            Spacer(Modifier.height(16.dp))
            SectionTitle("Customize call")
            ProfileSurfaceCard(
                shape = sectionShape,
                isGlass = uiStyle.isGlass,
                darkTheme = darkTheme
            ) {
                val bgSummary = when {
                    custom == null || custom.backgroundType == BackgroundType.NONE -> "Default background"
                    custom.backgroundType == BackgroundType.GRADIENT -> {
                        val wallLabel = wallpaperLabel(custom.backgroundPath) ?: "Gradient"
                        if (custom.backgroundPath?.startsWith("anim:") == true) "Live: $wallLabel"
                        else "Built-in: $wallLabel"
                    }
                    custom.backgroundType == BackgroundType.IMAGE -> "Image background"
                    else -> "Video background"
                }
                SettingRow(
                    title = "Call screen background",
                    subtitle = bgSummary,
                    iconRes = R.drawable.ic_wallpaper,
                    onClick = { pickerTarget = "background" }
                )
                SettingRow(
                    title = "Ringtone",
                    subtitle = custom?.ringtonePath?.let { "Custom: ${File(it).name}" } ?: "System default",
                    iconRes = R.drawable.ic_music_note,
                    onClick = { pickerTarget = "ringtone" }
                )
                SettingRow(
                    title = "Video ringtone",
                    subtitle = custom?.videoRingtonePath?.let { "Custom video: ${File(it).name}" } ?: "Off",
                    iconRes = R.drawable.ic_movie,
                    onClick = { pickerTarget = "video_ringtone" }
                )
                SettingRow(
                    title = "Call status",
                    subtitle = custom?.takeIf { it.hasStatus }?.let {
                        listOf(it.statusEmoji, it.statusText).filter { s -> s.isNotBlank() }.joinToString(" ")
                    } ?: "No emoji or text",
                    iconRes = R.drawable.ic_mood,
                    onClick = { showStatusDialog = true }
                )
                val groupName = custom?.groupId?.let { gid -> vm.custom.groups.firstOrNull { it.id == gid }?.name }
                    ?: vm.custom.groups.firstOrNull { normalized in it.numbers }?.name
                SettingRow(
                    title = "Call group",
                    subtitle = groupName ?: "No group",
                    iconRes = R.drawable.ic_groups,
                    onClick = { showGroupDialog = true }
                )
                SettingRow(
                    title = "Block this number",
                    subtitle = if (vm.isCallScreeningRole)
                        "Blocked callers are rejected automatically"
                    else "Needs call screening access to reject automatically",
                    iconRes = R.drawable.ic_block,
                    iconTint = MaterialTheme.colorScheme.error,
                    onClick = null,
                    trailing = {
                        Switch(
                            checked = isBlocked,
                            onCheckedChange = { checked -> vm.setBlocked(displayNumber, checked) }
                        )
                    }
                )
            }

            if (!vm.isCallScreeningRole) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Blocked numbers and profile reject rules work when OpenDial has call screening access.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = onRequestCallScreening) { Text("Allow") }
                }
            }
        }
    }

    when (pickerTarget) {
        "background" -> BackgroundPickerDialog(
            title = "Call screen background",
            currentType = custom?.backgroundType ?: BackgroundType.NONE,
            currentPath = custom?.backgroundPath,
            onPickGradient = { id -> vm.setContactGradient(displayNumber, id) },
            onPickMedia = { uri, type -> vm.setContactBackground(displayNumber, uri, type) },
            onRemove = { vm.removeContactBackground(displayNumber) },
            onDismiss = { pickerTarget = null }
        )
        "ringtone" -> RingtonePickerDialog(
            title = "Contact ringtone",
            subtitle = "Pick an audio file to play when this contact calls. OpenDial copies it into private storage and silences the system ringer for this call.",
            mime = "audio/*",
            currentPath = custom?.ringtonePath,
            onPick = { uri -> vm.setContactRingtone(displayNumber, uri, false) },
            onRemove = { vm.clearContactRingtone(displayNumber, false) },
            onDismiss = { pickerTarget = null }
        )
        "video_ringtone" -> RingtonePickerDialog(
            title = "Video ringtone",
            subtitle = "Pick a video file. Its video plays full screen and its audio plays as the ringtone when this contact calls.",
            mime = "video/*",
            currentPath = custom?.videoRingtonePath,
            onPick = { uri -> vm.setContactRingtone(displayNumber, uri, true) },
            onRemove = { vm.clearContactRingtone(displayNumber, true) },
            onDismiss = { pickerTarget = null }
        )
    }

    if (showStatusDialog) {
        EmojiStatusDialog(
            initialEmoji = custom?.statusEmoji.orEmpty(),
            initialText = custom?.statusText.orEmpty(),
            onSave = { emoji, text -> vm.setContactStatus(displayNumber, emoji, text) },
            onRemove = if (custom != null && custom.hasStatus) {
                { vm.removeContactStatus(displayNumber) }
            } else null,
            onDismiss = { showStatusDialog = false }
        )
    }

    if (showGroupDialog) {
        val assignedFromContact = custom?.groupId
        val assignedFromGroup = vm.custom.groups.firstOrNull { normalized in it.numbers }?.id
        val currentGroup = assignedFromContact ?: assignedFromGroup
        AlertDialog(
            onDismissRequest = { showGroupDialog = false },
            title = { Text("Call group") },
            text = {
                Column(Modifier.fillMaxWidth()) {
                    GroupChoiceRow("No group", selected = currentGroup == null) {
                        vm.setContactGroup(displayNumber, null)
                        vm.custom.groups.filter { normalized in it.numbers }.forEach { group ->
                            vm.updateGroup(group.copy(numbers = group.numbers - normalized))
                        }
                        showGroupDialog = false
                    }
                    vm.custom.groups.forEach { group ->
                        GroupChoiceRow(group.name, selected = currentGroup == group.id) {
                            vm.setContactGroup(displayNumber, group.id)
                            vm.custom.groups.filter { it.id != group.id && normalized in it.numbers }.forEach { other ->
                                vm.updateGroup(other.copy(numbers = other.numbers - normalized))
                            }
                            showGroupDialog = false
                        }
                    }
                    if (vm.custom.groups.isEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "No groups yet. Create one from the drawer › Manage Calls › Groups.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGroupDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun GroupChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painterResource(if (selected) R.drawable.ic_check_circle else R.drawable.ic_groups),
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
private fun ProfileSurfaceCard(
    shape: Shape,
    isGlass: Boolean,
    darkTheme: Boolean,
    accentTint: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    if (isGlass) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(shape)
                .liquidGlassCard(
                    shape = shape,
                    darkTheme = darkTheme,
                    accentTint = accentTint,
                    borderWidth = 1.dp
                ),
            content = content
        )
    } else {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = shape,
            color = if (darkTheme) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface,
            tonalElevation = if (accentTint != null) 2.dp else 1.dp,
            shadowElevation = if (darkTheme) 0.dp else 1.dp,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (darkTheme) 0.30f else 0.45f)
            )
        ) {
            Column(modifier = Modifier.fillMaxWidth(), content = content)
        }
    }
}

@Composable
private fun ContactInfoRow(
    leadingIcon: Int,
    label: String,
    value: String,
    primaryActionIcon: Int,
    primaryActionDesc: String,
    primaryActionTint: Color,
    onCopy: () -> Unit,
    onPrimaryAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(leadingIcon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onCopy) {
            Icon(
                painterResource(R.drawable.ic_content_copy_fill),
                contentDescription = "Copy $label",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        IconButton(onClick = onPrimaryAction) {
            Icon(
                painterResource(primaryActionIcon),
                contentDescription = primaryActionDesc,
                tint = primaryActionTint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun InlineRecentCallRow(
    item: CallLogItem,
    onClick: () -> Unit
) {
    val summary = RecentsStyle.googleRecordSummary(item.type, item.durationSec)
    val typeLabel = RecentsStyle.callDirectionLabel(item.type)
    val icon = callTypeIcon(item.type)
    val tint = callTypeColor(item.type)
    val isMissed = RecentsStyle.isMissedType(item.type)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painterResource(icon),
            contentDescription = typeLabel,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = summary,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = when {
                isMissed -> tint
                item.type == CallLog.Calls.OUTGOING_TYPE || item.type == CallLog.Calls.INCOMING_TYPE -> tint
                else -> MaterialTheme.colorScheme.onSurface
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = PhoneUtils.formatCallDate(item.date),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NotesSummaryRow(
    privateLocked: Boolean,
    noteCount: Int,
    onUnlock: () -> Unit
) {
    val iconRes = if (privateLocked) R.drawable.ic_lock else R.drawable.ic_notes
    val subtitle = when {
        privateLocked -> "Locked · tap History/Notes to unlock"
        noteCount == 0 -> "No notes for this number"
        noteCount == 1 -> "1 note saved"
        else -> "$noteCount notes saved"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (privateLocked) Modifier.clickable(onClick = onUnlock) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(iconRes),
                contentDescription = if (privateLocked) "Notes locked" else "Notes",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Notes",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (privateLocked) {
            Icon(
                painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private fun copyToClipboard(
    context: Context,
    label: String,
    value: String,
    okMessage: String,
    errorMessage: String
) {
    try {
        val cm = context.getSystemService(ClipboardManager::class.java)
        if (cm == null) {
            Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
            return
        }
        cm.setPrimaryClip(ClipData.newPlainText(label, value))
        Toast.makeText(context, okMessage, Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {
        Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
    }
}

private fun shareContact(
    context: Context,
    name: String,
    phone: String,
    email: String?
) {
    val shareText = VCardBuilder.buildShareText(name = name, phone = phone, email = email)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, name.ifBlank { phone.ifBlank { "Contact" } })
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    try {
        val chooser = Intent.createChooser(intent, "Share contact").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    } catch (_: Exception) {
        Toast.makeText(context, "No app available to share contact", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun DetailAction(
    icon: Int,
    label: String,
    tint: Color = MaterialTheme.colorScheme.primary,
    isGlass: Boolean = false,
    darkTheme: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = if (darkTheme) 0.18f else 0.12f))
                .border(
                    width = 1.dp,
                    color = tint.copy(alpha = if (isGlass) 0.34f else 0.18f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(icon), contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 6.dp)
    )
}

@Composable
fun HistoryRow(item: CallLogItem, showCallButton: Boolean, onClick: (() -> Unit)? = null) {
    val context = LocalContext.current
    val summary = com.danish.opendial.util.RecentsStyle.googleRecordSummary(item.type, item.durationSec)
    val typeLabel = com.danish.opendial.util.RecentsStyle.callDirectionLabel(item.type)
    val icon = callTypeIcon(item.type)
    val tint = callTypeColor(item.type)
    val isMissed = com.danish.opendial.util.RecentsStyle.isMissedType(item.type)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(icon), contentDescription = typeLabel, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                summary,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = when {
                    isMissed -> tint
                    item.type == CallLog.Calls.OUTGOING_TYPE || item.type == CallLog.Calls.INCOMING_TYPE -> tint
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
            Text(
                PhoneUtils.formatCallDate(item.date),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (showCallButton) {
            IconButton(onClick = { PhoneUtils.call(context, item.number) }) {
                Icon(painterResource(R.drawable.ic_call), contentDescription = "Call", tint = CallGreen)
            }
        }
    }
}

@Composable
fun ContactHistoryScreen(
    vm: DialerViewModel,
    rawNumber: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val privateLocked = LocalPrivateLocked.current
    val requirePrivateAccess = LocalRequirePrivateAccess.current
    val normalized = PhoneUtils.normalize(rawNumber)
    val contact = vm.findContact(rawNumber)
    val callLog by vm.callLog.collectAsState()
    val items = remember(callLog, normalized) {
        callLog.filter { PhoneUtils.normalize(it.number) == normalized }
    }
    var refreshTick by remember { mutableIntStateOf(0) }
    val recordings by produceState(
        emptyList<RecordingItem>(),
        rawNumber,
        contact?.name,
        privateLocked,
        refreshTick
    ) {
        value = if (privateLocked) {
            emptyList()
        } else {
            withContext(Dispatchers.IO) {
                RecordingsRepository.listForNumber(context, rawNumber, contact?.name)
            }
        }
    }
    val playback = rememberRecordingPlayback()
    var pendingDelete by remember { mutableStateOf<RecordingItem?>(null) }
    LaunchedEffect(privateLocked) {
        if (privateLocked) {
            playback.release()
            pendingDelete = null
        }
    }
    val recordingsByPath = remember(recordings) { recordings.associateBy { it.path } }
    val grouped = remember(items) { items.groupBy { PhoneUtils.formatDay(it.date) } }
    val matched = remember(items, recordings) {
        RecordingNaming.assignRecordingsToCalls(
            recordings = recordings.map {
                RecordingNaming.RecordingStamp(it.path, it.createdAtMillis)
            },
            calls = items.map {
                val start = it.date
                RecordingNaming.CallWindow(
                    id = it.id,
                    startMillis = start,
                    endMillis = start + it.durationSec.coerceAtLeast(0) * 1000L
                )
            }
        )
    }
    val unmatchedRecordings = remember(matched, recordingsByPath) {
        matched[null].orEmpty().mapNotNull { recordingsByPath[it] }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopBar(title = contact?.name ?: rawNumber, onBack = onBack)
        LazyColumn(Modifier.fillMaxSize()) {
            if (items.isEmpty()) {
                item(key = "call_history_empty") {
                    HistoryEmptyNote("No calls with this number were found in the call log.")
                }
            } else {
                grouped.forEach { (day, calls) ->
                    item(key = "day_$day") {
                        ListPill(day)
                    }
                    calls.forEach { item ->
                        item(key = "call_${item.id}") {
                            HistoryCallCard(
                                item = item,
                                contactName = contact?.name,
                                contactId = contact?.contactId ?: -1L,
                                onCall = { PhoneUtils.call(context, item.number) }
                            )
                        }
                        if (!privateLocked) {
                            matched[item.id].orEmpty().mapNotNull { recordingsByPath[it] }.forEach { rec ->
                                item(key = "rec_${rec.path}") {
                                    Box(
                                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 6.dp)
                                    ) {
                                        RecordingRow(
                                            item = rec,
                                            playing = playback.playingPath == rec.path,
                                            onPlay = { playback.toggle(rec) },
                                            onDelete = { pendingDelete = rec }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (privateLocked) {
                item(key = "recordings_locked") {
                    HistorySectionTitle("Recordings")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_lock),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        OutlinedButton(onClick = { requirePrivateAccess {} }) {
                            Text("Unlock Recordings")
                        }
                    }
                }
            } else if (unmatchedRecordings.isNotEmpty()) {
                item(key = "recordings_header") {
                    HistorySectionTitle("Recordings")
                }
                items(unmatchedRecordings, key = { "rec_${it.path}" }) { item ->
                    Box(Modifier.padding(horizontal = 12.dp)) {
                        RecordingRow(
                            item = item,
                            playing = playback.playingPath == item.path,
                            onPlay = { playback.toggle(item) },
                            onDelete = { pendingDelete = item }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
            } else if (items.isEmpty()) {
                item(key = "recordings_empty") {
                    HistoryEmptyNote("No recordings for this number. During a call tap More → Record to save one.")
                }
            }
        }
    }

    pendingDelete?.let { item ->
        ConfirmDialog(
            title = "Delete recording?",
            message = "${item.title} will be permanently deleted from this phone.",
            onConfirm = {
                if (privateLocked) {
                    pendingDelete = null
                    return@ConfirmDialog
                }
                if (playback.playingPath == item.path) playback.release()
                pendingDelete = null
                val appContext = context.applicationContext
                scope.launch {
                    val deleted = withContext(Dispatchers.IO) {
                        RecordingsRepository.delete(item, appContext)
                    }
                    refreshTick++
                    Toast.makeText(
                        appContext,
                        if (deleted) "Recording deleted" else "Could not delete recording",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
private fun HistoryCallCard(
    item: CallLogItem,
    contactName: String?,
    contactId: Long,
    onCall: () -> Unit
) {
    val cards = listCardPalette()
    val displayName = contactName?.takeIf { it.isNotBlank() }
        ?: item.cachedName?.takeIf { it.isNotBlank() }
        ?: item.number.ifBlank { "Unknown" }
    val cardShape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .clip(cardShape)
            .background(cards.card)
            .border(1.dp, cards.border, cardShape)
            .padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ContactAvatar(
            name = contactName ?: item.cachedName,
            number = item.number,
            contactId = contactId,
            size = 44.dp,
            gradient = false
        )
        Spacer(Modifier.width(14.dp))
        val isMissed = RecentsStyle.isMissedType(item.type)
        val tint = callTypeColor(item.type)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = displayName,
                fontSize = 16.sp,
                fontWeight = if (isMissed) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isMissed) tint else cards.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painterResource(callTypeIcon(item.type)),
                    contentDescription = RecentsStyle.callDirectionLabel(item.type),
                    tint = tint,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = RecentsStyle.googleRowSubtitle(
                        item.type,
                        item.durationSec,
                        PhoneUtils.formatTime(item.date)
                    ),
                    fontSize = 13.sp,
                    color = when {
                        isMissed -> tint
                        item.type == CallLog.Calls.OUTGOING_TYPE || item.type == CallLog.Calls.INCOMING_TYPE -> tint
                        else -> cards.subtitle
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(9.dp))
        ListCallButton(
            contentDescription = "Call $displayName",
            onClick = onCall
        )
    }
}

@Composable
private fun HistorySectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 6.dp)
    )
}

@Composable
private fun HistoryEmptyNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
    )
}
