package com.danish.opendial.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.media.AudioManager
import android.media.ToneGenerator
import android.provider.CallLog
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danish.opendial.DialerViewModel
import com.danish.opendial.R
import com.danish.opendial.data.CallLogItem
import com.danish.opendial.data.ContactItem
import com.danish.opendial.data.Favourite
import com.danish.opendial.data.Note
import com.danish.opendial.ui.components.ConfirmDialog
import com.danish.opendial.ui.components.ContactAvatar
import com.danish.opendial.ui.components.ContactPickerDialog
import com.danish.opendial.ui.components.EmptyState
import com.danish.opendial.ui.components.PermissionPrompt
import com.danish.opendial.ui.components.SectionLabel
import com.danish.opendial.ui.components.TopBar
import com.danish.opendial.ui.theme.CallGreen
import com.danish.opendial.ui.theme.MissedRed
import com.danish.opendial.ui.theme.OutgoingGreen
import com.danish.opendial.util.PhoneUtils
import java.util.Calendar

enum class BottomTab(val label: String, @DrawableRes val icon: Int) {
    NOTES("Notes", R.drawable.ic_notes),
    FAVOURITES("Favourites", R.drawable.ic_star),
    RECENTS("Recents", R.drawable.ic_history),
    CONTACTS("Contacts", R.drawable.ic_contacts)
}

enum class RecentFilter(val label: String) {
    ALL("All calls"),
    MISSED("Missed calls"),
    INCOMING("Incoming calls"),
    OUTGOING("Outgoing calls")
}

@Composable
fun HomeTopBar(
    searchActive: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onMenu: () -> Unit,
    onActivateSearch: () -> Unit,
    onDeactivateSearch: () -> Unit,
    onFilter: () -> Unit,
    filterLabel: String,
    onGroups: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(searchActive) {
        if (searchActive) {
            try {
                focusRequester.requestFocus()
            } catch (_: Exception) {
            }
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (searchActive) {
            IconButton(onClick = onDeactivateSearch) {
                Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back")
            }
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painterResource(R.drawable.ic_search),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(10.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester),
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (query.isEmpty()) {
                                    Text(
                                        "Search name or number",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                inner()
                            }
                        }
                    )
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                painterResource(R.drawable.ic_close),
                                contentDescription = "Clear",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                tonalElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onMenu) {
                        Icon(painterResource(R.drawable.ic_menu), contentDescription = "Menu")
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onActivateSearch)
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_search),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Search name or number",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onFilter) {
                        Icon(
                            painterResource(R.drawable.ic_filter_list),
                            contentDescription = "Filter: $filterLabel",
                            tint = if (filterLabel == RecentFilter.ALL.label) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                    }
                    IconButton(onClick = onGroups) {
                        Icon(
                            painterResource(R.drawable.ic_groups),
                            contentDescription = "Groups",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

// ---- Recents -------------------------------------------------------------

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RecentsTab(
    vm: DialerViewModel,
    filter: RecentFilter,
    onOpenDialpad: () -> Unit,
    onOpenHistory: (String) -> Unit,
    onOpenContact: (String) -> Unit,
    onRequestPermissions: () -> Unit,
    onRequestDefaultDialer: () -> Unit
) {
    val context = LocalContext.current
    if (!vm.hasCallLogPermission) {
        PermissionPrompt(
            iconRes = R.drawable.ic_history,
            title = "Allow call log access",
            message = "OpenDial needs call log permission to show your recent calls. Data never leaves this phone.",
            buttonText = "Grant permission",
            onButtonClick = onRequestPermissions
        )
        return
    }

    val filtered = remember(vm.callLog, filter) {
        when (filter) {
            RecentFilter.ALL -> vm.callLog
            RecentFilter.MISSED -> vm.callLog.filter {
                it.type == CallLog.Calls.MISSED_TYPE || it.type == CallLog.Calls.REJECTED_TYPE
            }
            RecentFilter.INCOMING -> vm.callLog.filter { it.type == CallLog.Calls.INCOMING_TYPE }
            RecentFilter.OUTGOING -> vm.callLog.filter { it.type == CallLog.Calls.OUTGOING_TYPE }
        }
    }
    val grouped = remember(filtered) {
        filtered.groupBy { PhoneUtils.formatDay(it.date) }
    }

    var selection by remember { mutableStateOf(setOf<Long>()) }
    var expanded by remember { mutableStateOf<Long?>(null) }
    var pendingDelete by remember { mutableStateOf<List<CallLogItem>?>(null) }

    Box(Modifier.fillMaxSize()) {
        if (filtered.isEmpty()) {
            EmptyState(
                iconRes = R.drawable.ic_history,
                title = if (filter == RecentFilter.ALL) "No calls yet" else "No ${filter.label.lowercase()}",
                message = if (filter == RecentFilter.ALL) "Your call history will appear here. Open the keypad to make your first call."
                else "Try a different filter from the search bar.",
                actionLabel = if (!vm.isDefaultDialer) "Set OpenDial as default dialer" else null,
                onAction = if (!vm.isDefaultDialer) onRequestDefaultDialer else null,
                modifier = Modifier.padding(bottom = 80.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 112.dp)
            ) {
                if (!vm.isDefaultDialer) {
                    item(key = "default_dialer_banner") {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "Make OpenDial your default dialer",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        "Unlock the custom call screen, call blocking and call-log editing.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Button(onClick = onRequestDefaultDialer) { Text("Set") }
                            }
                        }
                    }
                }
                if (selection.isNotEmpty()) {
                    item(key = "selection_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${selection.size} selected",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = {
                                selection = if (selection.size == filtered.size) emptySet()
                                else filtered.map { it.id }.toSet()
                            }) { Text(if (selection.size == filtered.size) "Clear" else "Select all") }
                            TextButton(onClick = { selection = emptySet() }) { Text("Done") }
                        }
                    }
                }
                grouped.forEach { (day, calls) ->
                    item(key = "day_$day") {
                        Text(
                            text = day,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 4.dp)
                        )
                    }
                    items(calls, key = { it.id }) { item ->
                        val contact = vm.findContact(item.number)
                        val displayName = contact?.name ?: item.cachedName?.takeIf { it.isNotBlank() } ?: item.number.ifBlank { "Unknown" }
                        val isExpanded = expanded == item.id
                        val selecting = selection.isNotEmpty()
                        val checked = item.id in selection
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .combinedClickable(
                                    onClick = {
                                        if (selecting) {
                                            selection = if (checked) selection - item.id else selection + item.id
                                        } else {
                                            expanded = if (isExpanded) null else item.id
                                        }
                                    },
                                    onLongClick = {
                                        selection = if (checked) selection - item.id else selection + item.id
                                    }
                                ),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (selecting) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { value ->
                                                selection = if (value) selection + item.id else selection - item.id
                                            }
                                        )
                                    } else {
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    ContactAvatar(
                                        name = contact?.name ?: item.cachedName,
                                        number = item.number,
                                        contactId = contact?.contactId ?: -1L,
                                        size = 46.dp
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = displayName,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (item.type == CallLog.Calls.MISSED_TYPE || item.type == CallLog.Calls.REJECTED_TYPE) MissedRed
                                            else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                painterResource(callTypeIcon(item.type)),
                                                contentDescription = callTypeLabel(item.type),
                                                tint = callTypeColor(item.type),
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            val duration = if (item.durationSec > 0) " · ${PhoneUtils.formatDuration(item.durationSec)}" else ""
                                            Text(
                                                text = "${callTypeLabel(item.type)}$duration",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = PhoneUtils.formatCallDate(item.date),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                    IconButton(onClick = {
                                        PhoneUtils.call(context, item.number)
                                    }) {
                                        Icon(
                                            painterResource(R.drawable.ic_call),
                                            contentDescription = "Call",
                                            tint = CallGreen
                                        )
                                    }
                                    if (!selecting) {
                                        IconButton(onClick = { expanded = if (isExpanded) null else item.id }) {
                                            Icon(
                                                painterResource(R.drawable.ic_expand_more),
                                                contentDescription = if (isExpanded) "Hide options" else "Show options",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.rotate(if (isExpanded) 180f else 0f)
                                            )
                                        }
                                    }
                                }
                                if (isExpanded && !selecting) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, end = 8.dp, bottom = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (contact != null) {
                                            RecentOption(
                                                icon = R.drawable.ic_view_contact,
                                                label = "View contact",
                                                modifier = Modifier.weight(1f)
                                            ) { onOpenContact(item.number) }
                                        } else {
                                            RecentOption(
                                                icon = R.drawable.ic_person_add,
                                                label = "Add contact",
                                                modifier = Modifier.weight(1f)
                                            ) { PhoneUtils.addToContacts(context, item.number) }
                                        }
                                        RecentOption(
                                            icon = R.drawable.ic_chat,
                                            label = "Message",
                                            modifier = Modifier.weight(1f)
                                        ) { PhoneUtils.sendSms(context, item.number) }
                                        RecentOption(
                                            icon = R.drawable.ic_history,
                                            label = "History",
                                            modifier = Modifier.weight(1f)
                                        ) { onOpenHistory(item.number) }
                                        RecentOption(
                                            icon = R.drawable.ic_call,
                                            label = "Call now",
                                            modifier = Modifier.weight(1f)
                                        ) { PhoneUtils.call(context, item.number) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmallFloatingActionButton(
                onClick = {
                    val items = if (selection.isNotEmpty()) filtered.filter { it.id in selection }
                    else filtered
                    if (items.isNotEmpty()) pendingDelete = items
                },
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.error
            ) {
                Icon(painterResource(R.drawable.ic_delete), contentDescription = "Delete calls")
            }
            Spacer(Modifier.width(12.dp))
            FloatingActionButton(
                onClick = onOpenDialpad,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(painterResource(R.drawable.ic_dialpad), contentDescription = "Open keypad")
            }
        }
    }

    pendingDelete?.let { items ->
        val label = if (selection.isNotEmpty()) "${items.size} selected call(s)" else "all calls in this list"
        ConfirmDialog(
            title = "Delete calls?",
            message = "Delete $label? They can be restored from Settings › Recently deleted within ${vm.custom.settings.recentlyDeletedDays} days.",
            confirmLabel = "Delete",
            onConfirm = {
                vm.deleteCallLogEntries(items)
                selection = emptySet()
                expanded = null
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
private fun RecentOption(
    @DrawableRes icon: Int,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            painterResource(icon),
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun callTypeIcon(type: Int): Int = when (type) {
    CallLog.Calls.INCOMING_TYPE -> R.drawable.ic_call_received
    CallLog.Calls.OUTGOING_TYPE -> R.drawable.ic_call_made
    CallLog.Calls.MISSED_TYPE, CallLog.Calls.REJECTED_TYPE -> R.drawable.ic_call_missed
    CallLog.Calls.VOICEMAIL_TYPE -> R.drawable.ic_voicemail
    else -> R.drawable.ic_call
}

private fun callTypeLabel(type: Int): String = when (type) {
    CallLog.Calls.INCOMING_TYPE -> "Incoming"
    CallLog.Calls.OUTGOING_TYPE -> "Outgoing"
    CallLog.Calls.MISSED_TYPE -> "Missed"
    CallLog.Calls.REJECTED_TYPE -> "Rejected"
    CallLog.Calls.VOICEMAIL_TYPE -> "Voicemail"
    CallLog.Calls.BLOCKED_TYPE -> "Blocked"
    else -> "Call"
}

@Composable
private fun callTypeColor(type: Int): Color = when (type) {
    CallLog.Calls.MISSED_TYPE, CallLog.Calls.REJECTED_TYPE, CallLog.Calls.BLOCKED_TYPE -> MissedRed
    CallLog.Calls.OUTGOING_TYPE -> OutgoingGreen
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

// ---- Contacts ------------------------------------------------------------

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ContactsTab(
    vm: DialerViewModel,
    onOpenDialpad: () -> Unit,
    onOpenContact: (String) -> Unit,
    onRequestPermissions: () -> Unit
) {
    if (!vm.hasContactsPermission) {
        PermissionPrompt(
            iconRes = R.drawable.ic_contacts,
            title = "Allow contacts access",
            message = "OpenDial needs contacts permission to show names and photos for your calls. Your contacts stay on this phone.",
            buttonText = "Grant permission",
            onButtonClick = onRequestPermissions
        )
        return
    }
    val context = LocalContext.current
    val grouped = remember(vm.contacts) {
        vm.contacts
            .sortedBy { (it.name.ifBlank { it.number }).lowercase() }
            .groupBy { contact ->
                val first = contact.name.trim().firstOrNull { it.isLetter() }
                first?.uppercase() ?: "#"
            }
            .toSortedMap()
    }
    Box(Modifier.fillMaxSize()) {
        if (vm.contacts.isEmpty()) {
            EmptyState(
                iconRes = R.drawable.ic_contacts,
                title = "No contacts",
                message = "Contacts saved on this phone will appear here.",
                modifier = Modifier.padding(bottom = 80.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 112.dp)
            ) {
                grouped.forEach { (letter, contacts) ->
                    item(key = "letter_$letter") {
                        Text(
                            text = letter,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 4.dp)
                        )
                    }
                    items(contacts, key = { "${it.contactId}:${it.normalized}" }) { contact ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenContact(contact.number) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ContactAvatar(contact.name, contact.number, contact.contactId, 44.dp)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    contact.name.ifBlank { contact.number },
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (contact.name.isNotBlank()) {
                                    Text(
                                        contact.number,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                            IconButton(onClick = { PhoneUtils.call(context, contact.number) }) {
                                Icon(
                                    painterResource(R.drawable.ic_call),
                                    contentDescription = "Call",
                                    tint = CallGreen
                                )
                            }
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = onOpenDialpad,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(painterResource(R.drawable.ic_dialpad), contentDescription = "Open keypad")
        }
    }
}

// ---- Favourites ----------------------------------------------------------

@Composable
fun FavouritesTab(
    vm: DialerViewModel,
    onOpenContact: (String) -> Unit
) {
    val context = LocalContext.current
    var showPicker by remember { mutableStateOf(false) }
    var pendingRemove by remember { mutableStateOf<Favourite?>(null) }

    Box(Modifier.fillMaxSize()) {
        if (vm.favourites.isEmpty()) {
            EmptyState(
                iconRes = R.drawable.ic_star,
                title = "No favourites yet",
                message = "Add contacts you call often. Favourites can be reordered and used for speed dial.",
                actionLabel = "Add favourite",
                onAction = { showPicker = true }
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 96.dp)
            ) {
                item(key = "add_fav") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        OutlinedButton(onClick = { showPicker = true }) {
                            Icon(painterResource(R.drawable.ic_person_add), contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Add favourite")
                        }
                    }
                }
                items(vm.favourites, key = { PhoneUtils.normalize(it.number) + it.number }) { favourite ->
                    val index = vm.favourites.indexOf(favourite)
                    val normalized = PhoneUtils.normalize(favourite.number)
                    val contact = vm.findContact(favourite.number)
                    val speedKey = vm.speedDial.entries.firstOrNull {
                        PhoneUtils.normalize(it.value.number) == normalized
                    }?.key
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .clickable { onOpenContact(favourite.number) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ContactAvatar(
                                name = contact?.name ?: favourite.name,
                                number = favourite.number,
                                contactId = contact?.contactId ?: favourite.contactId,
                                size = 46.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    contact?.name ?: favourite.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    favourite.number,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                if (speedKey != null) {
                                    Text(
                                        "Speed dial $speedKey",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            IconButton(
                                onClick = { vm.reorderFavourite(index, index - 1) },
                                enabled = index > 0,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_expand_more),
                                    contentDescription = "Move up",
                                    modifier = Modifier.rotate(180f)
                                )
                            }
                            IconButton(
                                onClick = { vm.reorderFavourite(index, index + 1) },
                                enabled = index < vm.favourites.lastIndex,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(painterResource(R.drawable.ic_expand_more), contentDescription = "Move down")
                            }
                            IconButton(onClick = { PhoneUtils.call(context, favourite.number) }) {
                                Icon(
                                    painterResource(R.drawable.ic_call),
                                    contentDescription = "Call",
                                    tint = CallGreen
                                )
                            }
                            IconButton(onClick = { pendingRemove = favourite }) {
                                Icon(
                                    painterResource(R.drawable.ic_star),
                                    contentDescription = "Remove favourite",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPicker) {
        ContactPickerDialog(
            contacts = vm.contacts,
            title = "Add favourite",
            onPick = { contact ->
                vm.addFavourite(contact)
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }
    pendingRemove?.let { fav ->
        ConfirmDialog(
            title = "Remove favourite?",
            message = "Remove ${fav.name} from favourites?",
            confirmLabel = "Remove",
            onConfirm = {
                vm.removeFavourite(fav)
                pendingRemove = null
            },
            onDismiss = { pendingRemove = null }
        )
    }
}

// ---- Notes list ----------------------------------------------------------

@Composable
fun NotesTab(
    vm: DialerViewModel,
    onOpenNote: (Long) -> Unit,
    onNewNote: () -> Unit
) {
    val context = LocalContext.current
    var pendingDelete by remember { mutableStateOf<Note?>(null) }

    Box(Modifier.fillMaxSize()) {
        if (vm.notes.isEmpty()) {
            EmptyState(
                iconRes = R.drawable.ic_notes,
                title = "No notes yet",
                message = "Write notes for a number, set a reminder and see them right on the call screen.",
                actionLabel = "Add note",
                onAction = onNewNote,
                modifier = Modifier.padding(bottom = 80.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 112.dp)
            ) {
                item(key = "note_header") {
                    Text(
                        text = "${vm.notes.size} note(s) · saved only on this phone",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 20.dp, top = 10.dp, bottom = 4.dp)
                    )
                }
                items(vm.notes, key = { it.id }) { note ->
                    val title = when {
                        note.name.isNotBlank() -> note.name
                        note.number.isNotBlank() -> note.number
                        else -> "Note"
                    }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .clickable { onOpenNote(note.id) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painterResource(R.drawable.ic_edit_note),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (note.name.isNotBlank() && note.number.isNotBlank()) {
                                        Text(
                                            note.number,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                                if (note.number.isNotBlank()) {
                                    IconButton(onClick = { PhoneUtils.call(context, note.number) }) {
                                        Icon(
                                            painterResource(R.drawable.ic_call),
                                            contentDescription = "Call",
                                            tint = CallGreen
                                        )
                                    }
                                }
                                IconButton(onClick = { pendingDelete = note }) {
                                    Icon(
                                        painterResource(R.drawable.ic_delete),
                                        contentDescription = "Delete note",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                note.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(end = 12.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(end = 12.dp)
                            ) {
                                Text(
                                    PhoneUtils.formatShortDateTime(note.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (note.reminderAt > 0) {
                                    Spacer(Modifier.width(12.dp))
                                    Icon(
                                        painterResource(R.drawable.ic_bell),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "Reminder ${PhoneUtils.formatShortDateTime(note.reminderAt)}" +
                                            if (note.reminderAt <= System.currentTimeMillis()) " (done)" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = onNewNote,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = "Add note")
        }
    }

    pendingDelete?.let { note ->
        ConfirmDialog(
            title = "Delete note?",
            message = "Delete this note? Its reminder will also be cancelled.",
            confirmLabel = "Delete",
            onConfirm = {
                vm.deleteNote(note)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

// ---- Note editor ---------------------------------------------------------

@Composable
fun NoteEditorScreen(
    vm: DialerViewModel,
    noteId: Long,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val existing: Note? = remember(noteId, vm.notes) {
        if (noteId > 0) vm.notes.firstOrNull { it.id == noteId } else null
    }
    var number by remember(noteId) { mutableStateOf(existing?.number.orEmpty()) }
    var name by remember(noteId) { mutableStateOf(existing?.name.orEmpty()) }
    var text by remember(noteId) { mutableStateOf(existing?.text.orEmpty()) }
    var reminderAt by remember(noteId) { mutableLongStateOf(existing?.reminderAt ?: 0L) }
    var showPicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun pickDateTime() {
        val cal = Calendar.getInstance().apply {
            timeInMillis = if (reminderAt > System.currentTimeMillis()) reminderAt else System.currentTimeMillis() + 60 * 60 * 1000L
        }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                TimePickerDialog(
                    context,
                    { _, hour, minute ->
                        val chosen = Calendar.getInstance().apply {
                            set(Calendar.YEAR, year)
                            set(Calendar.MONTH, month)
                            set(Calendar.DAY_OF_MONTH, day)
                            set(Calendar.HOUR_OF_DAY, hour)
                            set(Calendar.MINUTE, minute)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        val millis = chosen.timeInMillis
                        if (millis > System.currentTimeMillis()) {
                            reminderAt = millis
                        } else {
                            Toast.makeText(context, "Pick a time in the future", Toast.LENGTH_SHORT).show()
                        }
                    },
                    cal.get(Calendar.HOUR_OF_DAY),
                    cal.get(Calendar.MINUTE),
                    false
                ).show()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopBar(
            title = if (existing == null) "New note" else "Edit note",
            onBack = onBack,
            actions = {
                TextButton(
                    onClick = {
                        if (existing == null) {
                            vm.addNote(number.trim(), name.trim(), text.trim(), reminderAt)
                        } else {
                            vm.updateNote(existing, number.trim(), name.trim(), text.trim(), reminderAt)
                        }
                        onBack()
                    },
                    enabled = text.isNotBlank()
                ) { Text("Save", fontWeight = FontWeight.SemiBold) }
            }
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = number,
                    onValueChange = { number = it },
                    label = { Text("Phone number") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                OutlinedButton(onClick = { showPicker = true }) {
                    Icon(painterResource(R.drawable.ic_contacts), contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pick")
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Note") },
                minLines = 4,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            SectionLabel("Reminder", modifier = Modifier.padding(start = 0.dp, top = 4.dp))
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painterResource(R.drawable.ic_bell),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = when {
                                reminderAt <= 0 -> "No reminder"
                                reminderAt <= System.currentTimeMillis() -> "Reminder passed on ${PhoneUtils.formatShortDateTime(reminderAt)}"
                                else -> "Remind me on ${PhoneUtils.formatShortDateTime(reminderAt)}"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { pickDateTime() }) {
                            Icon(painterResource(R.drawable.ic_schedule), contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (reminderAt > 0) "Change" else "Pick date & time")
                        }
                        if (reminderAt > 0) {
                            TextButton(onClick = { reminderAt = 0L }) { Text("Clear") }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "OpenDial shows a local notification at the chosen time.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (existing != null) {
                Spacer(Modifier.height(20.dp))
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        painterResource(R.drawable.ic_delete),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Delete note", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (showPicker) {
        ContactPickerDialog(
            contacts = vm.contacts,
            title = "Pick contact",
            onPick = { contact ->
                number = contact.number
                if (name.isBlank()) name = contact.name
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }
    if (confirmDelete && existing != null) {
        ConfirmDialog(
            title = "Delete note?",
            message = "This note and its reminder will be deleted.",
            confirmLabel = "Delete",
            onConfirm = {
                vm.deleteNote(existing)
                confirmDelete = false
                onBack()
            },
            onDismiss = { confirmDelete = false }
        )
    }
}

// ---- Search results ------------------------------------------------------

@Composable
fun SearchResults(
    vm: DialerViewModel,
    query: String,
    onOpenContact: (String) -> Unit,
    onOpenNote: (Long) -> Unit,
    onCall: (String) -> Unit
) {
    val context = LocalContext.current
    val q = query.trim()
    val digits = q.filter { it.isDigit() }
    val contacts = remember(q, vm.contacts) {
        if (q.isEmpty()) emptyList()
        else vm.contacts.filter { c ->
            c.name.contains(q, ignoreCase = true) ||
                (digits.length >= 2 && c.normalized.contains(digits))
        }.take(30)
    }
    val notes = remember(q, vm.notes) {
        if (q.isEmpty()) emptyList()
        else vm.notes.filter { n ->
            n.text.contains(q, ignoreCase = true) || n.name.contains(q, ignoreCase = true) ||
                (digits.length >= 2 && PhoneUtils.normalize(n.number).contains(digits))
        }.take(20)
    }
    val recentNumbers = remember(q, digits, vm.callLog) {
        if (digits.length < 3) emptyList()
        else vm.callLog.map { it.number }.distinct()
            .filter { it.isNotBlank() && PhoneUtils.normalize(it).contains(digits) }
            .take(10)
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)
    ) {
        if (q.isEmpty()) {
            item {
                Text(
                    "Type a name or number to search contacts, call history and notes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(24.dp)
                )
            }
        } else {
            if (digits.length >= 3) {
                val dialTarget = if (q.trimStart().startsWith("+")) "+$digits" else digits
                item(key = "call_any") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .clickable { onCall(dialTarget) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(painterResource(R.drawable.ic_call), contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Call \"$dialTarget\"", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text("Dial this number now", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }
                }
            }
            if (contacts.isNotEmpty()) {
                item(key = "h_contacts") { SectionLabel("Contacts") }
                items(contacts, key = { "c_${it.contactId}_${it.normalized}" }) { contact ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenContact(contact.number) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ContactAvatar(contact.name, contact.number, contact.contactId, 42.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(contact.name.ifBlank { contact.number }, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1)
                            if (contact.name.isNotBlank()) {
                                Text(contact.number, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                        IconButton(onClick = { PhoneUtils.call(context, contact.number) }) {
                            Icon(painterResource(R.drawable.ic_call), contentDescription = "Call", tint = CallGreen)
                        }
                    }
                }
            }
            if (recentNumbers.isNotEmpty()) {
                item(key = "h_recent") { SectionLabel("Recent numbers") }
                items(recentNumbers, key = { "r_$it" }) { number ->
                    val contact = vm.findContact(number)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenContact(number) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ContactAvatar(contact?.name, number, contact?.contactId ?: -1L, 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(contact?.name ?: number, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1)
                            if (contact != null) {
                                Text(number, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { PhoneUtils.call(context, number) }) {
                            Icon(painterResource(R.drawable.ic_call), contentDescription = "Call", tint = CallGreen)
                        }
                    }
                }
            }
            if (notes.isNotEmpty()) {
                item(key = "h_notes") { SectionLabel("Notes") }
                items(notes, key = { "n_${it.id}" }) { note ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenNote(note.id) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(painterResource(R.drawable.ic_notes), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(note.name.ifBlank { note.number.ifBlank { "Note" } }, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1)
                            Text(note.text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            if (contacts.isEmpty() && notes.isEmpty() && recentNumbers.isEmpty() && !PhoneUtils.looksLikeNumber(q) && digits.length < 3) {
                item(key = "empty") {
                    Text(
                        "No results for \"$q\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        }
    }
}

// ---- Dialpad sheet -------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun DialpadSheet(
    vm: DialerViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var lastKey by remember { mutableStateOf("") }
    val tone = remember {
        try {
            ToneGenerator(AudioManager.STREAM_DTMF, 70)
        } catch (_: Exception) {
            null
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            try {
                tone?.release()
            } catch (_: Exception) {
            }
        }
    }

    fun playTone(key: String) {
        lastKey = key
        val code = when (key) {
            "0" -> ToneGenerator.TONE_DTMF_0
            "1" -> ToneGenerator.TONE_DTMF_1
            "2" -> ToneGenerator.TONE_DTMF_2
            "3" -> ToneGenerator.TONE_DTMF_3
            "4" -> ToneGenerator.TONE_DTMF_4
            "5" -> ToneGenerator.TONE_DTMF_5
            "6" -> ToneGenerator.TONE_DTMF_6
            "7" -> ToneGenerator.TONE_DTMF_7
            "8" -> ToneGenerator.TONE_DTMF_8
            "9" -> ToneGenerator.TONE_DTMF_9
            "*" -> ToneGenerator.TONE_DTMF_S
            "#" -> ToneGenerator.TONE_DTMF_P
            else -> return
        }
        try {
            tone?.startTone(code, 120)
        } catch (_: Exception) {
        }
    }

    val draft = vm.dialDraft
    val normalizedDraft = PhoneUtils.normalize(draft)
    val matched = remember(draft, vm.contacts) {
        if (normalizedDraft.length < 3) null
        else vm.contacts.firstOrNull { it.normalized == normalizedDraft }
            ?: vm.contacts.firstOrNull { it.normalized.endsWith(normalizedDraft) || it.normalized.contains(normalizedDraft) }
    }

    fun dialVoicemail() {
        val saved = vm.custom.settings.voicemailNumber
        val system = try {
            @Suppress("DEPRECATION")
            context.getSystemService(android.telephony.TelephonyManager::class.java)?.voiceMailNumber
        } catch (_: Exception) {
            null
        }
        val target = saved.ifBlank { system.orEmpty() }
        if (target.isBlank()) {
            Toast.makeText(context, "Set a voicemail number in After Call Options", Toast.LENGTH_LONG).show()
        } else {
            PhoneUtils.call(context, target)
            onDismiss()
        }
    }

    fun press(key: String) {
        if (draft.length >= 40) return
        vm.dialDraft = draft + key
        playTone(key)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = draft.ifEmpty { "Enter a number" },
                    style = if (draft.isEmpty()) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineMedium,
                    color = if (draft.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (draft.isEmpty()) FontWeight.Normal else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (draft.isNotEmpty()) {
                    IconButton(onClick = { vm.dialDraft = draft.dropLast(1) }) {
                        Icon(painterResource(R.drawable.ic_backspace), contentDescription = "Delete digit")
                    }
                }
            }
            if (matched != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ContactAvatar(matched.name, matched.number, matched.contactId, 28.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        matched.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }

            val keys = listOf(
                Triple("1", "", ""),
                Triple("2", "ABC", ""),
                Triple("3", "DEF", ""),
                Triple("4", "GHI", ""),
                Triple("5", "JKL", ""),
                Triple("6", "MNO", ""),
                Triple("7", "PQRS", ""),
                Triple("8", "TUV", ""),
                Triple("9", "WXYZ", ""),
                Triple("*", "", ""),
                Triple("0", "+", ""),
                Triple("#", "", "")
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                keys.chunked(3).forEach { rowKeys ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowKeys.forEach { (digit, letters, _) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(62.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                    .combinedClickable(
                                        onClick = { press(digit) },
                                        onLongClick = {
                                            when (digit) {
                                                "0" -> press("+")
                                                "1" -> dialVoicemail()
                                                in "2".."9" -> {
                                                    val fav = vm.speedDial[digit.toInt()]
                                                    if (fav != null) {
                                                        PhoneUtils.call(context, fav.number)
                                                        onDismiss()
                                                    } else {
                                                        Toast.makeText(
                                                            context,
                                                            "No speed dial set on $digit. Long-press 2–9 on the keypad dials a favourite.",
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    }
                                                }
                                            }
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        digit,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (letters.isNotEmpty()) {
                                        Text(
                                            letters,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            letterSpacing = 1.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { PhoneUtils.addToContacts(context, draft) },
                    enabled = draft.isNotBlank()
                ) {
                    Icon(
                        painterResource(R.drawable.ic_person_add),
                        contentDescription = "Add to contacts",
                        tint = if (draft.isNotBlank()) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(CircleShape)
                        .background(CallGreen)
                        .clickable {
                            val number = draft.trim()
                            if (number.isNotEmpty()) {
                                PhoneUtils.call(context, number)
                                vm.dialDraft = ""
                                onDismiss()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.ic_call),
                        contentDescription = "Call",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
                IconButton(
                    onClick = { if (draft.isNotEmpty()) vm.dialDraft = draft.dropLast(1) },
                    enabled = draft.isNotEmpty()
                ) {
                    Icon(
                        painterResource(R.drawable.ic_backspace),
                        contentDescription = "Backspace",
                        tint = if (draft.isNotEmpty()) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Long-press 0 for + · Long-press 1 for voicemail · Long-press 2–9 for speed dial",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun FilterDialog(
    current: RecentFilter,
    onSelect: (RecentFilter) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Filter recents") },
        text = {
            Column {
                RecentFilter.entries.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                onSelect(option)
                                onDismiss()
                            }
                            .padding(vertical = 10.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painterResource(if (option == current) R.drawable.ic_check_circle else R.drawable.ic_history),
                            contentDescription = null,
                            tint = if (option == current) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            option.label,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (option == current) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
