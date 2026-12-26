package com.danish.opendial.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.widget.Toast
import android.widget.VideoView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import com.danish.opendial.AfterCallActivity
import com.danish.opendial.R
import com.danish.opendial.call.InCallManager
import com.danish.opendial.data.BackgroundType
import com.danish.opendial.data.ContactsRepository
import com.danish.opendial.data.CustomizationStore
import com.danish.opendial.data.NotesRepository
import com.danish.opendial.data.ResolvedCall
import com.danish.opendial.ui.components.CallBackgroundView
import com.danish.opendial.ui.components.ContactAvatar
import com.danish.opendial.ui.components.TextEntryDialog
import com.danish.opendial.ui.theme.CallGreen
import com.danish.opendial.ui.theme.CallRed
import com.danish.opendial.util.AfterCallState
import com.danish.opendial.util.NoteReminders
import com.danish.opendial.util.PhoneUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun InCallScreen() {
    val context = LocalContext.current
    val state by InCallManager.state.collectAsState()
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val current = state

    val sawCall = remember { booleanArrayOf(false) }
    if (current != null) sawCall[0] = true

    if (current == null) {
        LaunchedEffect(Unit) {
            if (sawCall[0]) {
                val pending = AfterCallState.pending
                if (pending != null) {
                    val settings = try {
                        CustomizationStore(context).load().settings
                    } catch (_: Exception) {
                        null
                    }
                    if (settings?.afterCallSummary == true) {
                        try {
                            context.startActivity(
                                Intent(context, AfterCallActivity::class.java)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                            )
                        } catch (_: Exception) {
                        }
                    }
                }
            }
            activity?.finish()
        }
        return
    }

    val settings = remember(current.number) {
        try {
            CustomizationStore(context).load().settings
        } catch (_: Exception) {
            com.danish.opendial.data.AppCustomSettings()
        }
    }
    val resolved = remember(current.number) {
        try {
            CustomizationStore(context).resolveForCall(context, current.number)
        } catch (_: Exception) {
            ResolvedCall()
        }
    }
    val contact by androidx.compose.runtime.produceState<com.danish.opendial.data.ContactItem?>(
        initialValue = null,
        current.number
    ) {
        value = withContext(Dispatchers.IO) {
            try {
                ContactsRepository.findContactByNumber(context, current.number)
            } catch (_: Exception) {
                null
            }
        }
    }

    var elapsedSeconds by remember { mutableStateOf(0L) }
    val activeSince = if (current.isActive) current.activeSinceMillis else null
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

    // Call waiting sound / vibration preference.
    LaunchedEffect(current.callCount, current.isRinging) {
        if (!current.isRinging && current.callCount > 1) {
            when (settings.callWaitingSound) {
                "beep" -> {
                    try {
                        val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80)
                        tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 250)
                        delay(350)
                        tone.release()
                    } catch (_: Exception) {
                    }
                }
                "vibrate" -> vibrateOnce(context, 300L)
            }
        }
    }

    // Vibrate once when a call becomes active.
    var wasActive by remember { mutableStateOf(false) }
    LaunchedEffect(current.isActive) {
        if (current.isActive && !wasActive && settings.vibrateOnAnswer) {
            vibrateOnce(context, 60L)
        }
        wasActive = current.isActive
    }

    // Optional: close the full-screen call screen after answering.
    var wasRinging by remember { mutableStateOf(false) }
    LaunchedEffect(current.state, current.isRinging) {
        if (current.isRinging) {
            wasRinging = true
        } else if (wasRinging) {
            wasRinging = false
            if (current.isActive && !resolved.showFullScreenAfterAnswer) {
                activity?.finish()
            }
        }
    }

    var showNoteDialog by remember { mutableStateOf(false) }
    var showDtmf by remember { mutableStateOf(false) }
    var showAddCall by remember { mutableStateOf(false) }
    var addCallNumber by remember { mutableStateOf("") }
    var showRejectMessages by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        CallBackgroundView(
            path = resolved.backgroundPath,
            type = resolved.backgroundType,
            modifier = Modifier.fillMaxSize(),
            allowVideo = true,
            blurRadius = resolved.blurRadius,
            tintPercent = resolved.tintPercent,
            wallpaperId = if (resolved.backgroundType == BackgroundType.GRADIENT) resolved.backgroundPath else null
        )
        if (resolved.backgroundType == BackgroundType.NONE || resolved.backgroundType == BackgroundType.GRADIENT) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(Color(0x33000000), Color(0x00000000), Color(0x88000000))
                        )
                    )
            )
        }

        val videoRingtone = resolved.videoRingtonePath
        val showVideoRingtone = current.isRinging && !videoRingtone.isNullOrBlank() && File(videoRingtone).exists()
        if (showVideoRingtone && videoRingtone != null) {
            VideoRingtoneView(
                path = videoRingtone,
                modifier = Modifier.fillMaxSize()
            )
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(20.dp))
            ContactAvatar(
                name = current.displayName ?: contact?.name,
                number = current.number,
                contactId = contact?.contactId ?: -1L,
                size = if (current.isRinging) 96.dp else 84.dp
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = current.displayName ?: current.number,
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val hasName = current.displayName != null
            if (hasName) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = current.number,
                    color = Color.White.copy(alpha = 0.82f),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (resolved.statusEmoji.isNotBlank() || resolved.statusText.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                StatusChip(emoji = resolved.statusEmoji, text = resolved.statusText)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = callStatusText(current, elapsedSeconds),
                color = if (current.isRinging) Color(0xFFFFE082) else Color.White.copy(alpha = 0.92f),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            if (!current.isRinging && current.callCount > 1) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (current.isConference) "Conference · ${current.callCount} calls"
                    else "${current.callCount} calls${if (current.isHeld) " · on hold" else ""}",
                    color = Color.White.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(Modifier.weight(1f))

            if (current.isRinging) {
                IncomingCallControls(
                    style = resolved.answerStyle,
                    showRemindMe = resolved.showRemindMe,
                    speakerOn = current.isSpeaker,
                    onAnswer = { InCallManager.answer() },
                    onDecline = { InCallManager.reject() },
                    onToggleSpeaker = { InCallManager.toggleSpeaker() },
                    onRemindMe = {
                        val id = 10_000 + (kotlin.math.abs(current.number.hashCode()) % 50_000)
                        val name = current.displayName ?: current.number
                        NoteReminders.schedule(
                            context,
                            id.toLong(),
                            "Call back $name",
                            current.number,
                            System.currentTimeMillis() + 10 * 60 * 1000L
                        )
                        Toast.makeText(context, "Reminder set for 10 minutes from now", Toast.LENGTH_SHORT).show()
                    },
                    onRejectMessage = { showRejectMessages = true }
                )
                Spacer(Modifier.height(14.dp))
            } else {
                ActiveCallControls(
                    current = current,
                    resolved = resolved,
                    onMute = { InCallManager.toggleMute() },
                    onSpeaker = { InCallManager.toggleSpeaker() },
                    onHold = { InCallManager.toggleHold() },
                    onAddCall = {
                        addCallNumber = ""
                        showAddCall = true
                    },
                    onDtmf = { showDtmf = true },
                    onNote = { showNoteDialog = true },
                    onMerge = { InCallManager.mergeCalls() },
                    onSwap = { InCallManager.swapCalls() },
                    onEnd = { InCallManager.hangup() },
                    onEndAll = { InCallManager.hangupAll() }
                )
                Spacer(Modifier.height(14.dp))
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

    if (showDtmf) {
        DtmfDialog(
            onDismiss = { showDtmf = false }
        )
    }

    if (showAddCall) {
        AlertDialog(
            onDismissRequest = { showAddCall = false },
            title = { Text("Add call") },
            text = {
                OutlinedTextField(
                    value = addCallNumber,
                    onValueChange = { addCallNumber = it },
                    label = { Text("Phone number") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val number = addCallNumber.trim()
                        if (number.isNotEmpty()) {
                            InCallManager.dialNumber(context, number)
                        }
                        showAddCall = false
                    },
                    enabled = addCallNumber.trim().isNotEmpty()
                ) { Text("Call") }
            },
            dismissButton = {
                TextButton(onClick = { showAddCall = false }) { Text("Cancel") }
            }
        )
    }

    if (showRejectMessages) {
        RejectMessageDialog(
            onPick = { message ->
                InCallManager.rejectWithMessage(message)
                showRejectMessages = false
            },
            onDismiss = { showRejectMessages = false }
        )
    }
}

private fun vibrateOnce(context: Context, millis: Long) {
    try {
        val vibrator = context.getSystemService(Vibrator::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(millis, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(millis)
        }
    } catch (_: Exception) {
    }
}

@Composable
private fun VideoRingtoneView(path: String, modifier: Modifier = Modifier) {
    androidx.compose.runtime.key(path) {
        AndroidView(
            modifier = modifier,
            factory = { ctx ->
                VideoView(ctx).apply {
                    setVideoPath(path)
                    setOnPreparedListener { mp ->
                        mp.isLooping = true
                        mp.setVolume(0f, 0f)
                        mp.setVideoScalingMode(MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING)
                        start()
                    }
                    setOnErrorListener { _, _, _ -> true }
                }
            },
            onRelease = { view ->
                try {
                    view.stopPlayback()
                } catch (_: Exception) {
                }
            }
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

// ---- Incoming controls ---------------------------------------------------

@Composable
private fun IncomingCallControls(
    style: String,
    showRemindMe: Boolean,
    speakerOn: Boolean,
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onRemindMe: () -> Unit,
    onRejectMessage: () -> Unit
) {
    val swipeStyle = style == "swipe_up" || style == "glide" || style == "simple_you"
    if (swipeStyle) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SmallGlassButton(iconRes = R.drawable.ic_volume_up, label = if (speakerOn) "Speaker on" else "Speaker", onClick = onToggleSpeaker)
                SmallGlassButton(iconRes = R.drawable.ic_chat, label = "Message", onClick = onRejectMessage)
                if (showRemindMe) {
                    SmallGlassButton(iconRes = R.drawable.ic_bell, label = "Remind me", onClick = onRemindMe)
                }
            }
            Spacer(Modifier.height(14.dp))
            SwipeToAnswer(
                styleLabel = answerStyleLabel(style),
                onAnswer = onAnswer,
                onDecline = onDecline
            )
        }
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SmallGlassButton(iconRes = R.drawable.ic_volume_up, label = if (speakerOn) "Speaker on" else "Speaker", onClick = onToggleSpeaker)
        SmallGlassButton(iconRes = R.drawable.ic_chat, label = "Message", onClick = onRejectMessage)
        if (showRemindMe) {
            SmallGlassButton(iconRes = R.drawable.ic_bell, label = "Remind me", onClick = onRemindMe)
        }
    }
    Spacer(Modifier.height(18.dp))

    when (style) {
        "glow" -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CallCircleButton(
                    iconRes = R.drawable.ic_call_end,
                    label = "Decline",
                    background = CallRed,
                    size = 68.dp,
                    onClick = onDecline
                )
                GlowAnswerButton(onClick = onAnswer)
            }
        }
        "aura" -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AuraButton(iconRes = R.drawable.ic_call_end, label = "Decline", color = CallRed, onClick = onDecline)
                AuraButton(iconRes = R.drawable.ic_call, label = "Answer", color = CallGreen, onClick = onAnswer)
            }
        }
        "banner" -> {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BannerButton(iconRes = R.drawable.ic_call_end, label = "Decline", color = CallRed, onClick = onDecline)
                    BannerButton(iconRes = R.drawable.ic_call, label = "Answer", color = CallGreen, onClick = onAnswer)
                }
            }
        }
        "compact" -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CallCircleButton(
                    iconRes = R.drawable.ic_call_end,
                    label = "Decline",
                    background = CallRed,
                    size = 54.dp,
                    onClick = onDecline
                )
                CallCircleButton(
                    iconRes = R.drawable.ic_call,
                    label = "Answer",
                    background = CallGreen,
                    size = 54.dp,
                    onClick = onAnswer
                )
            }
        }
        else -> {
            val isGoogle = style == "google"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CallCircleButton(
                    iconRes = R.drawable.ic_call_end,
                    label = "Decline",
                    background = CallRed,
                    size = if (style == "fullscreen" || isGoogle) 72.dp else 68.dp,
                    onClick = onDecline
                )
                CallCircleButton(
                    iconRes = R.drawable.ic_call,
                    label = "Answer",
                    background = CallGreen,
                    size = if (style == "fullscreen" || isGoogle) 72.dp else 68.dp,
                    iconResRotate = if (style == "material" || isGoogle) 0f else 0f,
                    onClick = onAnswer
                )
            }
        }
    }
}

@Composable
private fun SwipeToAnswer(
    styleLabel: String,
    onAnswer: () -> Unit,
    onDecline: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val offsetY = remember { Animatable(0f) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(250.dp)
            .pointerInput(Unit) {
                val threshold = 150.dp.toPx()
                detectVerticalDragGestures(
                    onDragEnd = {
                        scope.launch {
                            when {
                                offsetY.value <= -threshold -> {
                                    offsetY.animateTo(-threshold * 1.2f, tween(120))
                                    onAnswer()
                                }
                                offsetY.value >= threshold -> {
                                    offsetY.animateTo(threshold * 1.2f, tween(120))
                                    onDecline()
                                }
                                else -> offsetY.animateTo(0f)
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch { offsetY.animateTo(0f) }
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            offsetY.snapTo((offsetY.value + dragAmount).coerceIn(-threshold * 1.4f, threshold * 1.4f))
                        }
                    }
                )
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painterResource(R.drawable.ic_expand_more),
            contentDescription = null,
            tint = CallGreen.copy(alpha = 0.9f),
            modifier = Modifier
                .size(28.dp)
                .rotate(180f)
        )
        Text("Swipe up to answer", color = CallGreen, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .size(68.dp)
                .graphicsLayer { translationY = offsetY.value }
                .clip(CircleShape)
                .background(CallGreen),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(R.drawable.ic_call), contentDescription = "Answer", tint = Color.White, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text("Swipe down to decline", color = CallRed.copy(alpha = 0.95f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        Icon(
            painterResource(R.drawable.ic_expand_more),
            contentDescription = null,
            tint = CallRed.copy(alpha = 0.9f),
            modifier = Modifier.size(28.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(styleLabel, color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.labelSmall)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = onDecline) {
                Text("Decline", color = CallRed, fontWeight = FontWeight.SemiBold)
            }
            TextButton(onClick = onAnswer) {
                Text("Answer", color = CallGreen, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun GlowAnswerButton(onClick: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "glow")
    val scale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(animation = tween(1100), repeatMode = RepeatMode.Restart),
        label = "glowScale"
    )
    val alpha by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(animation = tween(1100), repeatMode = RepeatMode.Restart),
        label = "glowAlpha"
    )
    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(68.dp)
                .scale(scale)
                .background(CallGreen.copy(alpha = alpha), CircleShape)
        )
        CallCircleButton(
            iconRes = R.drawable.ic_call,
            label = "Answer",
            background = CallGreen,
            size = 68.dp,
            onClick = onClick
        )
    }
}

@Composable
private fun AuraButton(iconRes: Int, label: String, color: Color, onClick: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "aura")
    val alpha by transition.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(animation = tween(1400), repeatMode = RepeatMode.Reverse),
        label = "auraAlpha"
    )
    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(92.dp)
                .background(color.copy(alpha = alpha * 0.35f), CircleShape)
        )
        CallCircleButton(iconRes = iconRes, label = label, background = color, size = 66.dp, onClick = onClick)
    }
}

@Composable
private fun BannerButton(iconRes: Int, label: String, color: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.14f))
        ) {
            Icon(painterResource(iconRes), contentDescription = label, tint = color, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(label, color = color, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SmallGlassButton(iconRes: Int, label: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(88.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(iconRes), contentDescription = label, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(5.dp))
        Text(label, color = Color.White, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 1)
    }
}

@Composable
private fun CallCircleButton(
    iconRes: Int,
    label: String,
    background: Color,
    size: Dp = 64.dp,
    iconResRotate: Float = 0f,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(88.dp)) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(background)
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier
                    .size(size * 0.42f)
                    .rotate(iconResRotate)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

// ---- Active call controls ------------------------------------------------

@Composable
private fun ActiveCallControls(
    current: InCallManager.CallUiState,
    resolved: ResolvedCall,
    onMute: () -> Unit,
    onSpeaker: () -> Unit,
    onHold: () -> Unit,
    onAddCall: () -> Unit,
    onDtmf: () -> Unit,
    onNote: () -> Unit,
    onMerge: () -> Unit,
    onSwap: () -> Unit,
    onEnd: () -> Unit,
    onEndAll: () -> Unit
) {
    val canHold = current.isActive || current.isHeld
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            CallControlButton(
                iconRes = if (current.isMuted) R.drawable.ic_mic_off else R.drawable.ic_mic,
                label = if (current.isMuted) "Unmute" else "Mute",
                active = current.isMuted,
                onClick = onMute
            )
            CallControlButton(
                iconRes = R.drawable.ic_volume_up,
                label = "Speaker",
                active = current.isSpeaker,
                onClick = onSpeaker
            )
            CallControlButton(
                iconRes = R.drawable.ic_pause,
                label = if (current.isHeld) "Resume" else "Hold",
                active = current.isHeld,
                enabled = canHold,
                onClick = onHold
            )
            CallControlButton(
                iconRes = R.drawable.ic_add_call,
                label = "Add call",
                enabled = current.canAddCall,
                onClick = onAddCall
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            CallControlButton(
                iconRes = R.drawable.ic_dialpad,
                label = "Keypad",
                onClick = onDtmf
            )
            if (resolved.showAddNotes) {
                CallControlButton(
                    iconRes = R.drawable.ic_notes,
                    label = "Note",
                    onClick = onNote
                )
            }
            if (current.callCount > 1) {
                CallControlButton(
                    iconRes = R.drawable.ic_swap_calls,
                    label = "Swap",
                    enabled = !current.isConference,
                    onClick = onSwap
                )
            }
            if (current.canMerge) {
                CallControlButton(
                    iconRes = R.drawable.ic_call_merge,
                    label = "Merge",
                    onClick = onMerge
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        CallCircleButton(
            iconRes = R.drawable.ic_call_end,
            label = "End call",
            background = CallRed,
            size = 68.dp,
            onClick = onEnd
        )
        if (current.callCount > 1) {
            Spacer(Modifier.height(6.dp))
            TextButton(onClick = onEndAll) {
                Text("End all calls", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun CallControlButton(
    iconRes: Int,
    label: String,
    active: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(78.dp)
    ) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(
                    when {
                        active -> Color.White
                        else -> Color.White.copy(alpha = 0.18f)
                    }
                )
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = label,
                tint = when {
                    !enabled -> Color.White.copy(alpha = 0.35f)
                    active -> Color(0xFF111111)
                    else -> Color.White
                },
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            color = if (enabled) Color.White else Color.White.copy(alpha = 0.4f),
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

// ---- In-call dialogs -----------------------------------------------------

@Composable
private fun DtmfDialog(onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var digits by remember { mutableStateOf("") }
    val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "*", "0", "#")
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF1E1E1E),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = digits.ifEmpty { "Keypad" },
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(painterResource(R.drawable.ic_close), contentDescription = "Close keypad", tint = Color.White)
                    }
                }
                Spacer(Modifier.height(6.dp))
                keys.chunked(3).forEach { rowKeys ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowKeys.forEach { key ->
                            val ch = key[0]
                            Box(
                                modifier = Modifier
                                    .size(66.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .clickable {
                                        digits = (digits + key).takeLast(24)
                                        InCallManager.playDtmf(ch)
                                        scope.launch {
                                            delay(150)
                                            InCallManager.stopDtmf()
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(key, color = Color.White, style = MaterialTheme.typography.headlineSmall)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun RejectMessageDialog(onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val messages = listOf(
        "Can't talk now. Call me later.",
        "I'm busy right now.",
        "On my way.",
        "Please call me back.",
        "I'll call you later."
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Decline with message") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                messages.forEach { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onPick(message) }
                            .padding(vertical = 10.dp, horizontal = 6.dp)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Sent as a quick reply through your messaging app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
