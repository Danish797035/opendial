package com.danish.opendial.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danish.opendial.DialerViewModel
import com.danish.opendial.R
import com.danish.opendial.ui.components.SetupCard
import com.danish.opendial.ui.theme.CallGreen
import com.danish.opendial.util.PhoneUtils

private data class DialKey(val digit: String, val letters: String)

private val DialKeys = listOf(
    DialKey("1", ""), DialKey("2", "ABC"), DialKey("3", "DEF"),
    DialKey("4", "GHI"), DialKey("5", "JKL"), DialKey("6", "MNO"),
    DialKey("7", "PQRS"), DialKey("8", "TUV"), DialKey("9", "WXYZ"),
    DialKey("*", ""), DialKey("0", "+"), DialKey("#", "")
)

@Composable
fun KeypadScreen(
    vm: DialerViewModel,
    onRequestDefaultDialer: () -> Unit,
    onRequestPermissions: () -> Unit
) {
    val context = LocalContext.current
    val draft = vm.dialDraft
    val speedDial = vm.speedDial
    val matchedName = remember(draft, vm.contacts) {
        if (draft.length >= 3) {
            val normalized = PhoneUtils.normalize(draft)
            if (normalized.isEmpty()) null
            else vm.contacts.firstOrNull { it.normalized == normalized }?.name
        } else null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SetupCard(
            vm = vm,
            onRequestDefaultDialer = onRequestDefaultDialer,
            onRequestPermissions = onRequestPermissions,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(Modifier.width(48.dp))
            Text(
                text = draft.ifEmpty { "Enter number" },
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Medium,
                color = if (draft.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (draft.isNotEmpty()) {
                IconButton(onClick = { vm.dialDraft = draft.dropLast(1) }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_backspace),
                        contentDescription = "Backspace",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Spacer(Modifier.size(48.dp))
            }
        }

        if (matchedName != null) {
            Text(
                text = matchedName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        } else if (draft.isEmpty() && speedDial.isNotEmpty()) {
            Text(
                text = "Long-press 2–9 for speed dial",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DialKeys.chunked(3).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    row.forEach { key ->
                        DialKeyButton(
                            key = key,
                            hasSpeedDial = key.digit.toIntOrNull()?.let { speedDial.containsKey(it) } == true,
                            onClick = {
                                if (vm.dialDraft.length < 32) vm.dialDraft += key.digit
                            },
                            onLongClick = {
                                if (key.digit == "0") {
                                    if (!vm.dialDraft.startsWith("+")) vm.dialDraft = "+" + vm.dialDraft
                                } else {
                                    val fav = key.digit.toIntOrNull()?.let { speedDial[it] }
                                    if (fav != null) PhoneUtils.call(context, fav.number)
                                }
                            }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        val canCall = draft.isNotBlank()
        IconButton(
            onClick = { PhoneUtils.call(context, draft) },
            enabled = canCall,
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(if (canCall) CallGreen else MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_call),
                contentDescription = "Call",
                tint = if (canCall) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(30.dp)
            )
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun DialKeyButton(
    key: DialKey,
    hasSpeedDial: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(68.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .pointerInput(key.digit, hasSpeedDial) {
                detectTapGestures(
                    onTap = { onClick() },
                    onLongPress = { onLongClick() }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = key.digit,
                fontSize = 26.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (key.letters.isNotEmpty()) {
                Text(
                    text = key.letters,
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (hasSpeedDial) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(11.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}
