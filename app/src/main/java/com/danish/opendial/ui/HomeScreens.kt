package com.danish.opendial.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.media.AudioManager
import android.media.ToneGenerator
import android.provider.CallLog
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import com.danish.opendial.ui.theme.CallButtonGreen
import com.danish.opendial.ui.theme.CallGreen
import com.danish.opendial.ui.theme.DialpadDark
import com.danish.opendial.ui.theme.DialpadLight
import com.danish.opendial.ui.theme.InterFamily
import com.danish.opendial.ui.theme.MissedRed
import com.danish.opendial.ui.theme.OutgoingGreen
import com.danish.opendial.util.PhoneUtils
import com.danish.opendial.util.RecentsStyle
import com.danish.opendial.util.RecentsSwipe
import com.danish.opendial.util.RecentsSwipeAction
import java.util.Calendar

enum class BottomTab(
    val label: String,
    @DrawableRes val icon: Int,
    @DrawableRes val iconSelected: Int
) {
    NOTES("Notes", R.drawable.outline_event_note_24, R.drawable.baseline_event_note_24),
    FAVOURITES("Favourites", R.drawable.ic_star_outline, R.drawable.ic_star_fill),
    RECENTS("Recents", R.drawable.ic_recents_outline, R.drawable.ic_recents_fill),
    CONTACTS("Contacts", R.drawable.ic_contacts_outline, R.drawable.ic_contacts_fill)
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
    filterLabel: String
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val filterApplied = filterLabel != RecentFilter.ALL.label
    LaunchedEffect(searchActive) {
        if (searchActive) {
            try {
                focusRequester.requestFocus()
                keyboard?.show()
            } catch (_: Exception) {
            }
        } else {
            keyboard?.hide()
        }
    }
    val iconTint = MaterialTheme.colorScheme.onSurface
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .then(
                    if (searchActive) {
                        Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), shape)
                    } else {
                        Modifier
                    }
                ),
            shape = shape,
            color = if (searchActive) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surface
            },
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (searchActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.outlineVariant
            ),
            shadowElevation = if (searchActive) 1.dp else 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = if (searchActive) onDeactivateSearch else onMenu),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(if (searchActive) R.drawable.ic_arrow_back else R.drawable.ic_menu),
                        contentDescription = if (searchActive) "Close search" else "Menu",
                        tint = iconTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .then(
                            if (searchActive) Modifier
                            else Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onActivateSearch)
                        )
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (searchActive) {
                        BasicTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = TextStyle(
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                            decorationBox = { inner ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (query.isEmpty()) {
                                        Text(
                                            "Search name or number",
                                            fontSize = 16.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                    inner()
                                }
                            }
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painterResource(R.drawable.ic_search),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Search name or number",
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (searchActive && query.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable { onQueryChange("") },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_close),
                            contentDescription = "Clear search",
                            tint = iconTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onFilter),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.ic_filter_list),
                        contentDescription = "Filter: $filterLabel",
                        tint = if (filterApplied) MaterialTheme.colorScheme.primary else iconTint,
                        modifier = Modifier.size(24.dp)
                    )
                    if (filterApplied) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 8.dp, end = 8.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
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

    val darkCards = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val cardColor = if (darkCards) Color(0xFF0A0D16) else MaterialTheme.colorScheme.surface
    val cardBorder = if (darkCards) Color(0xFF232838) else MaterialTheme.colorScheme.outlineVariant
    val titleColor = if (darkCards) Color(0xFFFFFFFF) else MaterialTheme.colorScheme.onSurface
    val subtitleColor = if (darkCards) Color(0xFFC8CAD9) else MaterialTheme.colorScheme.onSurfaceVariant
    val timeColor = if (darkCards) Color(0xFFFFFFFF) else MaterialTheme.colorScheme.onSurface
    val callCircleColor = Color(0xFF151A24)
    val callCircleBorder = if (darkCards) Color(0xFF3E4457) else Color(0xFF2A3447)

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
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp)
                                .padding(top = 6.dp, bottom = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF0B2F66), Color(0xFF031D45))
                                        )
                                    )
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = day,
                                    fontSize = 18.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.01.sp
                                )
                            }
                        }
                    }
                    items(calls, key = { it.id }) { item ->
                        val contact = vm.findContact(item.number)
                        val displayName = contact?.name ?: item.cachedName?.takeIf { it.isNotBlank() } ?: item.number.ifBlank { "Unknown" }
                        val isExpanded = expanded == item.id
                        val selecting = selection.isNotEmpty()
                        val checked = item.id in selection
                        val swipeEnabled = vm.uiPrefs.swipeToCall
                        val cardShape = RoundedCornerShape(18.dp)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .clip(cardShape)
                                .background(cardColor)
                                .border(1.dp, cardBorder, cardShape)
                                .then(
                                    if (swipeEnabled) Modifier.pointerInput(item.id, selecting) {
                                        if (selecting) return@pointerInput
                                        var dragged = 0f
                                        detectHorizontalDragGestures(
                                            onDragStart = { dragged = 0f },
                                            onDragCancel = { dragged = 0f },
                                            onDragEnd = {
                                                val threshold = 105.dp.toPx()
                                                when (RecentsSwipe.resolve(dragged, threshold)) {
                                                    RecentsSwipeAction.CALL -> PhoneUtils.call(context, item.number)
                                                    RecentsSwipeAction.DELETE -> vm.deleteCallLogEntries(listOf(item))
                                                    RecentsSwipeAction.NONE -> Unit
                                                }
                                                dragged = 0f
                                            },
                                            onHorizontalDrag = { change, dragAmount ->
                                                change.consume()
                                                dragged += dragAmount
                                            }
                                        )
                                    } else Modifier
                                )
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
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (selecting) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { value ->
                                            selection = if (value) selection + item.id else selection - item.id
                                        }
                                    )
                                    Spacer(Modifier.width(4.dp))
                                }
                                ContactAvatar(
                                    name = contact?.name ?: item.cachedName,
                                    number = item.number,
                                    contactId = contact?.contactId ?: -1L,
                                    size = 44.dp,
                                    gradient = true,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            if (selecting) {
                                                selection = if (checked) selection - item.id else selection + item.id
                                            } else {
                                                onOpenContact(item.number)
                                            }
                                        }
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = displayName,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = titleColor,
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
                                            text = RecentsStyle.callTypeLabel(item.type),
                                            fontSize = 13.sp,
                                            color = subtitleColor,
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
                                        color = timeColor,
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
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(callCircleColor)
                                        .border(1.dp, callCircleBorder, CircleShape)
                                        .clickable {
                                            if (selecting) {
                                                selection = if (checked) selection - item.id else selection + item.id
                                            } else {
                                                PhoneUtils.call(context, item.number)
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painterResource(R.drawable.ic_call),
                                        contentDescription = "Call $displayName",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            if (isExpanded && !selecting) {
                                Surface(
                                    shape = RoundedCornerShape(25),
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RecentAction(R.drawable.ic_call, "Call now") { PhoneUtils.call(context, item.number) }
                                        Spacer(Modifier.width(30.dp))
                                        if (contact != null) {
                                            RecentAction(R.drawable.ic_view_contact, "Profile") { onOpenContact(item.number) }
                                        } else {
                                            RecentAction(R.drawable.ic_person_add, "Profile") { onOpenContact(item.number) }
                                        }
                                        Spacer(Modifier.width(30.dp))
                                        RecentAction(R.drawable.ic_chat, "Message") { PhoneUtils.sendSms(context, item.number) }
                                        Spacer(Modifier.width(30.dp))
                                        RecentAction(R.drawable.ic_history, "Call") { PhoneUtils.call(context, item.number) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
        ) {
            if (selection.isNotEmpty()) {
                SmallFloatingActionButton(
                    onClick = {
                        val items = filtered.filter { it.id in selection }
                        if (items.isNotEmpty()) pendingDelete = items
                    },
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.error
                ) {
                    Icon(painterResource(R.drawable.ic_delete), contentDescription = "Delete selected calls")
                }
            } else {
                FloatingActionButton(
                    onClick = onOpenDialpad,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(painterResource(R.drawable.ic_dialpad), contentDescription = "Open keypad")
                }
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
private fun RecentAction(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(50.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painterResource(icon),
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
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

@Composable
private fun callTypeColor(type: Int): Color = when (type) {
    CallLog.Calls.MISSED_TYPE, CallLog.Calls.REJECTED_TYPE, CallLog.Calls.BLOCKED_TYPE -> MissedRed
    CallLog.Calls.OUTGOING_TYPE -> Color(0xFF1C90E7)
    CallLog.Calls.INCOMING_TYPE -> Color(0xFFEB2B64)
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
                                .padding(horizontal = 12.dp, vertical = 3.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .clickable { onOpenContact(contact.number) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FavouritesTab(
    vm: DialerViewModel,
    onOpenContact: (String) -> Unit
) {
    val context = LocalContext.current
    var showPicker by remember { mutableStateOf(false) }
    var pendingRemove by remember { mutableStateOf<Favourite?>(null) }
    var actionFor by remember { mutableStateOf<Favourite?>(null) }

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
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 10.dp, end = 10.dp, top = 20.dp, bottom = 96.dp
                )
            ) {
                item(key = "add_fav") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showPicker = true }
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(100.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_person_add),
                                contentDescription = "Add favourite",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "Add favourite",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                itemsIndexed(
                    vm.favourites,
                    key = { _, f -> PhoneUtils.normalize(f.number) + f.number }
                ) { index, favourite ->
                    val normalized = PhoneUtils.normalize(favourite.number)
                    val contact = vm.findContact(favourite.number)
                    val speedKey = vm.speedDial.entries.firstOrNull {
                        PhoneUtils.normalize(it.value.number) == normalized
                    }?.key
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { onOpenContact(favourite.number) },
                                onLongClick = { actionFor = favourite }
                            )
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box {
                            ContactAvatar(
                                name = contact?.name ?: favourite.name,
                                number = favourite.number,
                                contactId = contact?.contactId ?: favourite.contactId,
                                size = 100.dp
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                                    .clickable { actionFor = favourite },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_drag_indicator),
                                    contentDescription = "Favourite options",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            contact?.name ?: favourite.name,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            if (speedKey != null) "Speed dial $speedKey · ${favourite.number}" else favourite.number,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )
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
    actionFor?.let { fav ->
        val index = vm.favourites.indexOf(fav)
        AlertDialog(
            onDismissRequest = { actionFor = null },
            title = { Text(fav.name) },
            text = {
                Column {
                    Text(
                        "Call",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                actionFor = null
                                PhoneUtils.call(context, fav.number)
                            }
                            .padding(vertical = 12.dp)
                    )
                    Text(
                        "Open contact",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                actionFor = null
                                onOpenContact(fav.number)
                            }
                            .padding(vertical = 12.dp)
                    )
                    if (index > 0) {
                        Text(
                            "Move left",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    actionFor = null
                                    vm.reorderFavourite(index, index - 1)
                                }
                                .padding(vertical = 12.dp)
                        )
                    }
                    if (index in 0 until vm.favourites.lastIndex) {
                        Text(
                            "Move right",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    actionFor = null
                                    vm.reorderFavourite(index, index + 1)
                                }
                                .padding(vertical = 12.dp)
                        )
                    }
                    Text(
                        "Remove favourite",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                actionFor = null
                                pendingRemove = fav
                            }
                            .padding(vertical = 12.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { actionFor = null }) { Text("Close") }
            }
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
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable { onOpenNote(note.id) }
                            .padding(start = 16.dp, end = 8.dp, top = 13.dp, bottom = 13.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                title,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (note.number.isNotBlank()) {
                                IconButton(
                                    onClick = { PhoneUtils.call(context, note.number) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        painterResource(R.drawable.ic_call),
                                        contentDescription = "Call",
                                        tint = CallGreen,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = { pendingDelete = note },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_delete),
                                    contentDescription = "Delete note",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        if (note.text.isNotBlank()) {
                            Spacer(Modifier.height(5.dp))
                            Text(
                                note.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (note.reminderAt > 0) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(25.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        painterResource(R.drawable.ic_bell),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "Reminder ${PhoneUtils.formatShortDateTime(note.reminderAt)}" +
                                            if (note.reminderAt <= System.currentTimeMillis()) " (done)" else "",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                            }
                            Text(
                                (if (note.name.isNotBlank() && note.number.isNotBlank()) note.number + " · " else "") +
                                    PhoneUtils.formatShortDateTime(note.createdAt),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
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
        if (!vm.uiPrefs.dialPadTone) return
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

    val dpSettings = vm.custom.settings
    val keySize = dpSettings.dialPadKeySize.coerceIn(56, 88)
    val digitSize = dpSettings.dialPadDigitSize.coerceIn(20, 38)
    val keyGap = dpSettings.dialPadGap.coerceIn(4, 18)
    val keyShape: Shape = dialPadShapeFor(dpSettings.dialPadShape, keySize.toFloat())
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val sheetBg = if (dark) Color(0xFF151315) else Color(0xFFFFFFFF)
    val keyBg = if (dark) Color(0xFF262326) else Color(0xFFF3F2F6)
    val digitColor = if (dark) Color(0xFFF3EEF1) else Color(0xFF1B161C)
    val letterColor = digitColor.copy(alpha = 0.60f)
    val accent = MaterialTheme.colorScheme.primary
    val callEnabled = draft.isNotBlank()
    val callBg by animateColorAsState(
        targetValue = when {
            callEnabled && dark -> Color(0xFF93E484)
            callEnabled -> CallButtonGreen
            else -> keyBg
        },
        label = "callButtonColor"
    )
    val callFg = when {
        callEnabled && dark -> Color(0xFF12240E)
        callEnabled -> Color.White
        else -> letterColor.copy(alpha = 0.55f)
    }
    val operatorName = if (!vm.uiPrefs.showOperator) "" else remember(dark) {
        try {
            val tm = context.getSystemService(android.telephony.TelephonyManager::class.java)
            tm?.networkOperatorName.orEmpty().ifBlank { tm?.simOperatorName.orEmpty() }
        } catch (_: Exception) {
            ""
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ---- Number display row -------------------------------------
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, top = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    if (draft.isNotEmpty()) {
                        IconButton(onClick = { PhoneUtils.addToContacts(context, draft) }) {
                            Icon(
                                painterResource(R.drawable.ic_person_add),
                                contentDescription = "Add to contacts",
                                tint = accent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(62.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (draft.isEmpty()) {
                        Text(
                            "Enter a number",
                            fontSize = 20.sp,
                            color = digitColor.copy(alpha = 0.32f)
                        )
                    } else {
                        Text(
                            text = draft,
                            fontSize = 32.sp,
                            lineHeight = 36.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.5.sp,
                            color = digitColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = { if (draft.isNotEmpty()) vm.dialDraft = draft.dropLast(1) },
                    enabled = draft.isNotEmpty(),
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_round_backspace_24),
                        contentDescription = "Delete digit",
                        tint = if (draft.isNotEmpty()) digitColor else digitColor.copy(alpha = 0.28f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            if (matched != null) {
                Row(
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ContactAvatar(matched.name, matched.number, matched.contactId, 24.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        matched.name,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // ---- Keys ---------------------------------------------------
            val keys = listOf(
                Triple("1", "", "voicemail"),
                Triple("2", "ABC", ""),
                Triple("3", "DEF", ""),
                Triple("4", "GHI", ""),
                Triple("5", "JKL", ""),
                Triple("6", "MNO", ""),
                Triple("7", "PQRS", ""),
                Triple("8", "TUV", ""),
                Triple("9", "WXYZ", ""),
                Triple("*", "", "accent"),
                Triple("0", "", "plus"),
                Triple("#", "", "accent")
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(keyGap.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                keys.chunked(3).forEach { rowKeys ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(keyGap.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        rowKeys.forEach { (digit, letters, badge) ->
                            DialpadKey(
                                digit = digit,
                                letters = letters,
                                badge = badge,
                                digitColor = digitColor,
                                letterColor = letterColor,
                                accentColor = accent,
                                keyColor = keyBg,
                                size = keySize.dp,
                                digitSize = digitSize,
                                shape = keyShape,
                                showLetters = dpSettings.dialPadShowLetters,
                                haptic = dpSettings.dialPadHaptic,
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
                            )
                        }
                    }
                }
            }

            // ---- Call button -------------------------------------------
            Box(
                modifier = Modifier
                    .padding(top = 14.dp)
                    .size(68.dp)
                    .shadow(if (callEnabled) 8.dp else 0.dp, CircleShape, clip = false)
                    .clip(CircleShape)
                    .background(callBg)
                    .clickable(enabled = callEnabled) {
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
                    tint = callFg,
                    modifier = Modifier.size(28.dp)
                )
            }
            if (operatorName.isNotBlank()) {
                Text(
                    operatorName,
                    fontSize = 12.sp,
                    color = letterColor,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

/** Shape used by every dial pad key: percentage-rounded so it scales with key size. */
private val PixelDigitFontFamily = FontFamily(Font(R.font.silkscreen, FontWeight.Normal))

/** Digit font family + weight for the seven dial pad font options. */
internal fun dialPadDigitFont(id: String?): Pair<FontFamily?, FontWeight> = when (id) {
    "regular" -> null to FontWeight.Normal
    "bold" -> null to FontWeight.Bold
    "mono" -> FontFamily.Monospace to FontWeight.Medium
    "serif" -> FontFamily.Serif to FontWeight.Medium
    "sans" -> FontFamily.SansSerif to FontWeight.Medium
    "pixel" -> PixelDigitFontFamily to FontWeight.Normal
    else -> InterFamily to FontWeight.Medium
}

internal fun dialPadShapeFor(shape: String, sizeDp: Float, cornerPercent: Int = 30): Shape = when (shape) {
    "circle" -> CircleShape
    "square" -> RoundedCornerShape(percent = (cornerPercent * 2 / 5).coerceIn(0, 20))
    else -> RoundedCornerShape(percent = cornerPercent.coerceIn(8, 50))
}

internal data class DialPadKeyVisual(
    val keyColor: Color,
    val borderColor: Color?,
    val shadowElevation: Dp
)

/**
 * Resolves key fill, border and elevation for the five dial pad key styles. When a
 * [DialPadPalette] is supplied the tonal / elevated / outline tones are derived from the
 * active background preset so keys match the card in every colour scheme.
 */
internal fun dialPadKeyVisual(
    style: String,
    dark: Boolean,
    palette: DialPadPalette? = null
): DialPadKeyVisual {
    fun tone(alpha: Float): Color = if (palette != null) {
        lerp(palette.card, palette.digit, alpha)
    } else if (dark) {
        lerp(Color(0xFF1B2230), Color(0xFFF3F5F9), alpha)
    } else {
        lerp(Color.White, Color(0xFF111827), alpha)
    }
    return when (style) {
        "borderless" -> DialPadKeyVisual(
            keyColor = Color.Transparent,
            borderColor = null,
            shadowElevation = 0.dp
        )
        "tonal" -> DialPadKeyVisual(
            keyColor = tone(0.065f),
            borderColor = null,
            shadowElevation = 0.dp
        )
        "outline" -> DialPadKeyVisual(
            keyColor = Color.Transparent,
            borderColor = if (palette != null) lerp(palette.card, palette.digit, 0.22f)
            else if (dark) Color(0xFF465066) else Color(0xFFD2DDF2),
            shadowElevation = 0.dp
        )
        "glass" -> DialPadKeyVisual(
            keyColor = if (dark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.66f),
            borderColor = if (dark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.95f),
            shadowElevation = if (dark) 0.dp else 2.dp
        )
        else -> DialPadKeyVisual(
            keyColor = tone(0.025f),
            borderColor = palette?.cardBorder ?: if (dark) Color.White.copy(alpha = 0.07f) else Color(0xFFEAF0FA),
            shadowElevation = if (dark) 0.dp else 2.dp
        )
    }
}

/** Key fill / border / elevation for the Dock popup, derived from its Dock palette. */
internal fun dockKeyVisual(style: String, palette: DockPalette): DialPadKeyVisual {
    val dark = palette.digit.luminance() > 0.5f
    fun tone(alpha: Float) = lerp(palette.panel, palette.digit, alpha)
    return when (style) {
        "borderless" -> DialPadKeyVisual(Color.Transparent, null, 0.dp)
        "outline" -> DialPadKeyVisual(Color.Transparent, tone(0.20f), 0.dp)
        "glass" -> DialPadKeyVisual(tone(0.05f), tone(0.13f), if (dark) 0.dp else 1.dp)
        "elevated" -> DialPadKeyVisual(tone(0.035f), palette.panelBorder, if (dark) 0.dp else 2.dp)
        else -> DialPadKeyVisual(tone(0.07f), null, 0.dp)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DialpadKey(
    digit: String,
    letters: String,
    badge: String,
    digitColor: Color,
    letterColor: Color,
    accentColor: Color,
    keyColor: Color,
    size: Dp = 72.dp,
    digitSize: Int = 29,
    shape: Shape = CircleShape,
    showLetters: Boolean = true,
    haptic: Boolean = true,
    letterSize: Int = 0,
    borderColor: Color? = null,
    digitFontFamily: FontFamily? = null,
    digitFontWeight: FontWeight = FontWeight.Medium,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        label = "dialpadKeyScale"
    )
    val view = LocalView.current
    val letterSp = (if (letterSize > 0) letterSize.toFloat() else digitSize * 0.38f).coerceIn(6f, 20f).sp
    val letterTracking = (letterSp.value * 0.08f).coerceIn(0.3f, 1f).sp
    val badgeIconSize = (size.value * 0.25f).coerceIn(6f, 22f).dp
    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(keyColor)
            .background(if (pressed) digitColor.copy(alpha = 0.07f) else Color.Transparent)
            .then(if (borderColor != null) Modifier.border(1.dp, borderColor, shape) else Modifier)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = {
                    if (haptic) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onClick()
                },
                onLongClick = {
                    if (haptic) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    onLongClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = digit,
                fontSize = digitSize.sp,
                lineHeight = (digitSize + 2).sp,
                fontFamily = digitFontFamily,
                fontWeight = digitFontWeight,
                color = digitColor
            )
            when (badge) {
                "voicemail" -> Icon(
                    painterResource(R.drawable.voicemail_24dp),
                    contentDescription = "Voicemail",
                    tint = accentColor,
                    modifier = Modifier.size(badgeIconSize)
                )
                "plus" -> Text(
                    text = "+",
                    fontSize = (digitSize * 0.48f).coerceIn(8f, 18f).sp,
                    lineHeight = (digitSize * 0.52f).coerceIn(9f, 20f).sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
                "accent" -> Unit
                else -> if (showLetters) {
                    Text(
                        text = letters,
                        fontSize = letterSp,
                        lineHeight = (letterSp.value + 2f).sp,
                        letterSpacing = letterTracking,
                        color = letterColor
                    )
                }
            }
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
