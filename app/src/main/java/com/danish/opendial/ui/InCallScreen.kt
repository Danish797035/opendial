package com.danish.opendial.ui

import android.app.Activity
import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.danish.opendial.R
import com.danish.opendial.call.InCallManager
import com.danish.opendial.data.BackgroundType
import com.danish.opendial.data.NotesRepository
import com.danish.opendial.data.PrefsStore
import com.danish.opendial.ui.components.CallBackgroundView
import com.danish.opendial.ui.components.ContactAvatar
import com.danish.opendial.ui.components.TextEntryDialog
import com.danish.opendial.ui.theme.CallGreen
import com.danish.opendial.ui.theme.CallRed
import com.danish.opendial.util.PhoneUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun InCallScreen() {
    val context = LocalContext.current
    val state by InCallManager.state.collectAsState()
    val background = remember { PrefsStore(context).getBackground() }
    val activity = context as? Activity
    val scope = rememberCoroutineScope()

    var showNoteDialog by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableStateOf(0L) }

    val activeSince = if (state?.isActive == true) state?.activeSinceMillis else null
    LaunchedEffect(activeSince) {
        if (activeSince == null) {
            elapsedSeconds = 0L
            return@LaunchedEffect
        }
        while (true) {
            elapsedSeconds = ((System.currentTimeMillis() - activeSince) / 1000L).coerceAtLeast(0L)
            delay(500L)
        }
    }

    LaunchedEffect(state == null) {
        if (state == null) {
            activity?.finish()
        }
    }

    val current = state ?: return

    Box(Modifier.fillMaxSize()) {
        CallBackgroundView(
            path = background.path,
            type = background.type,
            modifier = Modifier.fillMaxSize(),
            allowVideo = true
        )
        if (background.type == BackgroundType.NONE) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0x33000000), Color(0x00000000), Color(0x66000000))
                        )
                    )
            )
        } else {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(0x66000000))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(24.dp))
            ContactAvatar(
                name = current.displayName,
                number = current.number,
                contactId = -1,
                size = 96.dp
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = current.displayName ?: current.number,
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (current.displayName != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = current.number,
                    color = Color.White.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = callStatusText(current, elapsedSeconds),
                color = if (current.isRinging) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.9f),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.weight(1f))

            if (current.isRinging) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CallControlButton(
                        iconRes = R.drawable.ic_call_end,
                        label = "Decline",
                        background = CallRed,
                        onClick = { InCallManager.reject() }
                    )
                    CallControlButton(
                        iconRes = R.drawable.ic_call,
                        label = "Answer",
                        background = CallGreen,
                        onClick = { InCallManager.answer() }
                    )
                }
                Spacer(Modifier.height(28.dp))
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    CallControlButton(
                        iconRes = if (current.isMuted) R.drawable.ic_mic_off else R.drawable.ic_mic,
                        label = if (current.isMuted) "Unmute" else "Mute",
                        background = if (current.isMuted) Color.White else Color.White.copy(alpha = 0.18f),
                        iconTint = if (current.isMuted) Color(0xFF111111) else Color.White,
                        labelColor = Color.White,
                        onClick = { InCallManager.toggleMute() }
                    )
                    CallControlButton(
                        iconRes = R.drawable.ic_volume_up,
                        label = "Speaker",
                        background = if (current.isSpeaker) Color.White else Color.White.copy(alpha = 0.18f),
                        iconTint = if (current.isSpeaker) Color(0xFF111111) else Color.White,
                        labelColor = Color.White,
                        onClick = { InCallManager.toggleSpeaker() }
                    )
                    val canHold = current.isActive || current.isHeld
                    CallControlButton(
                        iconRes = R.drawable.ic_pause,
                        label = if (current.isHeld) "Resume" else "Hold",
                        background = if (current.isHeld) Color.White else Color.White.copy(alpha = 0.18f),
                        iconTint = if (current.isHeld) Color(0xFF111111) else Color.White,
                        labelColor = if (canHold) Color.White else Color.White.copy(alpha = 0.4f),
                        enabled = canHold,
                        onClick = { InCallManager.toggleHold() }
                    )
                    CallControlButton(
                        iconRes = R.drawable.ic_notes,
                        label = "Note",
                        background = Color.White.copy(alpha = 0.18f),
                        labelColor = Color.White,
                        onClick = { showNoteDialog = true }
                    )
                }
                Spacer(Modifier.height(24.dp))
                CallControlButton(
                    iconRes = R.drawable.ic_call_end,
                    label = "End call",
                    background = CallRed,
                    onClick = { InCallManager.hangup() }
                )
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    if (showNoteDialog) {
        TextEntryDialog(
            title = "Call note",
            label = "Write a note for this call",
            confirmLabel = "Save",
            onConfirm = { text ->
                val number = current.number.takeIf { it != "Unknown" }.orEmpty()
                val name = current.displayName.orEmpty()
                scope.launch {
                    withContext(Dispatchers.IO) {
                        NotesRepository.get(context).insert(number, name, text)
                    }
                    Toast.makeText(context, "Note saved", Toast.LENGTH_SHORT).show()
                }
                showNoteDialog = false
            },
            onDismiss = { showNoteDialog = false }
        )
    }
}

private fun callStatusText(state: InCallManager.CallUiState, elapsedSeconds: Long): String {
    val timer = if (elapsedSeconds > 0) " · ${PhoneUtils.formatDuration(elapsedSeconds)}" else ""
    return when {
        state.isRinging -> "Incoming call…"
        state.isDialing -> "Calling…"
        state.isHeld -> "On hold$timer"
        state.isActive -> "Ongoing call$timer"
        state.state == android.telecom.Call.STATE_DISCONNECTING -> "Ending call…"
        else -> "Call"
    }
}

@Composable
private fun CallControlButton(
    iconRes: Int,
    label: String,
    background: Color,
    onClick: () -> Unit,
    iconTint: Color = Color.White,
    labelColor: Color = Color.White,
    enabled: Boolean = true
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(76.dp)
    ) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(background)
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            color = labelColor,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}
