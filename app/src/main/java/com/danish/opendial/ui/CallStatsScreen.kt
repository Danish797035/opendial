package com.danish.opendial.ui

import android.provider.CallLog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.util.Calendar
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danish.opendial.DialerViewModel
import com.danish.opendial.R
import com.danish.opendial.ui.components.ContactAvatar
import com.danish.opendial.ui.components.EmptyState
import com.danish.opendial.ui.components.TopBar
import com.danish.opendial.ui.theme.LocalUiStyle
import com.danish.opendial.util.CallStats

private fun startOfCalendarDaysAgo(nowMillis: Long, daysAgo: Int): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = nowMillis
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    if (daysAgo != 0) cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
    return cal.timeInMillis
}

/**
 * 100% offline Call Stats dashboard showing talk time, direction breakdown,
 * answered rate, 24-hour activity chart, peak hour, and Top 5 callers.
 */
@Composable
fun CallStatsScreen(
    vm: DialerViewModel,
    onBack: () -> Unit,
    onOpenContact: (String) -> Unit
) {
    val callLog by vm.callLog.collectAsState()
    var range by remember { mutableStateOf("7d") }
    val lifecycleOwner = LocalLifecycleOwner.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                now = System.currentTimeMillis()
                delay(60_000L)
            }
        }
    }
    val since = remember(range, now) {
        when (range) {
            "1d" -> CallStats.startOfTodayMillis(now)
            "7d" -> startOfCalendarDaysAgo(now, 6)
            "30d" -> startOfCalendarDaysAgo(now, 29)
            else -> 0L
        }
    }
    val stats = remember(callLog, since) { CallStats.detailed(callLog, since, topLimit = 5) }
    val scheme = MaterialTheme.colorScheme
    val uiStyle = LocalUiStyle.current
    val cardShape = RoundedCornerShape(uiStyle.cardCorner)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
    ) {
        TopBar(title = "Call Analytics", onBack = onBack)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(scheme.surfaceContainerHigh)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("1d" to "Today", "7d" to "7 days", "30d" to "30 days", "all" to "All").forEach { (id, label) ->
                val selected = range == id
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) scheme.primaryContainer else Color.Transparent)
                        .clickable { range = id }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (stats.snapshot.totalCalls == 0) {
            EmptyState(
                iconRes = R.drawable.ic_history,
                title = "No calls in this period",
                message = "Switch the range above or place a call to view your offline calling stats."
            )
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "overview") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        title = "Talk time",
                        value = CallStats.formatCompactDuration(stats.snapshot.totalDurationSec),
                        subtitle = "${stats.snapshot.totalCalls} total calls",
                        accent = scheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        title = "Answered",
                        value = "${stats.answeredPercent}%",
                        subtitle = stats.peakHour?.let { "Peak ${CallStats.formatHourLabel(it)}" } ?: "—",
                        accent = callTypeColor(CallLog.Calls.INCOMING_TYPE),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item(key = "breakdown") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniCountTile(
                        label = "Incoming",
                        count = stats.snapshot.incoming,
                        color = callTypeColor(CallLog.Calls.INCOMING_TYPE),
                        modifier = Modifier.weight(1f)
                    )
                    MiniCountTile(
                        label = "Outgoing",
                        count = stats.snapshot.outgoing,
                        color = callTypeColor(CallLog.Calls.OUTGOING_TYPE),
                        modifier = Modifier.weight(1f)
                    )
                    MiniCountTile(
                        label = "Missed",
                        count = stats.snapshot.missed,
                        color = callTypeColor(CallLog.Calls.MISSED_TYPE),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item(key = "chart") {
                val maxHour = (stats.hourlyCounts.maxOrNull() ?: 1).coerceAtLeast(1)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(scheme.surfaceContainerLow)
                        .border(1.dp, scheme.outlineVariant.copy(alpha = 0.45f), cardShape)
                        .padding(14.dp)
                ) {
                    Text(
                        "Activity by hour",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(78.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        stats.hourlyCounts.forEachIndexed { hour, count ->
                            val frac = (count.toFloat() / maxHour.toFloat()).coerceIn(0.06f, 1f)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height((72f * if (count == 0) 0.05f else frac).dp)
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(
                                        when {
                                            hour == stats.peakHour && count > 0 -> scheme.primary
                                            count > 0 -> scheme.primary.copy(alpha = 0.45f)
                                            else -> scheme.outlineVariant.copy(alpha = 0.35f)
                                        }
                                    )
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf("12a", "6a", "12p", "6p", "11p").forEach { tick ->
                            Text(tick, fontSize = 10.sp, color = scheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item(key = "top_header") {
                Text(
                    "Top callers",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.primary,
                    modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                )
            }
            items(stats.topCallers, key = { it.number }) { caller ->
                val contact = vm.findContact(caller.number)
                val name = contact?.name ?: caller.label
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(scheme.surfaceContainerLow)
                        .border(1.dp, scheme.outlineVariant.copy(alpha = 0.45f), cardShape)
                        .clickable { onOpenContact(caller.number) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ContactAvatar(
                        name = contact?.name ?: caller.label,
                        number = caller.number,
                        contactId = contact?.contactId ?: -1L,
                        size = 42.dp,
                        gradient = false
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${caller.calls} call${if (caller.calls == 1) "" else "s"} · ${CallStats.formatCompactDuration(caller.totalDurationSec)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        painterResource(R.drawable.ic_chevron_right),
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(LocalUiStyle.current.cardCorner)
    Column(
        modifier = modifier
            .clip(shape)
            .background(scheme.surfaceContainerLow)
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.45f), shape)
            .padding(14.dp)
    ) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        Text(value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(2.dp))
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun MiniCountTile(
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(color.copy(alpha = 0.12f))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(count.toString(), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
