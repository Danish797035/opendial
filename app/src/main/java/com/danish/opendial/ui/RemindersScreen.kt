package com.danish.opendial.ui

import android.provider.CallLog
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.danish.opendial.DialerViewModel
import com.danish.opendial.R
import com.danish.opendial.call.CallbackReminderNotifier
import com.danish.opendial.call.MissedCallNotifier
import com.danish.opendial.data.CallbackReminderRepository
import com.danish.opendial.ui.components.ContactAvatar
import com.danish.opendial.ui.components.EmptyState
import com.danish.opendial.ui.components.TopBar
import com.danish.opendial.ui.theme.LocalUiStyle
import com.danish.opendial.ui.theme.MissedRed
import com.danish.opendial.ui.theme.OutgoingGreen
import com.danish.opendial.util.CallEvent
import com.danish.opendial.util.CallbackReminder
import com.danish.opendial.util.CallbackReminderLogic
import com.danish.opendial.util.PhoneUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class ReturnCallsFilter(val label: String) {
    PENDING("Pending"),
    SCHEDULED("Scheduled"),
    DONE("Done")
}

/**
 * Local, offline Return Calls / Callback Reminders hub.
 * Tracks unreturned missed and rejected calls over the last 7 days with one-tap
 * scheduling (15m / 1h / Tonight), Call, SMS, and Done actions.
 */
@Composable
fun ReturnCallsScreen(
    vm: DialerViewModel,
    onBack: () -> Unit,
    onOpenContact: (String) -> Unit
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val repo = remember(appContext) { CallbackReminderRepository.get(appContext) }
    val callLog by vm.callLog.collectAsState()
    val contacts = vm.contacts
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var refreshTick by remember { mutableIntStateOf(0) }
    var activeFilter by remember { mutableStateOf(ReturnCallsFilter.PENDING) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val reminders by produceState<List<CallbackReminder>>(
        initialValue = emptyList(),
        repo,
        refreshTick
    ) {
        value = withContext(Dispatchers.IO) { repo.getAll() }
    }

    val now = remember(callLog, reminders, refreshTick) { System.currentTimeMillis() }

    val callEvents = remember(callLog) {
        callLog.map { item ->
            val mappedType = when (item.type) {
                CallLog.Calls.INCOMING_TYPE -> CallbackReminderLogic.TYPE_INCOMING
                CallLog.Calls.OUTGOING_TYPE -> CallbackReminderLogic.TYPE_OUTGOING
                CallLog.Calls.MISSED_TYPE -> CallbackReminderLogic.TYPE_MISSED
                CallLog.Calls.REJECTED_TYPE -> CallbackReminderLogic.TYPE_REJECTED
                else -> item.type
            }
            CallEvent(
                number = item.number,
                type = mappedType,
                date = item.date,
                durationSec = item.durationSec,
                cachedName = item.cachedName
            )
        }
    }

    val pendingEntries = remember(callEvents, reminders, now) {
        CallbackReminderLogic.computeUnreturnedMissed(
            callLog = callEvents,
            reminders = reminders,
            now = now,
            windowDays = CallbackReminderLogic.DEFAULT_WINDOW_DAYS
        )
    }
    val scheduledReminders = remember(reminders) {
        reminders
            .filter { it.status == CallbackReminder.STATUS_PENDING }
            .sortedBy { it.remindAt }
    }
    val doneReminders = remember(reminders) {
        reminders
            .filter { it.status == CallbackReminder.STATUS_DONE }
            .sortedByDescending { it.createdAt }
    }

    fun scheduleReminder(number: String, name: String, missedCount: Int, triggerAt: Long) {
        val currentNow = System.currentTimeMillis()
        scope.launch {
            val savedId = withContext(Dispatchers.IO) {
                val id = repo.upsertReminder(number, name, triggerAt, missedCount)
                if (id > 0L) {
                    CallbackReminderNotifier.schedule(appContext, id, number, name, triggerAt)
                }
                id
            }
            refreshTick++
            val message = if (savedId > 0L) {
                "Reminder set · ${CallbackReminderLogic.formatDueLabel(triggerAt, currentNow)}"
            } else {
                "Could not set reminder"
            }
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    fun markNumberOrReminderDone(
        reminderId: Long?,
        number: String,
        name: String,
        missedCount: Int
    ) {
        scope.launch {
            withContext(Dispatchers.IO) {
                if (reminderId != null && reminderId > 0L) {
                    repo.markDone(reminderId)
                    CallbackReminderNotifier.cancel(appContext, reminderId)
                } else {
                    val createdId = repo.upsertReminder(
                        number = number,
                        name = name,
                        remindAt = System.currentTimeMillis(),
                        missedCount = missedCount
                    )
                    if (createdId > 0L) {
                        repo.markDone(createdId)
                        CallbackReminderNotifier.cancel(appContext, createdId)
                    }
                }
                MissedCallNotifier.dismiss(appContext, MissedCallNotifier.NOTIFICATION_ID, number.trim())
            }
            refreshTick++
            Toast.makeText(context, "Marked done", Toast.LENGTH_SHORT).show()
        }
    }

    fun callAndComplete(reminderId: Long?, number: String, name: String, missedCount: Int) {
        PhoneUtils.call(context, number)
        scope.launch(Dispatchers.IO) {
            if (reminderId != null && reminderId > 0L) {
                repo.markDone(reminderId)
                CallbackReminderNotifier.cancel(appContext, reminderId)
            }
            val clearedIds = repo.markDoneForNumber(number)
            clearedIds.forEach { CallbackReminderNotifier.cancel(appContext, it) }
            if (reminderId == null && clearedIds.isEmpty()) {
                val createdId = repo.upsertReminder(
                    number = number,
                    name = name,
                    remindAt = System.currentTimeMillis(),
                    missedCount = missedCount
                )
                if (createdId > 0L) repo.markDone(createdId)
            }
            MissedCallNotifier.dismiss(appContext, MissedCallNotifier.NOTIFICATION_ID, number.trim())
            withContext(Dispatchers.Main) { refreshTick++ }
        }
    }

    fun deleteReminder(id: Long) {
        scope.launch {
            withContext(Dispatchers.IO) {
                CallbackReminderNotifier.cancel(appContext, id)
                repo.delete(id)
            }
            refreshTick++
            Toast.makeText(context, "Removed", Toast.LENGTH_SHORT).show()
        }
    }

    val scheme = MaterialTheme.colorScheme
    val pendingCount = pendingEntries.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .navigationBarsPadding()
    ) {
        TopBar(
            title = "Return calls",
            onBack = onBack,
            actions = {
                HeaderCountPill(count = pendingCount)
                Spacer(Modifier.width(8.dp))
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(scheme.surfaceContainerHigh)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ReturnCallsFilter.entries.forEach { filter ->
                val selected = activeFilter == filter
                val tabCount = when (filter) {
                    ReturnCallsFilter.PENDING -> pendingEntries.size
                    ReturnCallsFilter.SCHEDULED -> scheduledReminders.size
                    ReturnCallsFilter.DONE -> doneReminders.size
                }
                val tabLabel = if (tabCount > 0) "${filter.label} · $tabCount" else filter.label
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) scheme.primaryContainer else Color.Transparent)
                        .clickable { activeFilter = filter }
                        .padding(horizontal = 6.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tabLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        when (activeFilter) {
            ReturnCallsFilter.PENDING -> {
                if (pendingEntries.isEmpty()) {
                    EmptyState(
                        iconRes = R.drawable.ic_check_circle,
                        title = "All caught up — zero missed calls to return",
                        message = if (vm.hasCallLogPermission) {
                            "Unreturned missed and rejected calls from the last 7 days will show up here automatically."
                        } else {
                            "Allow Call Log permission to automatically surface missed calls waiting for a callback."
                        }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(pendingEntries, key = { it.normalizedNumber }) { entry ->
                            val contact = remember(entry.number, contacts) { vm.findContact(entry.number) }
                            val hasSavedName = !contact?.name.isNullOrBlank() ||
                                (entry.displayName.isNotBlank() && entry.displayName != entry.number)
                            val title = when {
                                !contact?.name.isNullOrBlank() -> contact!!.name
                                entry.displayName.isNotBlank() && entry.displayName != entry.number -> entry.displayName
                                else -> PhoneUtils.formatDisplayNumber(entry.number)
                            }
                            val subtitleParts = buildList {
                                if (hasSavedName) add(PhoneUtils.formatDisplayNumber(entry.number))
                                add(PhoneUtils.formatCallDate(entry.latestMissedAt))
                            }
                            ReturnCallCard(
                                title = title,
                                subtitle = subtitleParts.joinToString(" · "),
                                avatarName = contact?.name ?: entry.displayName,
                                number = entry.number,
                                contactId = contact?.contactId ?: -1L,
                                missedCount = entry.missedCount,
                                dueRemindAt = entry.reminder?.remindAt,
                                now = now,
                                onOpenContact = { onOpenContact(entry.number) },
                                onRemind15m = {
                                    scheduleReminder(
                                        entry.number,
                                        title,
                                        entry.missedCount,
                                        System.currentTimeMillis() + 15 * CallbackReminderLogic.MINUTE_MILLIS
                                    )
                                },
                                onRemind1h = {
                                    scheduleReminder(
                                        entry.number,
                                        title,
                                        entry.missedCount,
                                        System.currentTimeMillis() + CallbackReminderLogic.HOUR_MILLIS
                                    )
                                },
                                onRemindTonight = {
                                    val triggerAt = CallbackReminderLogic.nextTonightMillis(System.currentTimeMillis())
                                    scheduleReminder(entry.number, title, entry.missedCount, triggerAt)
                                },
                                onCall = {
                                    callAndComplete(entry.reminder?.id, entry.number, title, entry.missedCount)
                                },
                                onSms = {
                                    PhoneUtils.sendSms(
                                        context,
                                        entry.number,
                                        "Sorry I missed your call — I'll call you back soon."
                                    )
                                },
                                onDone = {
                                    markNumberOrReminderDone(
                                        entry.reminder?.id,
                                        entry.number,
                                        title,
                                        entry.missedCount
                                    )
                                }
                            )
                        }
                    }
                }
            }

            ReturnCallsFilter.SCHEDULED -> {
                if (scheduledReminders.isEmpty()) {
                    EmptyState(
                        iconRes = R.drawable.ic_alarm,
                        title = "No scheduled callbacks",
                        message = "Tap 15m, 1h, or Tonight on a missed call to get a reminder with Call, Snooze, and Done actions."
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(scheduledReminders, key = { it.id }) { reminder ->
                            val contact = remember(reminder.number, contacts) { vm.findContact(reminder.number) }
                            val hasSavedName = !contact?.name.isNullOrBlank() ||
                                (reminder.name.isNotBlank() && reminder.name != reminder.number)
                            val title = when {
                                !contact?.name.isNullOrBlank() -> contact!!.name
                                reminder.name.isNotBlank() && reminder.name != reminder.number -> reminder.name
                                else -> PhoneUtils.formatDisplayNumber(reminder.number)
                            }
                            val subtitle = if (hasSavedName) {
                                PhoneUtils.formatDisplayNumber(reminder.number)
                            } else {
                                "Scheduled callback"
                            }
                            ReturnCallCard(
                                title = title,
                                subtitle = subtitle,
                                avatarName = contact?.name ?: reminder.name,
                                number = reminder.number,
                                contactId = contact?.contactId ?: -1L,
                                missedCount = reminder.missedCount,
                                dueRemindAt = reminder.remindAt,
                                now = now,
                                onOpenContact = { onOpenContact(reminder.number) },
                                onRemind15m = {
                                    scheduleReminder(
                                        reminder.number,
                                        title,
                                        reminder.missedCount,
                                        System.currentTimeMillis() + 15 * CallbackReminderLogic.MINUTE_MILLIS
                                    )
                                },
                                onRemind1h = {
                                    scheduleReminder(
                                        reminder.number,
                                        title,
                                        reminder.missedCount,
                                        System.currentTimeMillis() + CallbackReminderLogic.HOUR_MILLIS
                                    )
                                },
                                onRemindTonight = {
                                    val triggerAt = CallbackReminderLogic.nextTonightMillis(System.currentTimeMillis())
                                    scheduleReminder(reminder.number, title, reminder.missedCount, triggerAt)
                                },
                                onCall = {
                                    callAndComplete(reminder.id, reminder.number, title, reminder.missedCount)
                                },
                                onSms = {
                                    PhoneUtils.sendSms(
                                        context,
                                        reminder.number,
                                        "Sorry I missed your call — I'll call you back soon."
                                    )
                                },
                                onDone = {
                                    markNumberOrReminderDone(reminder.id, reminder.number, title, reminder.missedCount)
                                }
                            )
                        }
                    }
                }
            }

            ReturnCallsFilter.DONE -> {
                if (doneReminders.isEmpty()) {
                    EmptyState(
                        iconRes = R.drawable.ic_check,
                        title = "No completed callbacks yet",
                        message = "Missed calls you return or mark done will be listed here."
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(doneReminders, key = { it.id }) { reminder ->
                            val contact = remember(reminder.number, contacts) { vm.findContact(reminder.number) }
                            val title = when {
                                !contact?.name.isNullOrBlank() -> contact!!.name
                                reminder.name.isNotBlank() && reminder.name != reminder.number -> reminder.name
                                else -> PhoneUtils.formatDisplayNumber(reminder.number)
                            }
                            DoneReminderCard(
                                title = title,
                                subtitle = "Done · ${PhoneUtils.formatCallDate(reminder.createdAt)}",
                                avatarName = contact?.name ?: reminder.name,
                                number = reminder.number,
                                contactId = contact?.contactId ?: -1L,
                                onOpenContact = { onOpenContact(reminder.number) },
                                onCall = { PhoneUtils.call(context, reminder.number) },
                                onSms = { PhoneUtils.sendSms(context, reminder.number) },
                                onDelete = { deleteReminder(reminder.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderCountPill(count: Int) {
    val scheme = MaterialTheme.colorScheme
    val tint = if (count > 0) MissedRed else OutgoingGreen
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(tint.copy(alpha = 0.14f))
            .border(1.dp, tint.copy(alpha = 0.30f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = "$count to return",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (count > 0) tint else scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ReturnCallCard(
    title: String,
    subtitle: String,
    avatarName: String,
    number: String,
    contactId: Long,
    missedCount: Int,
    dueRemindAt: Long?,
    now: Long,
    onOpenContact: () -> Unit,
    onRemind15m: () -> Unit,
    onRemind1h: () -> Unit,
    onRemindTonight: () -> Unit,
    onCall: () -> Unit,
    onSms: () -> Unit,
    onDone: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val uiStyle = LocalUiStyle.current
    val shape = RoundedCornerShape(uiStyle.cardCorner)
    val dueLabel = dueRemindAt?.let { CallbackReminderLogic.formatDueLabel(it, now) }.orEmpty()
    val isOverdue = dueRemindAt != null && dueRemindAt <= now

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .then(returnCardSurface(shape))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onOpenContact)
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ContactAvatar(
                name = avatarName,
                number = number,
                contactId = contactId,
                size = 44.dp,
                gradient = false
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (missedCount > 1) {
                        StatusBadge(
                            text = "${missedCount}×",
                            tint = MissedRed
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (dueLabel.isNotBlank()) {
                Spacer(Modifier.width(8.dp))
                StatusBadge(
                    text = dueLabel,
                    tint = if (isOverdue) MissedRed else scheme.primary
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            QuickActionChip(
                label = "15m",
                iconRes = R.drawable.ic_alarm,
                accent = scheme.primary,
                onClick = onRemind15m
            )
            QuickActionChip(
                label = "1h",
                iconRes = R.drawable.ic_schedule,
                accent = scheme.primary,
                onClick = onRemind1h
            )
            QuickActionChip(
                label = "Tonight",
                iconRes = R.drawable.ic_bell,
                accent = scheme.primary,
                onClick = onRemindTonight
            )
            QuickActionChip(
                label = "Call",
                iconRes = R.drawable.ic_call,
                accent = OutgoingGreen,
                filled = true,
                onClick = onCall
            )
            QuickActionChip(
                label = "SMS",
                iconRes = R.drawable.ic_chat,
                accent = scheme.onSurface,
                onClick = onSms
            )
            QuickActionChip(
                label = "Done",
                iconRes = R.drawable.ic_check,
                accent = scheme.onSurfaceVariant,
                onClick = onDone
            )
        }
    }
}

@Composable
private fun DoneReminderCard(
    title: String,
    subtitle: String,
    avatarName: String,
    number: String,
    contactId: Long,
    onOpenContact: () -> Unit,
    onCall: () -> Unit,
    onSms: () -> Unit,
    onDelete: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(LocalUiStyle.current.cardCorner)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .then(returnCardSurface(shape))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onOpenContact)
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ContactAvatar(
                name = avatarName,
                number = number,
                contactId = contactId,
                size = 40.dp,
                gradient = false
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusBadge(text = "Done", tint = OutgoingGreen)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            QuickActionChip(
                label = "Call",
                iconRes = R.drawable.ic_call,
                accent = OutgoingGreen,
                onClick = onCall
            )
            QuickActionChip(
                label = "SMS",
                iconRes = R.drawable.ic_chat,
                accent = scheme.onSurface,
                onClick = onSms
            )
            QuickActionChip(
                label = "Delete",
                iconRes = R.drawable.ic_delete,
                accent = MissedRed,
                onClick = onDelete
            )
        }
    }
}

@Composable
private fun returnCardSurface(shape: RoundedCornerShape): Modifier {
    val scheme = MaterialTheme.colorScheme
    val uiStyle = LocalUiStyle.current
    val isDark = scheme.surface.luminance() < 0.5f
    return if (uiStyle.isGlass && isDark) {
        Modifier
            .background(
                Brush.verticalGradient(
                    listOf(
                        scheme.surfaceContainerHigh.copy(alpha = 0.72f),
                        scheme.surfaceContainerLow.copy(alpha = 0.62f)
                    )
                ),
                shape
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.24f),
                        Color.White.copy(alpha = 0.06f)
                    )
                ),
                shape = shape
            )
    } else {
        Modifier
            .background(scheme.surfaceContainerLow, shape)
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.45f), shape)
    }
}

@Composable
private fun StatusBadge(text: String, tint: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(tint.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    @DrawableRes iconRes: Int,
    accent: Color,
    filled: Boolean = false,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(50)
    val bgColor = if (filled) accent.copy(alpha = 0.16f) else scheme.surfaceContainerHigh
    val borderColor = if (filled) accent.copy(alpha = 0.40f) else scheme.outlineVariant.copy(alpha = 0.45f)
    Row(
        modifier = Modifier
            .height(34.dp)
            .clip(shape)
            .background(bgColor)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (filled) accent else scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
