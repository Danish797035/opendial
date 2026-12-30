package com.danish.opendial.ui

import android.provider.CallLog
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danish.opendial.DialerViewModel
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
import com.danish.opendial.ui.components.wallpaperById
import com.danish.opendial.ui.theme.CallGreen
import com.danish.opendial.ui.theme.MissedRed
import com.danish.opendial.ui.theme.OutgoingGreen
import com.danish.opendial.util.PhoneUtils
import com.danish.opendial.util.RecentsStyle
import com.danish.opendial.util.RecordingNaming
import kotlinx.coroutines.Dispatchers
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
    val normalized = PhoneUtils.normalize(rawNumber)
    val contact = vm.findContact(rawNumber)
    val displayNumber = contact?.number ?: rawNumber
    val displayName = contact?.name ?: rawNumber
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

    val callLog by vm.callLog.collectAsState()
    val history = remember(callLog, normalized) {
        callLog.filter { PhoneUtils.normalize(it.number) == normalized }
    }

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
                if (displayNumber.isNotBlank()) {
                    IconButton(
                        onClick = {
                            com.danish.opendial.util.ContactShortcuts.pinContact(context, displayName, displayNumber)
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
                .padding(bottom = 32.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ContactAvatar(
                    name = contact?.name,
                    number = displayNumber,
                    contactId = contact?.contactId ?: -1L,
                    size = 88.dp
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (contact != null && contact.name.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = contact.number,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (custom != null && custom.hasStatus) {
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .clickable { showStatusDialog = true }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            listOf(custom.statusEmoji, custom.statusText)
                                .filter { it.isNotBlank() }.joinToString(" "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    DetailAction(
                        icon = R.drawable.ic_call,
                        label = "Call",
                        tint = CallGreen
                    ) { PhoneUtils.call(context, displayNumber) }
                    DetailAction(
                        icon = R.drawable.ic_chat,
                        label = "Message"
                    ) { PhoneUtils.sendSms(context, displayNumber) }
                    if (!email.isNullOrBlank()) {
                        DetailAction(
                            icon = R.drawable.ic_email,
                            label = "Mail"
                        ) { PhoneUtils.sendEmail(context, email!!) }
                    } else {
                        DetailAction(
                            icon = R.drawable.ic_person_add,
                            label = if (contact == null) "Save" else "Edit"
                        ) {
                            if (contact == null) PhoneUtils.addToContacts(context, displayNumber)
                            else PhoneUtils.viewContact(context, contact.contactId)
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            SectionTitle("Customize call")
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column {
                    val bgSummary = when {
                        custom == null || custom.backgroundType == BackgroundType.NONE -> "Default background"
                        custom.backgroundType == BackgroundType.GRADIENT ->
                            "Built-in: ${wallpaperById(custom.backgroundPath)?.label ?: "Gradient"}"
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
            }

            if (!vm.isCallScreeningRole) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 12.dp, top = 18.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Call history",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                if (history.isNotEmpty()) {
                    TextButton(onClick = { onOpenHistory(displayNumber) }) { Text("View all") }
                }
            }
            if (history.isEmpty()) {
                Text(
                    "No calls with this number yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
            } else {
                history.take(5).forEach { item ->
                    HistoryRow(item, showCallButton = false, onClick = { onOpenHistory(displayNumber) })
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
private fun DetailAction(
    icon: Int,
    label: String,
    tint: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(icon), contentDescription = label, tint = tint, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 6.dp)
    )
}

@Composable
fun HistoryRow(item: CallLogItem, showCallButton: Boolean, onClick: (() -> Unit)? = null) {
    val context = LocalContext.current
    val summary = com.danish.opendial.util.RecentsStyle.callRecordSummary(item.type, item.durationSec)
    val typeLabel = com.danish.opendial.util.RecentsStyle.callDirectionLabel(item.type)
    val icon = callTypeIcon(item.type)
    val tint = callTypeColor(item.type)
    val isMissed = item.type == CallLog.Calls.MISSED_TYPE ||
        item.type == CallLog.Calls.REJECTED_TYPE ||
        item.type == CallLog.Calls.BLOCKED_TYPE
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
                color = if (isMissed) MissedRed else MaterialTheme.colorScheme.onSurface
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
    val normalized = PhoneUtils.normalize(rawNumber)
    val contact = vm.findContact(rawNumber)
    val callLog by vm.callLog.collectAsState()
    val items = remember(callLog, normalized) {
        callLog.filter { PhoneUtils.normalize(it.number) == normalized }
    }
    var recordings by remember(rawNumber, contact?.name) {
        mutableStateOf(RecordingsRepository.listForNumber(context, rawNumber, contact?.name))
    }
    val playback = rememberRecordingPlayback()
    var pendingDelete by remember { mutableStateOf<RecordingItem?>(null) }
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
            if (unmatchedRecordings.isNotEmpty()) {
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
                if (playback.playingPath == item.path) playback.release()
                val deleted = RecordingsRepository.delete(item)
                recordings = RecordingsRepository.listForNumber(context, rawNumber, contact?.name)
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
            gradient = true
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = displayName,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = cards.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painterResource(callTypeIcon(item.type)),
                    contentDescription = null,
                    tint = callTypeColor(item.type),
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = RecentsStyle.callTypeWithDuration(item.type, item.durationSec),
                    fontSize = 13.sp,
                    color = cards.subtitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = PhoneUtils.formatTime(item.date),
                fontSize = 14.sp,
                color = cards.time,
                maxLines = 1
            )
            Spacer(Modifier.width(5.dp))
            Icon(
                painterResource(R.drawable.ic_call_made),
                contentDescription = null,
                tint = Color(0xFF32D836),
                modifier = Modifier.size(20.dp)
            )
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
