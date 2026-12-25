package com.danish.opendial.ui

import android.provider.CallLog
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.danish.opendial.DialerViewModel
import com.danish.opendial.R
import com.danish.opendial.data.CallLogItem
import com.danish.opendial.ui.components.ContactAvatar
import com.danish.opendial.ui.components.EmptyState
import com.danish.opendial.ui.components.PermissionPrompt
import com.danish.opendial.ui.theme.CallGreen
import com.danish.opendial.util.PhoneUtils

private data class CallTypeInfo(
    val label: String,
    val color: Color,
    @DrawableRes val iconRes: Int
)

@Composable
fun RecentsScreen(
    vm: DialerViewModel,
    onRequestPermissions: () -> Unit
) {
    if (!vm.hasCallLogPermission) {
        PermissionPrompt(
            iconRes = R.drawable.ic_history,
            title = "Call log access needed",
            message = "OpenDial shows your recent calls using Android's call log. The data stays on your device.",
            buttonText = "Allow permissions",
            onButtonClick = onRequestPermissions
        )
        return
    }

    if (vm.callLog.isEmpty()) {
        EmptyState(
            iconRes = R.drawable.ic_history,
            title = "No recent calls",
            message = "Your incoming, outgoing and missed calls will appear here.",
            actionLabel = "Refresh",
            onAction = { vm.reloadCallLog() }
        )
        return
    }

    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${vm.callLog.size} recent calls",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { vm.reloadCallLog() }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_refresh),
                        contentDescription = "Refresh",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        items(vm.callLog, key = { it.id }) { item ->
            CallLogRow(
                item = item,
                onCall = { if (item.number.isNotBlank()) PhoneUtils.call(context, item.number) }
            )
        }
    }
}

@Composable
private fun CallLogRow(item: CallLogItem, onCall: () -> Unit) {
    val typeInfo = callTypeInfo(item.type)
    val title = item.cachedName?.takeIf { it.isNotBlank() }
        ?: item.number.ifBlank { "Unknown" }
    val durationSuffix = if (item.durationSec > 0) " · ${PhoneUtils.formatDuration(item.durationSec)}" else ""

    Card(
        onClick = onCall,
        enabled = item.number.isNotBlank(),
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ContactAvatar(
                name = item.cachedName,
                number = item.number,
                contactId = -1,
                size = 44.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!item.cachedName.isNullOrBlank() && item.number.isNotBlank()) {
                    Text(
                        text = item.number,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(typeInfo.iconRes),
                        contentDescription = null,
                        tint = typeInfo.color,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${typeInfo.label} · ${PhoneUtils.formatCallDate(item.date)}$durationSuffix",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (item.type == CallLog.Calls.MISSED_TYPE) typeInfo.color
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onCall, enabled = item.number.isNotBlank()) {
                Icon(
                    painter = painterResource(R.drawable.ic_call),
                    contentDescription = "Call back",
                    tint = CallGreen
                )
            }
        }
    }
}

@Composable
private fun callTypeInfo(type: Int): CallTypeInfo {
    val error = MaterialTheme.colorScheme.error
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val neutral = MaterialTheme.colorScheme.onSurfaceVariant
    return when (type) {
        CallLog.Calls.MISSED_TYPE -> CallTypeInfo("Missed", error, R.drawable.ic_call_end)
        CallLog.Calls.INCOMING_TYPE -> CallTypeInfo("Incoming", primary, R.drawable.ic_call)
        CallLog.Calls.OUTGOING_TYPE -> CallTypeInfo("Outgoing", tertiary, R.drawable.ic_call)
        CallLog.Calls.REJECTED_TYPE -> CallTypeInfo("Rejected", error, R.drawable.ic_call_end)
        CallLog.Calls.BLOCKED_TYPE -> CallTypeInfo("Blocked", error, R.drawable.ic_call_end)
        CallLog.Calls.VOICEMAIL_TYPE -> CallTypeInfo("Voicemail", neutral, R.drawable.ic_call)
        CallLog.Calls.ANSWERED_EXTERNALLY_TYPE -> CallTypeInfo("Answered elsewhere", neutral, R.drawable.ic_call)
        else -> CallTypeInfo("Call", neutral, R.drawable.ic_call)
    }
}
