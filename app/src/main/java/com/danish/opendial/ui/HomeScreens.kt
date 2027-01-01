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
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridItemSpan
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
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
import com.danish.opendial.LocalPrivateLocked
import com.danish.opendial.LocalRequirePrivateAccess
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
import com.danish.opendial.ui.theme.LocalUiStyle
import com.danish.opendial.ui.theme.MissedRed
import com.danish.opendial.ui.theme.OutgoingGreen
import com.danish.opendial.util.ContactSections
import com.danish.opendial.util.PhoneUtils
import com.danish.opendial.util.RecentsGrouping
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
                .heightIn(min = 52.dp),
            shape = shape,
            color = if (searchActive) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (searchActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            ),
            shadowElevation = if (searchActive) 2.dp else 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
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
                        .defaultMinSize(minHeight = 44.dp)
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

private data class RecentsPalette(
    val background: Color,
    val title: Color,
    val subtitle: Color,
    val divider: Color,
    val badgeBackground: Color,
    val badgeText: Color,
    val missed: Color,
    val selected: Color
)

@Composable
private fun recentsPalette(): RecentsPalette {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    return RecentsPalette(
        background = scheme.background,
        title = scheme.onSurface,
        subtitle = scheme.onSurfaceVariant,
        divider = scheme.outlineVariant.copy(alpha = if (dark) 0.45f else 0.65f),
        badgeBackground = scheme.surfaceContainerHigh,
        badgeText = scheme.onSurfaceVariant,
        missed = if (dark) Color(0xFFF28B82) else scheme.error,
        selected = scheme.primaryContainer.copy(alpha = if (dark) 0.42f else 0.55f)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RecentsTab(
    vm: DialerViewModel,
    filter: RecentFilter,
    onOpenDialpad: () -> Unit,
    onOpenContact: (String) -> Unit,
    onOpenHistory: (String) -> Unit,
    onRequestPermissions: () -> Unit,
    onRequestDefaultDialer: () -> Unit,
    onOpenStats: () -> Unit = {},
    onOpenReminders: () -> Unit = {}
) {
    val context = LocalContext.current
    val callLog by vm.callLog.collectAsState()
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
    if (vm.callLogRestricted) {
        val restrictedAction: () -> Unit =
            if (!vm.isDefaultDialer) onRequestDefaultDialer else ({ vm.reloadCallLog() })
        PermissionPrompt(
            iconRes = R.drawable.ic_history,
            title = "Call history unavailable",
            message = if (!vm.isDefaultDialer) {
                "Android could not read the call log. Make OpenDial your default dialer or check call-log permission in system settings."
            } else {
                "Android could not read the call log right now. Check call-log permission in system settings and try again."
            },
            buttonText = if (!vm.isDefaultDialer) "Set default dialer" else "Retry",
            onButtonClick = restrictedAction
        )
        return
    }

    var activeFilter by remember(filter) { mutableStateOf(filter) }

    val filtered = remember(callLog, activeFilter) {
        when (activeFilter) {
            RecentFilter.ALL -> callLog
            RecentFilter.MISSED -> callLog.filter { RecentsStyle.isMissedType(it.type) }
            RecentFilter.INCOMING -> callLog.filter { it.type == CallLog.Calls.INCOMING_TYPE }
            RecentFilter.OUTGOING -> callLog.filter { it.type == CallLog.Calls.OUTGOING_TYPE }
        }
    }
    // Group calls PER DAY using Google Phone consecutive direction-split streaks:
    // missed calls stay in their own red row even after you call back, and outgoing
    // calls ("calls you placed") always show clearly with a blue ↗ arrow.
    val grouped = remember(filtered) {
        val byDay = LinkedHashMap<String, MutableList<CallLogItem>>()
        filtered.sortedByDescending { it.date }.forEach { item ->
            val day = PhoneUtils.formatDay(item.date)
            byDay.getOrPut(day) { mutableListOf() }.add(item)
        }
        byDay.mapValues { (_, dayItems) -> RecentsGrouping.groupConsecutive(dayItems) }
    }

    val palette = recentsPalette()
    val uiStyle = LocalUiStyle.current
    val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val rowShape = RoundedCornerShape(uiStyle.cardCorner)

    var selection by remember { mutableStateOf(setOf<Long>()) }
    var expanded by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<List<CallLogItem>?>(null) }
    var remindTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    val simSlotMap = remember(context) { com.danish.opendial.util.SimUtils.resolveSimSlotMap(context) }
    var statsDayTick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(60_000L)
            statsDayTick++
        }
    }
    val statsNow = remember(callLog.size, statsDayTick) { System.currentTimeMillis() }
    val todayStats = remember(callLog, statsNow) {
        com.danish.opendial.util.CallStats.today(callLog, statsNow)
    }
    val showStatsPill = todayStats.totalCalls > 0
    val statsText = remember(todayStats) {
        com.danish.opendial.util.CallStats.formatSummary("Today", todayStats)
    }
    val missedTodayCount = remember(callLog, statsNow) {
        val todayLabel = PhoneUtils.formatDay(statsNow)
        callLog.count { RecentsStyle.isMissedType(it.type) && PhoneUtils.formatDay(it.date) == todayLabel }
    }
    val callbackReminders by androidx.compose.runtime.produceState(
        initialValue = emptyList<com.danish.opendial.util.CallbackReminder>(),
        context,
        callLog.size,
        statsDayTick
    ) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            com.danish.opendial.data.CallbackReminderRepository.get(context.applicationContext).getAll()
        }
    }
    val unreturnedCount = remember(callLog, callbackReminders, statsNow) {
        val events = callLog.map {
            com.danish.opendial.util.CallEvent(
                number = it.number,
                type = it.type,
                date = it.date,
                durationSec = it.durationSec,
                cachedName = it.cachedName
            )
        }
        com.danish.opendial.util.CallbackReminderLogic.computeUnreturnedMissed(events, callbackReminders, statsNow).size
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        if (filtered.isEmpty() && activeFilter == RecentFilter.ALL) {
            EmptyState(
                iconRes = R.drawable.ic_history,
                title = "No calls yet",
                message = "Your call history will appear here. Open the keypad to make your first call.",
                actionLabel = if (!vm.isDefaultDialer) "Set OpenDial as default dialer" else null,
                onAction = if (!vm.isDefaultDialer) onRequestDefaultDialer else null,
                modifier = Modifier.padding(bottom = 80.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = uiStyle.listBottomPadding)
            ) {
                if (selection.isEmpty()) {
                    item(key = "quick_filter_chips") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RecentFilter.entries.forEach { chip ->
                                val selected = activeFilter == chip
                                val chipAccent = when (chip) {
                                    RecentFilter.MISSED -> callTypeColor(CallLog.Calls.MISSED_TYPE)
                                    RecentFilter.OUTGOING -> callTypeColor(CallLog.Calls.OUTGOING_TYPE)
                                    RecentFilter.INCOMING -> callTypeColor(CallLog.Calls.INCOMING_TYPE)
                                    RecentFilter.ALL -> MaterialTheme.colorScheme.primary
                                }
                                val chipBg = if (selected) {
                                    if (chip == RecentFilter.ALL) MaterialTheme.colorScheme.primaryContainer
                                    else chipAccent.copy(alpha = if (darkTheme) 0.24f else 0.16f)
                                } else {
                                    palette.badgeBackground
                                }
                                val chipText = if (selected) {
                                    if (chip == RecentFilter.ALL) MaterialTheme.colorScheme.onPrimaryContainer
                                    else chipAccent
                                } else if (chip == RecentFilter.MISSED && missedTodayCount > 0) {
                                    palette.missed
                                } else {
                                    palette.badgeText
                                }
                                val chipLabel = if (chip == RecentFilter.MISSED && missedTodayCount > 0) {
                                    "Missed ($missedTodayCount)"
                                } else {
                                    chip.label
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(chipBg)
                                        .clickable {
                                            activeFilter = chip
                                            expanded = null
                                        }
                                        .padding(horizontal = 14.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = chipLabel,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = chipText,
                                        maxLines = 1
                                    )
                                }
                            }
                            if (unreturnedCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(palette.missed.copy(alpha = if (darkTheme) 0.22f else 0.14f))
                                        .clickable { onOpenReminders() }
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = "Return calls ($unreturnedCount) ›",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.missed,
                                        maxLines = 1
                                    )
                                }
                            }
                            if (showStatsPill) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(palette.badgeBackground)
                                        .clickable { onOpenStats() }
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = "$statsText ›",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
                if (filtered.isEmpty()) {
                    item(key = "filtered_empty") {
                        EmptyState(
                            iconRes = R.drawable.ic_history,
                            title = "No ${activeFilter.label.lowercase()}",
                            message = "Tap All above to view your complete call history.",
                            actionLabel = "Show all calls",
                            onAction = { activeFilter = RecentFilter.ALL },
                            modifier = Modifier.padding(top = 36.dp, bottom = 80.dp)
                        )
                    }
                }
                if (!vm.isDefaultDialer) {
                    item(key = "default_dialer_banner") {
                        Column(Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "Make OpenDial your default dialer",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.title
                                    )
                                    Text(
                                        "Unlock the custom call screen, call blocking and call-log editing.",
                                        fontSize = 11.sp,
                                        color = palette.subtitle
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                TextButton(onClick = onRequestDefaultDialer) {
                                    Text(
                                        "Set",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp)
                                    .height(1.dp)
                                    .background(palette.divider)
                            )
                        }
                    }
                }
                if (selection.isEmpty() && activeFilter == RecentFilter.ALL && vm.favourites.isNotEmpty()) {
                    item(key = "quick_call_strip") {
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 6.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(
                                vm.favourites.distinctBy { it.contactId to it.number },
                                key = { "qfav_${it.contactId}_${it.number}" }
                            ) { fav ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(60.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .combinedClickable(
                                            onClick = { PhoneUtils.call(context, fav.number) },
                                            onLongClick = { onOpenContact(fav.number) }
                                        )
                                        .padding(vertical = 4.dp)
                                ) {
                                    ContactAvatar(
                                        name = fav.name,
                                        number = fav.number,
                                        contactId = fav.contactId,
                                        size = 46.dp,
                                        gradient = false
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = fav.name.substringBefore(' ').ifBlank { fav.name },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.title,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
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
                grouped.forEach { (day, dayGroups) ->
                    item(key = "day_$day") {
                        RecentsDayHeader(day, palette)
                    }
                    items(dayGroups, key = { "${day}_${it.latest.id}_${it.key}" }) { group ->
                        val item = group.latest
                        val rowKey = "${day}_${group.latest.id}_${group.key}"
                        val contact = vm.findContact(item.number)
                        val displayName = contact?.name
                            ?: item.cachedName?.takeIf { it.isNotBlank() }?.let { PhoneUtils.formatDisplayNumber(it) }
                            ?: PhoneUtils.formatDisplayNumber(item.number).ifBlank { "Unknown" }
                        val isLatestMissed = RecentsStyle.isMissedType(item.type)
                        val arrowTint = callTypeColor(item.type)
                        val timeText = PhoneUtils.formatTime(item.date)
                        val isExpanded = expanded == rowKey
                        val selecting = selection.isNotEmpty()
                        val groupIds = group.items.map { it.id }
                        val checked = groupIds.all { it in selection }
                        val swipeEnabled = vm.uiPrefs.swipeToCall
                        fun toggleGroup() {
                            selection = if (checked) selection - groupIds.toSet() else selection + groupIds
                        }
                        val rowModifier = when {
                            uiStyle.isHairline -> Modifier
                                .fillMaxWidth()
                                .background(if (selecting && checked) palette.selected else Color.Transparent)
                            uiStyle.isGlass -> Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = uiStyle.cardGap / 2)
                                .clip(rowShape)
                                .background(
                                    if (selecting && checked) palette.selected
                                    else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (darkTheme) 0.58f else 0.78f),
                                    rowShape
                                )
                                .liquidGlassSurface(
                                    shape = rowShape,
                                    alpha = if (darkTheme) 0.08f else 0.14f,
                                    borderAlpha = if (darkTheme) 0.28f else 0.65f,
                                    borderWidth = 1.dp
                                )
                            else -> Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = uiStyle.cardGap / 2)
                                .clip(rowShape)
                                .background(
                                    if (selecting && checked) palette.selected
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
                                    rowShape
                                )
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (darkTheme) 0.35f else 0.55f),
                                    rowShape
                                )
                        }
                        Column(
                            modifier = rowModifier
                                .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
                                .then(
                                    if (swipeEnabled) Modifier.pointerInput(rowKey, selecting) {
                                        if (selecting) return@pointerInput
                                        var dragged = 0f
                                        detectHorizontalDragGestures(
                                            onDragStart = { dragged = 0f },
                                            onDragCancel = { dragged = 0f },
                                            onDragEnd = {
                                                val threshold = 105.dp.toPx()
                                                when (RecentsSwipe.resolve(dragged, threshold)) {
                                                    RecentsSwipeAction.CALL -> {
                                                        if (item.number.isNotBlank()) PhoneUtils.call(context, item.number)
                                                        else Toast.makeText(context, "Private number has no details", Toast.LENGTH_SHORT).show()
                                                    }
                                                    RecentsSwipeAction.DELETE -> pendingDelete = group.items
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
                                        if (selecting) toggleGroup()
                                        else expanded = if (isExpanded) null else rowKey
                                    },
                                    onLongClick = { toggleGroup() }
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = if (uiStyle.isHairline) 16.dp else 12.dp,
                                        end = 12.dp,
                                        top = uiStyle.rowVerticalPadding,
                                        bottom = uiStyle.rowVerticalPadding
                                    ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (selecting) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { value ->
                                            selection = if (value) selection + groupIds else selection - groupIds.toSet()
                                        }
                                    )
                                    Spacer(Modifier.width(4.dp))
                                }
                                ContactAvatar(
                                    name = contact?.name ?: item.cachedName,
                                    number = item.number,
                                    contactId = contact?.contactId ?: -1L,
                                    size = uiStyle.avatarSize,
                                    gradient = false,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            if (selecting) toggleGroup()
                                            else if (item.number.isNotBlank()) onOpenContact(item.number)
                                            else Toast.makeText(context, "Private number has no details", Toast.LENGTH_SHORT).show()
                                        }
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = displayName,
                                            fontSize = 16.sp,
                                            fontWeight = if (isLatestMissed) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isLatestMissed) palette.missed else palette.title,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (group.count > 1) {
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                text = "(${group.count})",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = if (isLatestMissed) palette.missed.copy(alpha = 0.85f) else palette.subtitle,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            painterResource(callTypeIcon(item.type)),
                                            contentDescription = RecentsStyle.callDirectionLabel(item.type),
                                            tint = arrowTint,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        val dirSummary = RecentsStyle.googleRecordSummary(item.type, item.durationSec)
                                        val dirText = buildAnnotatedString {
                                            when {
                                                isLatestMissed -> withStyle(SpanStyle(color = palette.missed, fontWeight = FontWeight.Medium)) {
                                                    append(dirSummary)
                                                }
                                                item.type == CallLog.Calls.OUTGOING_TYPE -> {
                                                    withStyle(SpanStyle(color = arrowTint, fontWeight = FontWeight.Medium)) {
                                                        append("Outgoing")
                                                    }
                                                    val rest = dirSummary.removePrefix("Outgoing")
                                                    if (rest.isNotEmpty()) append(rest)
                                                }
                                                item.type == CallLog.Calls.INCOMING_TYPE -> {
                                                    withStyle(SpanStyle(color = arrowTint, fontWeight = FontWeight.Medium)) {
                                                        append("Incoming")
                                                    }
                                                    val rest = dirSummary.removePrefix("Incoming")
                                                    if (rest.isNotEmpty()) append(rest)
                                                }
                                                else -> append(dirSummary)
                                            }
                                        }
                                        Text(
                                            text = dirText,
                                            fontSize = 12.5.sp,
                                            color = if (isLatestMissed) palette.missed.copy(alpha = 0.90f) else palette.subtitle,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (timeText.isNotEmpty()) {
                                            Text(
                                                text = " · $timeText",
                                                fontSize = 12.5.sp,
                                                color = if (isLatestMissed) palette.missed.copy(alpha = 0.85f) else palette.subtitle,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                        val simSlot = item.viaNumber?.let { simSlotMap[it] }
                                        if (simSlot != null && simSlotMap.size >= 2) {
                                            Spacer(Modifier.width(6.dp))
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(5.dp))
                                                    .background(palette.badgeBackground)
                                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                            ) {
                                                Text(
                                                    text = "SIM $simSlot",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = palette.badgeText,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                RecentCallBackButton(
                                    contentDescription = "Call $displayName",
                                    onClick = {
                                        if (selecting) toggleGroup() else PhoneUtils.call(context, item.number)
                                    }
                                )
                            }
                            if (isExpanded && !selecting) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 70.dp, end = 16.dp)
                                        .height(1.dp)
                                        .background(palette.divider)
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 70.dp, end = 8.dp, top = 6.dp, bottom = 4.dp)
                                ) {
                                    Text(
                                        text = if (group.count > 1) {
                                            "${group.count} ${RecentsStyle.callDirectionLabel(item.type).lowercase()} calls"
                                        } else {
                                            item.number.ifBlank { RecentsStyle.callTypeLabel(item.type) }
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isLatestMissed) palette.missed else palette.subtitle
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(top = 2.dp, bottom = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        if (contact != null) {
                                            RecentAction(R.drawable.ic_view_contact, "Profile") { onOpenContact(item.number) }
                                        } else {
                                            RecentAction(R.drawable.ic_person_add, "Save") {
                                                if (item.number.isNotBlank()) onOpenContact(item.number)
                                                else Toast.makeText(context, "Private number has no details", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        RecentAction(R.drawable.ic_chat, "Message") { PhoneUtils.sendSms(context, item.number) }
                                        val waPhone = vm.whatsAppPhone(item.number)
                                        if (waPhone != null) {
                                            RecentAction(R.drawable.ic_whatsapp, "WhatsApp") { PhoneUtils.openWhatsApp(context, item.number, waPhone) }
                                        }
                                        if (item.number.isNotBlank()) {
                                            RecentAction(R.drawable.ic_alarm, "Remind") { remindTarget = item.number to displayName }
                                        }
                                        RecentAction(R.drawable.ic_history, "History") {
                                            if (item.number.isNotBlank()) onOpenHistory(item.number)
                                            else Toast.makeText(context, "Private number has no details", Toast.LENGTH_SHORT).show()
                                        }
                                        if (contact != null) {
                                            val isFav = vm.isFavourite(item.number)
                                            RecentAction(
                                                if (isFav) R.drawable.ic_star_fill else R.drawable.ic_star_outline,
                                                if (isFav) "Unpin" else "Pin"
                                            ) { vm.toggleFavourite(contact) }
                                        }
                                        if (item.number.isNotBlank()) {
                                            RecentAction(R.drawable.ic_content_copy_fill, "Copy") {
                                                try {
                                                    val cm = context.getSystemService(android.content.ClipboardManager::class.java)
                                                    cm?.setPrimaryClip(android.content.ClipData.newPlainText("Phone number", item.number))
                                                    Toast.makeText(context, "Number copied", Toast.LENGTH_SHORT).show()
                                                } catch (_: Exception) {
                                                    Toast.makeText(context, "Could not copy number", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                            val isBlocked = vm.isBlocked(item.number)
                                            RecentAction(
                                                R.drawable.ic_block,
                                                if (isBlocked) "Unblock" else "Block"
                                            ) { vm.setBlocked(item.number, !isBlocked) }
                                        }
                                    }
                                    group.items.forEach { record ->
                                        RecentGroupCallRow(
                                            item = record,
                                            callerName = displayName,
                                            palette = palette,
                                            onCall = {
                                                PhoneUtils.call(context, record.number.ifBlank { group.number })
                                            }
                                        )
                                    }
                                }
                            }
                            if (uiStyle.isHairline) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 70.dp, end = 16.dp)
                                        .height(1.dp)
                                        .background(palette.divider)
                                )
                            }
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = uiStyle.fabBottomPadding)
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

    remindTarget?.let { (number, label) ->
        AlertDialog(
            onDismissRequest = { remindTarget = null },
            title = { Text("Remind to call back") },
            text = {
                Column {
                    listOf(
                        "In 15 minutes" to 15L,
                        "In 30 minutes" to 30L,
                        "In 1 hour" to 60L,
                        "In 3 hours" to 180L
                    ).forEach { (title, mins) ->
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val triggerAt = System.currentTimeMillis() + mins * 60_000L
                                    vm.addNote(number, label, "Call back $label", reminderAt = triggerAt)
                                    Toast.makeText(context, "Reminder set: $title", Toast.LENGTH_SHORT).show()
                                    remindTarget = null
                                }
                                .padding(vertical = 12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { remindTarget = null }) { Text("Cancel") }
            }
        )
    }
    pendingDelete?.let { items ->
        val deleteTitle = if (items.size == 1) "Delete this call?" else "Delete ${items.size} calls?"
        val deleteMessage = if (items.size == 1) {
            "This call can be restored from Settings › Recently deleted within ${vm.custom.settings.recentlyDeletedDays} days."
        } else {
            "These calls can be restored from Settings › Recently deleted within ${vm.custom.settings.recentlyDeletedDays} days."
        }
        ConfirmDialog(
            title = deleteTitle,
            message = deleteMessage,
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
private fun RecentsDayHeader(day: String, palette: RecentsPalette) {
    Text(
        text = day.uppercase(),
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
        color = palette.subtitle,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)
    )
}

@Composable
private fun RecentCountBadge(count: Int, palette: RecentsPalette) {
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 20.dp, minHeight = 18.dp)
            .clip(RoundedCornerShape(50))
            .background(palette.badgeBackground)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = count.toString(),
            fontSize = 11.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.badgeText,
            maxLines = 1
        )
    }
}

@Composable
private fun RecentMissedBadge(count: Int, palette: RecentsPalette) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(palette.missed.copy(alpha = 0.16f))
            .padding(horizontal = 6.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = RecentsStyle.missedBadgeLabel(count),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.missed,
            maxLines = 1
        )
    }
}

@Composable
private fun RecentCallBackButton(
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(CallGreen.copy(alpha = 0.14f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painterResource(R.drawable.ic_call),
            contentDescription = contentDescription,
            tint = CallGreen,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun RecentGroupCallRow(
    item: CallLogItem,
    callerName: String,
    palette: RecentsPalette,
    onCall: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painterResource(callTypeIcon(item.type)),
            contentDescription = RecentsStyle.callDirectionLabel(item.type),
            tint = callTypeColor(item.type),
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            val isRowMissed = RecentsStyle.isMissedType(item.type)
            Text(
                text = RecentsStyle.googleRecordSummary(item.type, item.durationSec),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = when {
                    isRowMissed -> palette.missed
                    item.type == CallLog.Calls.OUTGOING_TYPE || item.type == CallLog.Calls.INCOMING_TYPE -> callTypeColor(item.type)
                    else -> palette.title
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = PhoneUtils.formatCallDate(item.date),
                fontSize = 12.sp,
                color = palette.subtitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(6.dp))
        RecentCallBackButton(
            contentDescription = "Call back $callerName",
            onClick = onCall
        )
    }
}

internal data class ListCardPalette(
    val card: Color,
    val border: Color,
    val title: Color,
    val subtitle: Color,
    val time: Color
)

@Composable
internal fun listCardPalette(): ListCardPalette {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    return ListCardPalette(
        card = scheme.surfaceContainerLow,
        border = scheme.outlineVariant.copy(alpha = if (dark) 0.40f else 0.60f),
        title = scheme.onSurface,
        subtitle = scheme.onSurfaceVariant,
        time = scheme.onSurface
    )
}

@Composable
internal fun ListPill(text: String) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(top = 8.dp, bottom = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(scheme.primaryContainer)
                .padding(horizontal = 14.dp, vertical = 3.dp)
        ) {
            Text(
                text = text,
                fontSize = 13.sp,
                color = scheme.onPrimaryContainer,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.2.sp
            )
        }
    }
}

@Composable
internal fun ListCallButton(
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(CallGreen.copy(alpha = 0.14f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painterResource(R.drawable.ic_call),
            contentDescription = contentDescription,
            tint = CallGreen,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun RecentAction(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painterResource(icon),
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1
        )
    }
}

internal fun callTypeIcon(type: Int): Int = when (type) {
    CallLog.Calls.INCOMING_TYPE -> R.drawable.ic_call_received
    CallLog.Calls.OUTGOING_TYPE -> R.drawable.ic_call_made
    CallLog.Calls.MISSED_TYPE, CallLog.Calls.REJECTED_TYPE -> R.drawable.ic_call_missed
    CallLog.Calls.BLOCKED_TYPE -> R.drawable.ic_block
    CallLog.Calls.VOICEMAIL_TYPE -> R.drawable.ic_voicemail
    else -> R.drawable.ic_call
}

@Composable
internal fun callTypeColor(type: Int): Color {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return when (type) {
        CallLog.Calls.MISSED_TYPE, CallLog.Calls.REJECTED_TYPE, CallLog.Calls.BLOCKED_TYPE ->
            if (dark) Color(0xFFF28B82) else Color(0xFFD93025)
        CallLog.Calls.OUTGOING_TYPE ->
            if (dark) Color(0xFF60A5FA) else Color(0xFF1A73E8)
        CallLog.Calls.INCOMING_TYPE ->
            if (dark) Color(0xFF4ADE80) else Color(0xFF188038)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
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
    val cards = listCardPalette()
    val uiStyle = LocalUiStyle.current
    val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val grouped = remember(vm.contacts) {
        ContactSections.grouped(vm.contacts) { it.name.ifBlank { it.number } }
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
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = uiStyle.listBottomPadding)
            ) {
                grouped.forEach { (letter, contacts) ->
                    item(key = "letter_$letter") {
                        ListPill(letter)
                    }
                    items(contacts, key = { "${it.contactId}:${it.normalized}" }) { contact ->
                        val displayName = contact.name.ifBlank { contact.number }
                        val cardShape = RoundedCornerShape(uiStyle.cardCorner)
                        val rowMod = when {
                            uiStyle.isHairline -> Modifier
                                .fillMaxWidth()
                                .clickable { onOpenContact(contact.number) }
                                .padding(
                                    horizontal = 16.dp,
                                    vertical = uiStyle.rowVerticalPadding
                                )
                            uiStyle.isGlass -> Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = uiStyle.cardGap / 2)
                                .clip(cardShape)
                                .background(
                                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (darkTheme) 0.58f else 0.78f),
                                    cardShape
                                )
                                .liquidGlassSurface(
                                    shape = cardShape,
                                    alpha = if (darkTheme) 0.08f else 0.14f,
                                    borderAlpha = if (darkTheme) 0.28f else 0.65f,
                                    borderWidth = 1.dp
                                )
                                .clickable { onOpenContact(contact.number) }
                                .padding(
                                    start = 12.dp,
                                    end = 10.dp,
                                    top = uiStyle.rowVerticalPadding,
                                    bottom = uiStyle.rowVerticalPadding
                                )
                            else -> Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = uiStyle.cardGap / 2)
                                .clip(cardShape)
                                .background(cards.card, cardShape)
                                .border(1.dp, cards.border, cardShape)
                                .clickable { onOpenContact(contact.number) }
                                .padding(
                                    start = 12.dp,
                                    end = 10.dp,
                                    top = uiStyle.rowVerticalPadding,
                                    bottom = uiStyle.rowVerticalPadding
                                )
                        }
                        Column(Modifier.fillMaxWidth()) {
                            Row(
                                modifier = rowMod,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ContactAvatar(
                                    name = contact.name,
                                    number = contact.number,
                                    contactId = contact.contactId,
                                    size = uiStyle.avatarSize,
                                    gradient = false
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = cards.title,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (contact.name.isNotBlank()) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = contact.number,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cards.subtitle,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                ListCallButton(
                                    contentDescription = "Call $displayName",
                                    onClick = { PhoneUtils.call(context, contact.number) }
                                )
                            }
                            if (uiStyle.isHairline) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 70.dp, end = 16.dp)
                                        .height(1.dp)
                                        .background(cards.border.copy(alpha = 0.7f))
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
                .padding(end = 16.dp, bottom = uiStyle.fabBottomPadding),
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

    val uiStyle = LocalUiStyle.current
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val surfaceTop = MaterialTheme.colorScheme.surface
    val surfaceMid = MaterialTheme.colorScheme.surfaceContainerLow

    Box(Modifier.fillMaxSize()) {
        // Soft colour field behind the Liquid Glass cards (Favourites tab).
        if (uiStyle.isGlass) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawRect(Brush.verticalGradient(listOf(surfaceTop, surfaceMid, surfaceTop)))
                        fun blob(cx: Float, cy: Float, r: Float, color: Color, alpha: Float) {
                            val center = Offset(size.width * cx, size.height * cy)
                            val radius = size.width * r
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        color.copy(alpha = alpha),
                                        color.copy(alpha = alpha * 0.45f),
                                        Color.Transparent
                                    ),
                                    center = center,
                                    radius = radius
                                ),
                                radius = radius,
                                center = center
                            )
                        }
                        val boost = if (dark) 0.30f else 0.18f
                        blob(0.12f, 0.08f, 0.86f, primary, boost)
                        blob(0.94f, 0.24f, 0.76f, tertiary, boost * 0.9f)
                        blob(0.16f, 0.60f, 0.80f, secondary, boost * 0.72f)
                        blob(0.90f, 0.90f, 0.86f, primary, boost * 0.62f)
                    }
            )
        }
        if (vm.favourites.isEmpty()) {
            EmptyState(
                iconRes = R.drawable.ic_star,
                title = "No favourites yet",
                message = "Add contacts you call often. Favourites can be reordered and used for speed dial.",
                actionLabel = "Add favourite",
                onAction = { showPicker = true },
                modifier = Modifier.padding(bottom = if (uiStyle.floatingNav) 96.dp else 0.dp)
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = 12.dp,
                    bottom = if (uiStyle.floatingNav) 136.dp else 104.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "fav_header", span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = "${vm.favourites.size} favourite${if (vm.favourites.size == 1) "" else "s"}" +
                            " · tap to open, hold for options",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 2.dp)
                    )
                }
                item(key = "add_fav") {
                    FavouriteAddGlassCard(onClick = { showPicker = true })
                }
                itemsIndexed(
                    vm.favourites,
                    key = { index, f -> "${index}_${PhoneUtils.normalize(f.number)}_${f.number}" }
                ) { _, favourite ->
                    val normalized = PhoneUtils.normalize(favourite.number)
                    val contact = vm.findContact(favourite.number)
                    val speedKey = vm.speedDial.entries.firstOrNull {
                        PhoneUtils.normalize(it.value.number) == normalized
                    }?.key
                    val displayName = contact?.name ?: favourite.name
                    FavouriteGlassCard(
                        name = displayName,
                        number = favourite.number,
                        contactId = contact?.contactId ?: favourite.contactId,
                        speedKey = speedKey,
                        onClick = { onOpenContact(favourite.number) },
                        onLongClick = { actionFor = favourite },
                        onCall = { PhoneUtils.call(context, favourite.number) },
                        onOptions = { actionFor = favourite }
                    )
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

// ---- Favourites Liquid Glass cards (beta v2.1.30-beta.8) -----------------

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavouriteGlassCard(
    name: String,
    number: String,
    contactId: Long,
    speedKey: Int?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onCall: () -> Unit,
    onOptions: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val uiStyle = LocalUiStyle.current
    val dark = scheme.background.luminance() < 0.5f
    val shape = RoundedCornerShape(uiStyle.cardCorner.coerceAtLeast(14.dp))
    val glassTop = scheme.surfaceContainerHigh.copy(alpha = if (dark) 0.62f else 0.80f)
    val glassBottom = scheme.surfaceContainer.copy(alpha = if (dark) 0.46f else 0.64f)
    val hairline = if (dark) 0.52f else 0.86f
    val pillShape = RoundedCornerShape(50)
    val cardMod = when {
        uiStyle.isGlass -> Modifier
            .fillMaxWidth()
            .heightIn(min = 176.dp)
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = scheme.primary.copy(alpha = 0.14f),
                spotColor = scheme.primary.copy(alpha = 0.20f)
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(glassTop, glassBottom)), shape)
            .liquidGlassSurface(
                shape = shape,
                alpha = if (dark) 0.12f else 0.20f,
                borderAlpha = hairline,
                borderWidth = 1.2.dp
            )
        uiStyle.isHairline -> Modifier
            .fillMaxWidth()
            .heightIn(min = 176.dp)
            .clip(shape)
            .background(scheme.surface, shape)
            .border(1.dp, scheme.outlineVariant, shape)
        else -> Modifier
            .fillMaxWidth()
            .heightIn(min = 176.dp)
            .clip(shape)
            .background(scheme.surfaceContainerLow, shape)
            .border(1.dp, scheme.outlineVariant.copy(alpha = if (dark) 0.40f else 0.60f), shape)
    }
    Column(
        modifier = cardMod
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = if (dark) 0.70f else 0.95f),
                                Color.White.copy(alpha = if (dark) 0.16f else 0.40f)
                            )
                        ),
                        shape = CircleShape
                    )
                    .padding(3.dp),
                contentAlignment = Alignment.Center
            ) {
                ContactAvatar(
                    name = name,
                    number = number,
                    contactId = contactId,
                    size = 52.dp,
                    gradient = false
                )
            }
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(
                        Color.White.copy(alpha = if (dark) 0.10f else 0.34f),
                        CircleShape
                    )
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = if (dark) 0.24f else 0.60f),
                        shape = CircleShape
                    )
                    .clickable(onClick = onOptions),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_more_horiz),
                    contentDescription = "Favourite options",
                    tint = scheme.onSurface.copy(alpha = 0.85f),
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .shadow(
                        elevation = 6.dp,
                        shape = CircleShape,
                        ambientColor = CallButtonGreen.copy(alpha = 0.35f),
                        spotColor = CallButtonGreen.copy(alpha = 0.42f)
                    )
                    .clip(CircleShape)
                    .liquidColorFill(CallButtonGreen, CircleShape, borderAlpha = 0.72f, borderWidth = 1.2.dp)
                    .clickable(onClick = onCall),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_call),
                    contentDescription = "Call $name",
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = name,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = number,
                fontSize = 12.sp,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            modifier = Modifier
                .clip(pillShape)
                .background(
                    Color.White.copy(alpha = if (dark) 0.10f else 0.32f),
                    pillShape
                )
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = if (dark) 0.20f else 0.55f),
                    shape = pillShape
                )
                .padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painterResource(if (speedKey != null) R.drawable.ic_star_fill else R.drawable.ic_star_outline),
                contentDescription = null,
                tint = if (speedKey != null) scheme.primary else scheme.onSurfaceVariant,
                modifier = Modifier.size(12.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = if (speedKey != null) "Speed dial $speedKey" else "Favourite",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FavouriteAddGlassCard(onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val uiStyle = LocalUiStyle.current
    val dark = scheme.background.luminance() < 0.5f
    val cornerDp = uiStyle.cardCorner.coerceAtLeast(14.dp)
    val shape = RoundedCornerShape(cornerDp)
    val borderColor = scheme.onSurface.copy(alpha = if (dark) 0.34f else 0.30f)
    val sheenCenter = Offset(0f, 0f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 176.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        scheme.surfaceContainerHigh.copy(alpha = if (dark) 0.42f else 0.58f),
                        scheme.surfaceContainer.copy(alpha = if (dark) 0.26f else 0.42f)
                    )
                ),
                shape
            )
            .drawBehind {
                val stroke = 1.4.dp.toPx()
                val inset = stroke / 2f
                val corner = CornerRadius(cornerDp.toPx() - inset, cornerDp.toPx() - inset)
                val path = Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = inset,
                            top = inset,
                            right = size.width - inset,
                            bottom = size.height - inset,
                            cornerRadius = corner
                        )
                    )
                }
                drawPath(
                    path = path,
                    color = borderColor,
                    style = Stroke(
                        width = stroke,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f), 0f)
                    )
                )
                val radius = size.width * 0.85f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (dark) 0.10f else 0.30f),
                            Color.Transparent
                        ),
                        center = sheenCenter,
                        radius = radius
                    ),
                    radius = radius,
                    center = sheenCenter
                )
            }
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(scheme.primary.copy(alpha = if (dark) 0.24f else 0.16f), CircleShape)
                .liquidGlassSurface(
                    shape = CircleShape,
                    alpha = if (dark) 0.14f else 0.24f,
                    borderAlpha = if (dark) 0.55f else 0.85f,
                    borderWidth = 1.2.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(R.drawable.ic_person_add),
                contentDescription = "Add favourite",
                tint = scheme.primary,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Add favourite",
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = scheme.onSurface,
            maxLines = 1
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
    val uiStyle = LocalUiStyle.current
    val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var pendingDelete by remember { mutableStateOf<Note?>(null) }

    Box(Modifier.fillMaxSize()) {
        if (vm.notes.isEmpty()) {
            EmptyState(
                iconRes = R.drawable.ic_notes,
                title = "No notes yet",
                message = "Write notes for a number, set a reminder and see them right on the call screen.",
                actionLabel = "Add note",
                onAction = onNewNote,
                modifier = Modifier.padding(bottom = if (uiStyle.floatingNav) 108.dp else 80.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = uiStyle.listBottomPadding)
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
                    val noteShape = RoundedCornerShape(uiStyle.cardCorner)
                    val noteMod = when {
                        uiStyle.isHairline -> Modifier
                            .fillMaxWidth()
                            .clickable { onOpenNote(note.id) }
                            .padding(start = 16.dp, end = 8.dp, top = uiStyle.rowVerticalPadding, bottom = uiStyle.rowVerticalPadding)
                        uiStyle.isGlass -> Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = uiStyle.cardGap / 2)
                            .clip(noteShape)
                            .background(
                                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (darkTheme) 0.58f else 0.78f),
                                noteShape
                            )
                            .liquidGlassSurface(
                                shape = noteShape,
                                alpha = if (darkTheme) 0.08f else 0.14f,
                                borderAlpha = if (darkTheme) 0.28f else 0.65f,
                                borderWidth = 1.dp
                            )
                            .clickable { onOpenNote(note.id) }
                            .padding(start = 16.dp, end = 8.dp, top = uiStyle.rowVerticalPadding + 2.dp, bottom = uiStyle.rowVerticalPadding + 2.dp)
                        else -> Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = uiStyle.cardGap / 2)
                            .clip(noteShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerLow, noteShape)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (darkTheme) 0.40f else 0.60f),
                                noteShape
                            )
                            .clickable { onOpenNote(note.id) }
                            .padding(start = 16.dp, end = 8.dp, top = uiStyle.rowVerticalPadding + 2.dp, bottom = uiStyle.rowVerticalPadding + 2.dp)
                    }
                    Column(modifier = noteMod) {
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
                    if (uiStyle.isHairline) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        )
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = onNewNote,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = uiStyle.fabBottomPadding),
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
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp)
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
    val privateLocked = LocalPrivateLocked.current
    val requirePrivateAccess = LocalRequirePrivateAccess.current
    val callLog by vm.callLog.collectAsState()
    val q = query.trim()
    val digits = q.filter { it.isDigit() }
    val dialable = q.filter { it.isDigit() || it == '*' || it == '#' }
    val hasUssd = dialable.contains('*') || dialable.contains('#')
    val contacts = remember(q, vm.contacts) {
        if (q.isEmpty()) emptyList()
        else vm.contacts.filter { c ->
            c.name.contains(q, ignoreCase = true) ||
                (digits.length >= 2 && c.normalized.contains(digits))
        }.take(30)
    }
    val notes = remember(q, vm.notes, privateLocked) {
        if (q.isEmpty() || privateLocked) emptyList()
        else vm.notes.filter { n ->
            n.text.contains(q, ignoreCase = true) || n.name.contains(q, ignoreCase = true) ||
                (digits.length >= 2 && PhoneUtils.normalize(n.number).contains(digits))
        }.take(20)
    }
    val recentNumbers = remember(q, digits, callLog) {
        if (digits.length < 3) emptyList()
        else callLog.map { it.number }.distinct()
            .filter { it.isNotBlank() && PhoneUtils.normalize(it).contains(digits) }
            .take(10)
    }
    val uiStyle = LocalUiStyle.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            bottom = if (uiStyle.floatingNav) 48.dp else 24.dp
        )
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
            val canDial = digits.length >= 3 || (hasUssd && dialable.length >= 3)
            if (canDial) {
                val dialTarget = if (q.trimStart().startsWith("+")) "+$dialable" else dialable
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
                            if (!hasUssd) {
                                val waPhone = remember(dialTarget, vm.whatsAppIndex) { vm.whatsAppPhone(dialTarget) }
                                if (waPhone != null) {
                                    TextButton(onClick = { PhoneUtils.openWhatsApp(context, dialTarget, waPhone) }) {
                                        Text("WhatsApp", color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.SemiBold)
                                    }
                                }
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
            if (privateLocked) {
                item(key = "h_notes") { SectionLabel("Notes") }
                item(key = "notes_locked") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { requirePrivateAccess {} }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(painterResource(R.drawable.ic_lock), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "Unlock Notes in app to search notes",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            } else if (notes.isNotEmpty()) {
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
            if (contacts.isEmpty() && notes.isEmpty() && recentNumbers.isEmpty() && !privateLocked && !PhoneUtils.looksLikeNumber(q) && !canDial) {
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
    width: Dp? = null,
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
        targetValue = if (pressed) 0.91f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "dialpadKeyScale"
    )
    val pressTint by animateColorAsState(
        targetValue = if (pressed) digitColor.copy(alpha = 0.12f) else Color.Transparent,
        label = "dialpadKeyTint"
    )
    val view = LocalView.current
    val letterSp = (if (letterSize > 0) letterSize.toFloat() else digitSize * 0.36f).coerceIn(6f, 20f).sp
    val letterTracking = (letterSp.value * 0.12f).coerceIn(0.4f, 1.4f).sp
    val badgeIconSize = (size.value * 0.25f).coerceIn(6f, 22f).dp
    Box(
        modifier = Modifier
            .then(
                if (width != null) Modifier.size(width = width, height = size)
                else Modifier.size(size)
            )
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(keyColor)
            .background(pressTint)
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
