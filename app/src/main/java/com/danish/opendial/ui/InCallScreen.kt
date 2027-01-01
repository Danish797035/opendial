package com.danish.opendial.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.ToneGenerator
import android.os.Build
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.WindowManager
import android.widget.Toast
import android.widget.VideoView
import androidx.annotation.DrawableRes
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.danish.opendial.R
import com.danish.opendial.call.CallRecorder
import com.danish.opendial.call.InCallManager
import com.danish.opendial.data.AppCustomSettings
import com.danish.opendial.data.BackgroundType
import com.danish.opendial.data.ContactsRepository
import com.danish.opendial.data.CustomizationStore
import com.danish.opendial.data.NotesRepository
import com.danish.opendial.data.PrefsStore
import com.danish.opendial.data.ResolvedCall
import com.danish.opendial.ui.components.CallBackgroundView
import com.danish.opendial.ui.components.ContactAvatar
import com.danish.opendial.ui.components.TextEntryDialog
import com.danish.opendial.ui.theme.CallGreen
import com.danish.opendial.ui.theme.CallRed
import com.danish.opendial.ui.theme.PickupAnswerDeep
import com.danish.opendial.ui.theme.PickupAnswerGreen
import com.danish.opendial.ui.theme.PickupAnswerLight
import com.danish.opendial.ui.theme.PickupDeclineDeep
import com.danish.opendial.ui.theme.PickupDeclineLight
import com.danish.opendial.ui.theme.PickupDeclineRed
import com.danish.opendial.util.NoteReminders
import com.danish.opendial.util.PhoneUtils
import com.danish.opendial.util.SimUtils
import com.danish.opendial.util.SystemState
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun InCallScreen() {
    val context = LocalContext.current
    val state by InCallManager.state.collectAsState()
    val pending by InCallManager.pending.collectAsState()
    val lastEnded by InCallManager.lastEnded.collectAsState()
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val isPending = state == null && pending != null
    // While Telecom is still setting up an outgoing call placed from OpenDial, show a
    // lightweight "Calling…" version of the call page so the user never lands on just a
    // notification. Once InCallService reports the call, the real state takes over.
    val pendingState = pending?.takeIf { state == null }?.let { p ->
        InCallManager.CallUiState(
            number = p.number,
            displayName = null,
            state = android.telecom.Call.STATE_DIALING,
            direction = android.telecom.Call.Details.DIRECTION_OUTGOING,
            isMuted = false,
            isSpeaker = false,
            activeSinceMillis = null
        )
    }
    val current = state ?: pendingState

    // Keep the screen awake only while a call is ringing, dialing, or active (not on summary).
    val shouldKeepScreenOn = current != null && (current.isRinging || current.isActive || current.isDialing)
    DisposableEffect(activity, shouldKeepScreenOn) {
        val window = activity?.window
        if (shouldKeepScreenOn && window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (shouldKeepScreenOn && window != null) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    if (current == null) {
        // The call is over. By default close the call page immediately and return to the
        // dialer/home (v2.1.18 behaviour). Beta: when the optional call-ended summary is
        // enabled in After Call Options (off by default), show a small summary card first.
        var summaryDismissed by remember { mutableStateOf(false) }
        val summaryEnabled = remember {
            try {
                CustomizationStore(context).load().settings.callEndedSummary
            } catch (_: Exception) {
                false
            }
        }
        val ended = lastEnded
        if (summaryEnabled && ended != null && !summaryDismissed) {
            CallEndedSummaryScreen(
                summary = ended,
                onDone = {
                    summaryDismissed = true
                    InCallManager.clearLastEnded()
                    activity?.finish()
                },
                onCallBack = {
                    // Keep InCallActivity open while PhoneUtils.call displays the dual-SIM picker dialog.
                    val willShowSimPicker = try {
                        PrefsStore(context).getUiPrefs().callbackSimCheck &&
                            SystemState.isDefaultDialer(context) &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) ==
                            PackageManager.PERMISSION_GRANTED &&
                            SimUtils.listSimAccounts(context).size >= 2
                    } catch (_: Exception) {
                        false
                    }
                    if (!willShowSimPicker) {
                        summaryDismissed = true
                        InCallManager.clearLastEnded()
                    }
                    PhoneUtils.call(context, ended.number)
                    if (!willShowSimPicker && InCallManager.pending.value == null) {
                        activity?.finish()
                    }
                },
                onSaveNumber = { PhoneUtils.addToContacts(context, ended.number) }
            )
            return
        }
        LaunchedEffect(Unit) {
            activity?.finish()
        }
        return
    }

    // Safety net: if Telecom never reports the pending outgoing call (no SIM, rejected by
    // the network, etc.) close the placeholder call page instead of leaving it stuck.
    val pendingStartedAt = pending?.startedAt
    LaunchedEffect(isPending, pendingStartedAt) {
        if (!isPending) return@LaunchedEffect
        delay(8_000L)
        if (InCallManager.state.value == null &&
            InCallManager.pending.value?.startedAt == pendingStartedAt
        ) {
            InCallManager.clearPending()
            Toast.makeText(context, "Could not place call. Check SIM or network.", Toast.LENGTH_LONG).show()
            activity?.finish()
        }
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
    val videoRingtone = resolved.videoRingtonePath
    val videoRingtoneExists = remember(current.number, videoRingtone) {
        !videoRingtone.isNullOrBlank() && try {
            File(videoRingtone).exists()
        } catch (_: Exception) {
            false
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

    val recording by CallRecorder.state.collectAsState()

    fun startRecording() {
        if (InCallManager.state.value == null) return
        val label = current.displayName ?: contact?.name ?: current.number
        if (CallRecorder.start(context, label, callKey = InCallManager.activeCallKey())) {
            Toast.makeText(context, "Recording started", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(
                context,
                "Could not start recording. The microphone may be busy or blocked on this device.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val recordPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (InCallManager.state.value == null) return@rememberLauncherForActivityResult
            val label = current.displayName ?: contact?.name ?: current.number
            if (CallRecorder.start(context, label, callKey = InCallManager.activeCallKey())) {
                Toast.makeText(
                    context,
                    "Recording started — keep Speaker on for the best chance of capturing both sides",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                Toast.makeText(
                    context,
                    "Could not start recording. The microphone may be busy or blocked on this device.",
                    Toast.LENGTH_LONG
                ).show()
            }
        } else {
            Toast.makeText(context, "Microphone permission is needed to record calls", Toast.LENGTH_LONG).show()
        }
    }

    val toggleRecording: () -> Unit = {
        if (CallRecorder.state.value.isRecording) {
            val saved = CallRecorder.stop()
            Toast.makeText(
                context,
                if (saved != null) "Recording saved to Recordings" else "Recording could not be saved",
                Toast.LENGTH_SHORT
            ).show()
        } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            startRecording()
        } else {
            recordPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val uiPrefs = remember { PrefsStore(context).getUiPrefs() }
    val contactImage by androidx.compose.runtime.produceState<ImageBitmap?>(
        initialValue = null,
        contact?.contactId,
        uiPrefs.contactImageBackground,
        resolved.backgroundType
    ) {
        val c = contact
        value = if (uiPrefs.contactImageBackground && resolved.backgroundType == BackgroundType.NONE && c != null && c.contactId > 0) {
            withContext(Dispatchers.IO) {
                try {
                    ContactsRepository.loadAvatar(context, c.contactId)
                } catch (_: Exception) {
                    null
                }
            }
        } else {
            null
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
                    var tone: ToneGenerator? = null
                    try {
                        tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80)
                        tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 250)
                        delay(350)
                    } catch (_: Exception) {
                    } finally {
                        try {
                            tone?.release()
                        } catch (_: Exception) {
                        }
                    }
                }
                "vibrate" -> vibrateOnce(context, 300L)
            }
        }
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

    // Flip to silence: face-down gesture while ringing.
    var silencedFeedback by remember { mutableStateOf(false) }
    LaunchedEffect(current.number, current.isRinging) {
        silencedFeedback = false
    }
    DisposableEffect(uiPrefs.flipToSilence, current.isRinging) {
        val sensorManager = if (uiPrefs.flipToSilence && current.isRinging) {
            context.getSystemService(SensorManager::class.java)
        } else {
            null
        }
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        var silenced = false
        val listener: SensorEventListener? = if (sensorManager != null && sensor != null) {
            object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    if (silenced) return
                    val z = event.values.getOrNull(2) ?: return
                    if (z < -8.5f) {
                        silenced = true
                        silenceIncomingCall(context)
                        silencedFeedback = true
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
        } else {
            null
        }
        if (sensorManager != null && sensor != null && listener != null) {
            try {
                sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            } catch (_: Exception) {
            }
        }
        onDispose {
            if (sensorManager != null && listener != null) {
                try {
                    sensorManager.unregisterListener(listener)
                } catch (_: Exception) {
                }
            }
        }
    }

    // Proximity screen-off during earpiece calls unless disabled in Settings.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, current.isActive, current.isSpeaker, current.isBluetooth, uiPrefs.disableProximity) {
        val pm = if (current.isActive && !current.isSpeaker && !current.isBluetooth && !uiPrefs.disableProximity) {
            context.getSystemService(PowerManager::class.java)
        } else {
            null
        }
        var lock: PowerManager.WakeLock? = null
        fun acquireLock() {
            if (pm == null || lock?.isHeld == true) return
            try {
                @Suppress("DEPRECATION")
                lock = pm.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "OpenDial:proximity")
                lock?.acquire()
            } catch (_: Exception) {
                lock = null
            }
        }
        fun releaseLock() {
            try {
                if (lock?.isHeld == true) lock?.release()
            } catch (_: Exception) {
            } finally {
                lock = null
            }
        }
        if (pm != null && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            acquireLock()
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> acquireLock()
                Lifecycle.Event.ON_STOP -> releaseLock()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            releaseLock()
        }
    }

    var showNoteDialog by remember { mutableStateOf(false) }
    var showDtmf by remember { mutableStateOf(false) }
    var dtmfDigits by remember { mutableStateOf("") }
    var showMoreControls by remember { mutableStateOf(false) }
    var showAddCall by remember { mutableStateOf(false) }
    var addCallNumber by remember { mutableStateOf("") }
    var showRejectMessages by remember { mutableStateOf(false) }

    BackHandler(enabled = showDtmf) { showDtmf = false }
    // Back on the Calling… placeholder cancels the pending outgoing call and closes the page.
    BackHandler(enabled = isPending && !showDtmf) {
        InCallManager.cancelPendingOutgoing(context)
        activity?.finish()
    }

    val remindMeAction: () -> Unit = {
        val id = 10_000 + ((current.number.hashCode() and 0x7FFF_FFFF) % 50_000)
        val name = current.displayName ?: current.number
        NoteReminders.schedule(
            context,
            id.toLong(),
            "Call back $name",
            current.number,
            System.currentTimeMillis() + 10 * 60 * 1000L
        )
        Toast.makeText(context, "Reminder set for 10 minutes from now", Toast.LENGTH_SHORT).show()
    }
    // Beta v2.1.30-beta.7: clean-room OEM pickup screens replace the whole ringing page
    // when a style is matched with "Match answering style"; an explicit gesture override
    // keeps the generic gesture/button layout below.
    val oemRingingStyle = if (
        current.isRinging &&
        resolved.answerGesture == com.danish.opendial.util.AnswerGestureResolve.STYLE_PICK_GESTURE &&
        resolved.answerStyle in OEM_ANSWER_STYLES
    ) {
        resolved.answerStyle
    } else {
        null
    }

    Box(Modifier.fillMaxSize()) {
        if (oemRingingStyle != null) {
            OemIncomingScreen(
                style = oemRingingStyle,
                callerName = current.displayName ?: contact?.name,
                number = current.number,
                simLabel = current.simLabel,
                contactId = contact?.contactId ?: -1L,
                showRemindMe = resolved.showRemindMe,
                silencedFeedback = silencedFeedback,
                onAnswer = { InCallManager.answer() },
                onDecline = { InCallManager.reject() },
                onRemindMe = remindMeAction,
                onMessage = { showRejectMessages = true }
            )
        } else {
            val bgImage = contactImage
            if (resolved.backgroundType == BackgroundType.NONE) {
                if (bgImage != null) {
                    Image(
                        bitmap = bgImage,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0x4D0A2A66), Color(0x00000000), Color(0x800A2A66))
                                )
                            )
                    )
                } else {
                    // Reference-style azure gradient used when no custom background is assigned.
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFF1C76FF),
                                        Color(0xFF3B8BFF),
                                        Color(0xFF6DA7FF),
                                        Color(0xFF8FBCFF)
                                    )
                                )
                            )
                    )
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color(0x00000000),
                                    0.55f to Color(0x00000000),
                                    1f to Color(0x33103060)
                                )
                            )
                    )
                }
            } else {
                CallBackgroundView(
                    path = resolved.backgroundPath,
                    type = resolved.backgroundType,
                    modifier = Modifier.fillMaxSize(),
                    allowVideo = true,
                    blurRadius = resolved.blurRadius,
                    tintPercent = resolved.tintPercent,
                    wallpaperId = if (resolved.backgroundType == BackgroundType.GRADIENT) resolved.backgroundPath else null
                )
                if (resolved.backgroundType == BackgroundType.GRADIENT) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0x33000000), Color(0x00000000), Color(0x88000000))
                                )
                            )
                    )
                }
            }

            val showVideoRingtone = current.isRinging && videoRingtoneExists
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
                Spacer(Modifier.height(if (current.isRinging) 10.dp else 4.dp))
                CallPhotoRing(
                    name = current.displayName ?: contact?.name,
                    number = current.number,
                    contactId = contact?.contactId ?: -1L,
                    size = if (current.isRinging) 86.dp else 112.dp,
                    pulse = current.isRinging
                )
                val callerTitle = current.displayName ?: contact?.name ?: current.number
                val hasStatus = resolved.statusEmoji.isNotBlank() || resolved.statusText.isNotBlank()
                if (current.isRinging) {
                    // Beta v2.1.30-beta.1: upgraded caller card — name plus number, SIM/account
                    // and call-status pills grouped inside one liquid-glass card while ringing.
                    val showNumber = callerTitle != current.number
                    val sim = current.simLabel
                    val hasSim = !sim.isNullOrBlank()
                    Spacer(Modifier.height(6.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .liquidGlassSurface(RoundedCornerShape(26.dp), alpha = 0.13f, borderAlpha = 0.42f, borderWidth = 1.2.dp)
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = callerTitle,
                            color = Color.White,
                            fontSize = 25.sp,
                            lineHeight = 29.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (showNumber || hasSim || hasStatus) {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (showNumber) {
                                    CallerPill(
                                        iconRes = R.drawable.ic_call,
                                        text = current.number,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                }
                                if (hasSim && sim != null) {
                                    if (showNumber) Spacer(Modifier.width(6.dp))
                                    CallerPill(iconRes = R.drawable.sim_card_2_fill, text = sim)
                                }
                                if (hasStatus) {
                                    if (showNumber || hasSim) Spacer(Modifier.width(6.dp))
                                    val statusLabel = listOf(resolved.statusEmoji, resolved.statusText)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" ")
                                    CallerPill(iconRes = R.drawable.ic_mood, text = statusLabel)
                                }
                            }
                        }
                    }
                } else {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = callerTitle,
                        color = Color.White,
                        fontSize = 25.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val hasName = current.displayName != null
                    if (hasName || !current.isRinging) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.16f))
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_call),
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = current.number,
                                color = Color.White.copy(alpha = 0.95f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (hasStatus) {
                        Spacer(Modifier.height(8.dp))
                        StatusChip(emoji = resolved.statusEmoji, text = resolved.statusText)
                    }
                }
                Spacer(Modifier.height(if (current.isRinging) 6.dp else 8.dp))
                CallStatusLine(state = current, elapsedSeconds = elapsedSeconds)
                AnimatedVisibility(visible = current.isRinging && silencedFeedback) {
                    Box(
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .clip(RoundedCornerShape(50))
                            .liquidGlassSurface(RoundedCornerShape(50), alpha = 0.22f, borderAlpha = 0.60f, borderWidth = 1.dp)
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painterResource(R.drawable.ic_volume_off),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Silenced · flipped face down",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                if (!current.isRinging && current.callCount > 1) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (current.isConference) "Conference · ${current.callCount} calls"
                        else "${current.callCount} calls${if (current.isHeld) " · on hold" else ""}",
                        color = Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (recording.isRecording && !current.isRinging) {
                    Spacer(Modifier.height(8.dp))
                    RecordingIndicator(recording.startedAtMillis)
                }

                Spacer(Modifier.weight(1f))

                if (current.isRinging) {
                    IncomingCallControls(
                        style = resolved.answerStyle,
                        gesture = resolved.answerGesture,
                        showRemindMe = resolved.showRemindMe,
                        onAnswer = { InCallManager.answer() },
                        onDecline = { InCallManager.reject() },
                        onRemindMe = remindMeAction,
                        onRejectMessage = { showRejectMessages = true }
                    )
                    Spacer(Modifier.height(14.dp))
                } else if (isPending) {
                    PendingCallControls(
                        onEnd = {
                            InCallManager.cancelPendingOutgoing(context)
                            activity?.finish()
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                } else {
                    ActiveCallControls(
                        current = current,
                        resolved = resolved,
                        showMore = showMoreControls,
                        recording = recording.isRecording,
                        onToggleRecord = toggleRecording,
                        onToggleMore = { showMoreControls = !showMoreControls },
                        onMute = { InCallManager.toggleMute() },
                        onSpeaker = { InCallManager.toggleSpeaker() },
                        onHold = { InCallManager.toggleHold() },
                        onAddCall = {
                            addCallNumber = ""
                            showAddCall = true
                        },
                        onDtmf = {
                            dtmfDigits = ""
                            showDtmf = true
                        },
                        onNote = { showNoteDialog = true },
                        onMerge = { InCallManager.mergeCalls() },
                        onSwap = { InCallManager.swapCalls() },
                        onEnd = { InCallManager.hangup() },
                        onEndAll = { InCallManager.hangupAll() }
                    )
                    Spacer(Modifier.height(10.dp))
                }
            }

            // In-call dial pad sheet (reference-style white bottom sheet).
            if (showDtmf) {
                val scrimInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable(interactionSource = scrimInteraction, indication = null) { showDtmf = false }
                )
                InCallKeypadSheet(
                    displayNumber = dtmfDigits.ifBlank { current.number },
                    onDigit = { key ->
                        dtmfDigits = (dtmfDigits + key).takeLast(24)
                        val ch = key[0]
                        InCallManager.playDtmf(ch)
                        scope.launch {
                            delay(150)
                            InCallManager.stopDtmf()
                        }
                    },
                    onBackspace = { dtmfDigits = dtmfDigits.dropLast(1) },
                    onClose = { showDtmf = false },
                    onEnd = {
                        InCallManager.hangup()
                        showDtmf = false
                    },
                    onSpeaker = { InCallManager.toggleSpeaker() },
                    speakerOn = current.isSpeaker,
                    pad = settings,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }

        // Flash alerts: pulse a white overlay over all incoming styles while ringing.
        if (uiPrefs.flashAlerts && current.isRinging) {
            val flashTransition = rememberInfiniteTransition(label = "flashAlerts")
            val flashAlpha by flashTransition.animateFloat(
                initialValue = 0f,
                targetValue = 0.55f,
                animationSpec = infiniteRepeatable(animation = tween(420), repeatMode = RepeatMode.Reverse),
                label = "flashAlpha"
            )
            Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = flashAlpha)))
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

/** Beta v2.1.30-beta.1: optional call-ended summary (enabled from After Call Options; off by default). */
@Composable
private fun CallEndedSummaryScreen(
    summary: InCallManager.EndedCallSummary,
    onDone: () -> Unit,
    onCallBack: () -> Unit,
    onSaveNumber: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showNote by remember { mutableStateOf(false) }
    var noteSaved by remember { mutableStateOf(false) }
    val hasNumber = summary.number.isNotBlank() && summary.number != "Unknown"
    val title = summary.displayName?.takeIf { it.isNotBlank() } ?: summary.number
    BackHandler { onDone() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1C76FF), Color(0xFF3B8BFF), Color(0xFF6DA7FF), Color(0xFF8FBCFF))
                )
            )
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x4D0A2A66), Color(0x00000000), Color(0x800A2A66))
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(74.dp)
                    .clip(CircleShape)
                    .liquidGlassSurface(CircleShape, alpha = 0.20f, borderAlpha = 0.65f, borderWidth = 1.4.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_call_end),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Call ended",
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = title,
                color = Color.White,
                fontSize = 26.sp,
                lineHeight = 31.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (hasNumber && title != summary.number) {
                Spacer(Modifier.height(7.dp))
                CallerPill(iconRes = R.drawable.ic_call, text = summary.number)
            }
            Spacer(Modifier.height(18.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .liquidGlassSurface(
                        RoundedCornerShape(28.dp),
                        alpha = 0.16f,
                        borderAlpha = 0.52f,
                        borderWidth = 1.3.dp
                    )
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painterResource(R.drawable.ic_history),
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = if (summary.wasConnected) {
                            "Duration · ${PhoneUtils.formatDuration(summary.durationSeconds)}"
                        } else {
                            "Not connected"
                        },
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painterResource(
                            if (summary.recordingPath != null) R.drawable.ic_record else R.drawable.ic_volume_off
                        ),
                        contentDescription = null,
                        tint = if (summary.recordingPath != null) Color(0xFFFF8A80) else Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = if (summary.recordingPath != null) "Recording saved" else "Call not recorded",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (noteSaved) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.92f))
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_check),
                            contentDescription = null,
                            tint = Color(0xFF15803D),
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Note saved for this call",
                            color = Color(0xFF15803D),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (hasNumber) {
                        SummaryAction(
                            iconRes = R.drawable.ic_call,
                            label = "Call back",
                            modifier = Modifier.weight(1f),
                            onClick = onCallBack
                        )
                        SummaryAction(
                            iconRes = R.drawable.ic_notes,
                            label = "Add note",
                            modifier = Modifier.weight(1f),
                            onClick = { showNote = true }
                        )
                    }
                    SummaryAction(
                        iconRes = R.drawable.ic_check,
                        label = "Done",
                        primary = true,
                        modifier = Modifier.weight(1f),
                        onClick = onDone
                    )
                }
                if (hasNumber && summary.displayName.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    TextButton(onClick = onSaveNumber) {
                        Text("Save number", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Shown because Call-ended summary is on in After Call Options.",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            )
        }
    }
    if (showNote) {
        TextEntryDialog(
            title = "Call note",
            label = "Write a note for this call",
            confirmLabel = "Save",
            onConfirm = { text ->
                val number = if (hasNumber) summary.number else ""
                val name = summary.displayName.orEmpty()
                scope.launch {
                    withContext(Dispatchers.IO) {
                        NotesRepository.get(context).insert(number, name, text)
                    }
                    noteSaved = true
                    Toast.makeText(context, "Note saved", Toast.LENGTH_SHORT).show()
                }
                showNote = false
            },
            onDismiss = { showNote = false }
        )
    }
}

@Composable
private fun SummaryAction(
    @DrawableRes iconRes: Int,
    label: String,
    primary: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .then(
                if (primary) Modifier.liquidColorFill(CallGreen, shape, borderWidth = 1.2.dp)
                else Modifier.liquidGlassSurface(shape, alpha = 0.18f, borderAlpha = 0.55f, borderWidth = 1.1.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            painterResource(iconRes),
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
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

private fun silenceIncomingCall(context: Context) {
    try {
        context.getSystemService(android.telecom.TelecomManager::class.java)?.silenceRinger()
    } catch (_: Exception) {
    }
    try {
        InCallManager.silenceRinger()
    } catch (_: Exception) {
    }
    try {
        context.getSystemService(Vibrator::class.java)?.cancel()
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

@Composable
private fun RecordingIndicator(startedAtMillis: Long) {
    var elapsedSeconds by remember { mutableStateOf(0L) }
    LaunchedEffect(startedAtMillis) {
        while (true) {
            elapsedSeconds = ((System.currentTimeMillis() - startedAtMillis) / 1000L).coerceAtLeast(0L)
            delay(500L)
        }
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(CallRed.copy(alpha = 0.90f))
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = "Recording · ${PhoneUtils.formatDuration(elapsedSeconds)}",
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun CallerPill(
    @DrawableRes iconRes: Int,
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painterResource(iconRes),
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.9f),
            modifier = Modifier.size(10.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.95f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Pulsing live call-status line: ringing prompt, animated ongoing timer, or plain state text. */
@Composable
private fun CallStatusLine(
    state: InCallManager.CallUiState,
    elapsedSeconds: Long
) {
    if (state.isRinging) {
        Text(
            text = "Incoming call…",
            color = Color(0xFFFFE082),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
        return
    }
    if (state.isActive) {
        val pulseTransition = rememberInfiniteTransition(label = "callTimerPulse")
        val pulse by pulseTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "callTimerPulseValue"
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .graphicsLayer {
                        val s = 0.85f + 0.35f * pulse
                        scaleX = s
                        scaleY = s
                        alpha = 0.45f + 0.55f * pulse
                    }
                    .clip(CircleShape)
                    .background(CallGreen)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = "Ongoing call",
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            if (elapsedSeconds > 0) {
                Text(
                    text = "  ·  ",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = PhoneUtils.formatDuration(elapsedSeconds),
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.graphicsLayer {
                        val s = 0.97f + 0.05f * pulse
                        scaleX = s
                        scaleY = s
                        alpha = 0.82f + 0.18f * pulse
                    }
                )
            }
        }
        return
    }
    Text(
        text = callStatusText(state, elapsedSeconds),
        color = Color.White.copy(alpha = 0.92f),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        textAlign = TextAlign.Center
    )
}

// ---- Incoming controls ---------------------------------------------------

@Composable
private fun IncomingCallControls(
    style: String,
    gesture: String,
    showRemindMe: Boolean,
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    onRemindMe: () -> Unit,
    onRejectMessage: () -> Unit
) {
    val context = LocalContext.current
    val effective = resolveAnswerGesture(gesture, style)
    val bannerLayout = effective == "buttons" && style == "banner"
    if (!bannerLayout) {
        // Beta v2.1.30-beta.6: the Speaker shortcut moved back to active calls only, so the
        // incoming pickup row stays focused on Message and Remind me and the gesture controls
        // below get more vertical room on small phones.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmallGlassButton(iconRes = R.drawable.ic_chat, label = "Message", onClick = onRejectMessage)
            if (showRemindMe) {
                Spacer(Modifier.width(24.dp))
                SmallGlassButton(iconRes = R.drawable.ic_bell, label = "Remind me", onClick = onRemindMe)
            }
        }
        Spacer(Modifier.height(if (effective == "buttons") 16.dp else 8.dp))
    } else {
        Spacer(Modifier.height(6.dp))
    }

    when {
        effective == "buttons" -> AnswerButtonsByStyle(
            style = style,
            onAnswer = onAnswer,
            onDecline = onDecline,
            onMessage = onRejectMessage,
            onUrgent = {
                InCallManager.rejectWithMessage("Urgent? Please call me back.")
                Toast.makeText(context, "Quick reply requested", Toast.LENGTH_SHORT).show()
            }
        )
        effective == "glide" -> GlideAnswer(onAnswer = onAnswer, onDecline = onDecline)
        else -> GestureAnswer(gesture = effective, onAnswer = onAnswer, onDecline = onDecline)
    }
}

/** Picks the gesture actually shown on screen: explicit gestures win; "style" follows the answering style. */
private fun resolveAnswerGesture(gesture: String, style: String): String =
    com.danish.opendial.util.AnswerGestureResolve.resolve(gesture, style)

@Composable
private fun AnswerButtonsByStyle(
    style: String,
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    onMessage: () -> Unit = {},
    onUrgent: () -> Unit = {}
) {
    when (style) {
        "liquid_glass" -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassAnswerButton(
                    iconRes = R.drawable.ic_call_end,
                    label = "Decline",
                    color = CallRed,
                    modifier = Modifier.weight(1f),
                    onClick = onDecline
                )
                LiquidGlassAnswerButton(
                    iconRes = R.drawable.ic_call,
                    label = "Answer",
                    color = CallGreen,
                    modifier = Modifier.weight(1f),
                    onClick = onAnswer
                )
            }
        }
        "slider" -> SliderAnswer(onAnswer = onAnswer, onDecline = onDecline)
        "glow" -> GlowLightControls(onAnswer = onAnswer, onDecline = onDecline)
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
        "banner" -> BannerControls(
            onAnswer = onAnswer,
            onDecline = onDecline,
            onMessage = onMessage,
            onUrgent = onUrgent
        )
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CallCircleButton(
                    iconRes = R.drawable.ic_call_end,
                    label = "Decline",
                    background = CallRed,
                    size = if (style == "fullscreen") 72.dp else 68.dp,
                    onClick = onDecline
                )
                CallCircleButton(
                    iconRes = R.drawable.ic_call,
                    label = "Answer",
                    background = CallGreen,
                    size = if (style == "fullscreen") 72.dp else 68.dp,
                    onClick = onAnswer
                )
            }
        }
    }
}

/** Beta v2.1.30-beta.1 "Liquid Glass" style: shimmering glass pills that answer / decline. */
@Composable
private fun LiquidGlassAnswerButton(
    @DrawableRes iconRes: Int,
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(pressed) {
        if (pressed) {
            try {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            } catch (_: Exception) {
            }
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "liquidGlassButtonScale"
    )
    val ripple = rememberRippleProgress(pressed)
    val transition = rememberInfiniteTransition(label = "liquidShimmer")
    val shimmer by transition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(animation = tween(durationMillis = 2200, easing = LinearEasing)),
        label = "liquidShimmerProgress"
    )
    val glow by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "liquidGlow"
    )
    val shape = RoundedCornerShape(30.dp)
    val indication = LocalIndication.current
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .widthIn(max = 144.dp)
                .fillMaxWidth()
                .height(62.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .shadow(
                    elevation = if (pressed) 8.dp else 18.dp,
                    shape = shape,
                    ambientColor = color.copy(alpha = 0.50f + 0.20f * glow),
                    spotColor = color.copy(alpha = 0.65f + 0.20f * glow)
                )
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            lerp(color, Color.White, 0.30f).copy(alpha = 0.72f + 0.12f * glow),
                            color.copy(alpha = 0.56f + 0.10f * glow),
                            lerp(color, Color.Black, 0.28f).copy(alpha = 0.70f)
                        )
                    ),
                    shape
                )
                .liquidGlassSurface(shape, alpha = 0.16f, borderAlpha = 0.72f, borderWidth = 1.5.dp)
                .drawWithContent {
                    drawPressRipple(ripple)
                    val w = size.width
                    val centerX = shimmer * w
                    val half = w * 0.30f
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.42f), Color.Transparent),
                            startX = centerX - half,
                            endX = centerX + half
                        )
                    )
                    drawContent()
                }
                .clickable(
                    interactionSource = interaction,
                    indication = indication,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painterResource(iconRes),
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    label,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

/** Beta v2.1.30-beta.1 "Slider" style: grey glass track with a centre knob — slide right to answer, left to decline. */
@Composable
private fun SliderAnswer(
    onAnswer: () -> Unit,
    onDecline: () -> Unit
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val knobSize = 62.dp
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp),
        contentAlignment = Alignment.Center
    ) {
        val limit = ((maxWidth - knobSize) / 2 - 7.dp).coerceAtLeast(54.dp)
        val limitPx = with(density) { limit.toPx() }
        val thresholdPx = limitPx * 0.58f
        val offset = remember(limitPx) { Animatable(0f) }
        var handled by remember(limitPx) { mutableStateOf(false) }
        var dragging by remember(limitPx) { mutableStateOf(false) }
        val value = offset.value
        val progress = (value / thresholdPx).coerceIn(-1f, 1f)
        val positive = progress.coerceAtLeast(0f)
        val negative = (-progress).coerceAtLeast(0f)
        val accent = when {
            value < -1f -> CallRed
            value > 1f -> CallGreen
            else -> Color(0xFF5D5E68)
        }
        val shape = RoundedCornerShape(44.dp)

        val idleTransition = rememberInfiniteTransition(label = "sliderIdle")
        val idleGlow by idleTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "sliderIdleGlow"
        )
        val pulseScale by idleTransition.animateFloat(
            initialValue = 1f,
            targetValue = 1.28f,
            animationSpec = infiniteRepeatable(animation = tween(1600), repeatMode = RepeatMode.Restart),
            label = "sliderKnobPulseScale"
        )
        val pulseAlpha by idleTransition.animateFloat(
            initialValue = 0.32f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(animation = tween(1600), repeatMode = RepeatMode.Restart),
            label = "sliderKnobPulseAlpha"
        )
        val knobScale = if (dragging) 1.08f else 1f

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(88.dp)
                .clip(shape)
                .shadow(
                    elevation = 12.dp,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = 0.35f),
                    spotColor = Color.Black.copy(alpha = 0.45f)
                )
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFFB8BAC4).copy(alpha = 0.42f + 0.08f * idleGlow),
                            Color(0xFF555660).copy(alpha = 0.62f),
                            Color(0xFF2C2D35).copy(alpha = 0.80f)
                        )
                    ),
                    shape
                )
                .liquidGlassSurface(
                    shape,
                    alpha = 0.12f + 0.06f * idleGlow,
                    borderAlpha = 0.52f + 0.16f * idleGlow,
                    borderWidth = 1.5.dp
                )
                .background(CallRed.copy(alpha = 0.24f * negative), shape)
                .background(CallGreen.copy(alpha = 0.24f * positive), shape)
                .pointerInput(limitPx, thresholdPx) {
                    var lastZone = 0
                    var dragOffset = 0f
                    fun tick() {
                        try {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        } catch (_: Exception) {
                        }
                    }
                    detectHorizontalDragGestures(
                        onDragStart = {
                            if (handled) return@detectHorizontalDragGestures
                            dragging = true
                            lastZone = 0
                            dragOffset = offset.value
                            scope.launch { offset.stop() }
                        },
                        onDragCancel = {
                            dragging = false
                            lastZone = 0
                            dragOffset = 0f
                            if (handled) return@detectHorizontalDragGestures
                            scope.launch {
                                offset.animateTo(
                                    0f,
                                    spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
                                )
                            }
                        },
                        onDragEnd = {
                            dragging = false
                            if (handled) return@detectHorizontalDragGestures
                            val x = dragOffset
                            val decision = when {
                                x >= thresholdPx -> "answer"
                                x <= -thresholdPx -> "decline"
                                else -> null
                            }
                            if (decision == null) {
                                lastZone = 0
                                dragOffset = 0f
                                scope.launch {
                                    offset.animateTo(
                                        0f,
                                        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
                                    )
                                }
                            } else {
                                handled = true
                                tick()
                                lastZone = 0
                                scope.launch {
                                    offset.animateTo(
                                        if (decision == "answer") limitPx else -limitPx,
                                        tween(130, easing = FastOutSlowInEasing)
                                    )
                                    if (decision == "answer") onAnswer() else onDecline()
                                }
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            if (handled) return@detectHorizontalDragGestures
                            change.consume()
                            val next = (dragOffset + dragAmount).coerceIn(-limitPx, limitPx)
                            dragOffset = next
                            val zone = when {
                                next >= thresholdPx -> 1
                                next <= -thresholdPx -> -1
                                else -> 0
                            }
                            if (zone != lastZone) {
                                lastZone = zone
                                if (zone != 0) tick()
                            }
                            scope.launch { offset.snapTo(next) }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Decline",
                    color = CallRed.copy(
                        alpha = ((0.72f + 0.28f * negative) * (1f - 0.90f * positive)).coerceAtLeast(0.10f)
                    ),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.graphicsLayer {
                        val s = 1f + 0.06f * negative
                        scaleX = s
                        scaleY = s
                    }
                )
                Text(
                    text = "Answer",
                    color = CallGreen.copy(
                        alpha = ((0.72f + 0.28f * positive) * (1f - 0.90f * negative)).coerceAtLeast(0.10f)
                    ),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.graphicsLayer {
                        val s = 1f + 0.06f * positive
                        scaleX = s
                        scaleY = s
                    }
                )
            }
            Box(
                modifier = Modifier.offset { IntOffset(value.roundToInt(), 0) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .size(knobSize)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = pulseAlpha))
                )
                Box(
                    modifier = Modifier
                        .size(knobSize)
                        .graphicsLayer {
                            scaleX = knobScale
                            scaleY = knobScale
                        }
                        .shadow(
                            elevation = 14.dp,
                            shape = CircleShape,
                            ambientColor = accent.copy(alpha = 0.55f),
                            spotColor = accent.copy(alpha = 0.75f)
                        )
                        .clip(CircleShape)
                        .liquidColorFill(accent, CircleShape, borderWidth = 1.5.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.30f),
                                    Color.Transparent,
                                    Color.Transparent
                                )
                            ),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(if (value < -1f) R.drawable.ic_call_end else R.drawable.ic_call),
                        contentDescription = "Slide to answer or decline",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

/** Beta v2.1.30-beta.1 "Glow light" style: dark concentric pulsing rings, white answer button and a red Decline pill. */
@Composable
private fun GlowLightControls(
    onAnswer: () -> Unit,
    onDecline: () -> Unit
) {
    val (answerInteraction, answerPressed) = rememberPressInteraction()
    val answerScale by animateFloatAsState(
        targetValue = if (answerPressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "glowAnswerScale"
    )
    val answerRipple = rememberRippleProgress(answerPressed)
    val (declineInteraction, declinePressed) = rememberPressInteraction()
    val declineScale by animateFloatAsState(
        targetValue = if (declinePressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "glowDeclineScale"
    )
    val declineRipple = rememberRippleProgress(declinePressed)
    val ringTransition = rememberInfiniteTransition(label = "glowRings")
    val ringPulse by ringTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowRingPulse"
    )
    val haloScale by ringTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(animation = tween(1600), repeatMode = RepeatMode.Restart),
        label = "glowHaloScale"
    )
    val haloAlpha by ringTransition.animateFloat(
        initialValue = 0.30f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(animation = tween(1600), repeatMode = RepeatMode.Restart),
        label = "glowHaloAlpha"
    )
    val indication = LocalIndication.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.size(176.dp), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(168.dp)
                    .graphicsLayer {
                        scaleX = haloScale
                        scaleY = haloScale
                        alpha = haloAlpha
                    }
                    .clip(CircleShape)
                    .background(Color(0xFF050914))
            )
            Box(
                modifier = Modifier
                    .size(168.dp)
                    .graphicsLayer {
                        val s = 1f + 0.035f * ringPulse
                        scaleX = s
                        scaleY = s
                    }
                    .clip(CircleShape)
                    .background(Color(0xFF070B18).copy(alpha = 0.54f))
                    .border(1.2.dp, Color.White.copy(alpha = 0.10f + 0.08f * ringPulse), CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(132.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF090E1D).copy(alpha = 0.66f))
                    .border(1.2.dp, Color.White.copy(alpha = 0.12f), CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(98.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0D1224).copy(alpha = 0.78f))
                    .border(1.5.dp, Color.White.copy(alpha = 0.16f), CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(74.dp)
                    .graphicsLayer {
                        scaleX = answerScale
                        scaleY = answerScale
                    }
                    .shadow(
                        elevation = if (answerPressed) 6.dp else 16.dp,
                        shape = CircleShape,
                        ambientColor = Color.White.copy(alpha = 0.55f),
                        spotColor = Color.Black.copy(alpha = 0.40f)
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(listOf(Color.White, Color(0xFFE9EDF7), Color(0xFFD3DAEA))),
                        CircleShape
                    )
                    .drawWithContent {
                        drawPressRipple(answerRipple)
                        drawContent()
                    }
                    .clickable(
                        interactionSource = answerInteraction,
                        indication = indication,
                        onClick = onAnswer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_call),
                    contentDescription = "Answer",
                    tint = CallGreen,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        val declineShape = RoundedCornerShape(50)
        Row(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = declineScale
                    scaleY = declineScale
                }
                .clip(declineShape)
                .shadow(
                    elevation = if (declinePressed) 4.dp else 10.dp,
                    shape = declineShape,
                    ambientColor = CallRed.copy(alpha = 0.55f),
                    spotColor = CallRed.copy(alpha = 0.70f)
                )
                .liquidColorFill(CallRed, declineShape, borderWidth = 1.2.dp)
                .drawWithContent {
                    drawPressRipple(declineRipple)
                    drawContent()
                }
                .clickable(
                    interactionSource = declineInteraction,
                    indication = indication,
                    onClick = onDecline
                )
                .padding(horizontal = 22.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painterResource(R.drawable.ic_call_end),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Decline",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

/** Beta v2.1.30-beta.1 "Glide" style: glass "slide to answer" bar with a white knob and green phone icon. */
@Composable
private fun GlideAnswer(
    onAnswer: () -> Unit,
    onDecline: () -> Unit
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val knobSize = 60.dp
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp),
        contentAlignment = Alignment.Center
    ) {
        val limit = (maxWidth - knobSize - 16.dp).coerceAtLeast(76.dp)
        val limitPx = with(density) { limit.toPx() }
        val thresholdPx = limitPx * 0.58f
        val offset = remember(limitPx) { Animatable(0f) }
        var handled by remember(limitPx) { mutableStateOf(false) }
        var dragging by remember(limitPx) { mutableStateOf(false) }
        val value = offset.value
        val progress = (value / thresholdPx).coerceIn(0f, 1f)
        val shape = RoundedCornerShape(38.dp)
        val knobScale = if (dragging) 1.06f else 1f

        val pulseTransition = rememberInfiniteTransition(label = "glidePulse")
        val pulseScale by pulseTransition.animateFloat(
            initialValue = 1f,
            targetValue = 1.26f,
            animationSpec = infiniteRepeatable(animation = tween(1600), repeatMode = RepeatMode.Restart),
            label = "glidePulseScale"
        )
        val pulseAlpha by pulseTransition.animateFloat(
            initialValue = 0.28f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(animation = tween(1600), repeatMode = RepeatMode.Restart),
            label = "glidePulseAlpha"
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(76.dp)
                    .clip(shape)
                    .shadow(
                        elevation = 10.dp,
                        shape = shape,
                        ambientColor = CallGreen.copy(alpha = 0.18f),
                        spotColor = Color.Black.copy(alpha = 0.30f)
                    )
                    .liquidGlassSurface(
                        shape,
                        alpha = 0.16f + 0.06f * progress,
                        borderAlpha = 0.52f + 0.24f * progress,
                        borderWidth = 1.5.dp
                    )
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.20f),
                                Color.White.copy(alpha = 0.05f)
                            )
                        ),
                        shape
                    )
                    .background(CallGreen.copy(alpha = 0.16f * progress), shape)
                    .pointerInput(limitPx, thresholdPx) {
                        var crossed = false
                        fun tick() {
                            try {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            } catch (_: Exception) {
                            }
                        }
                        detectHorizontalDragGestures(
                            onDragStart = {
                                if (handled) return@detectHorizontalDragGestures
                                dragging = true
                                crossed = false
                                scope.launch { offset.stop() }
                            },
                            onDragCancel = {
                                dragging = false
                                crossed = false
                                if (handled) return@detectHorizontalDragGestures
                                scope.launch {
                                    offset.animateTo(
                                        0f,
                                        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
                                    )
                                }
                            },
                            onDragEnd = {
                                dragging = false
                                if (handled) return@detectHorizontalDragGestures
                                val x = offset.value
                                if (x >= thresholdPx) {
                                    handled = true
                                    tick()
                                    scope.launch {
                                        offset.animateTo(limitPx, tween(130, easing = FastOutSlowInEasing))
                                        onAnswer()
                                    }
                                } else {
                                    crossed = false
                                    scope.launch {
                                        offset.animateTo(
                                            0f,
                                            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
                                        )
                                    }
                                }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                if (handled) return@detectHorizontalDragGestures
                                change.consume()
                                scope.launch {
                                    offset.snapTo((offset.value + dragAmount).coerceIn(0f, limitPx))
                                    val nowCrossed = offset.value >= thresholdPx
                                    if (nowCrossed && !crossed) {
                                        crossed = true
                                        tick()
                                    } else if (!nowCrossed) {
                                        crossed = false
                                    }
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "slide to answer",
                    color = Color.White.copy(alpha = (0.82f - 0.56f * progress).coerceAtLeast(0.22f)),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 44.dp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 8.dp)
                        .offset { IntOffset(value.roundToInt(), 0) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .size(knobSize)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(CallGreen.copy(alpha = pulseAlpha))
                    )
                    Box(
                        modifier = Modifier
                            .size(knobSize)
                            .graphicsLayer {
                                scaleX = knobScale
                                scaleY = knobScale
                            }
                            .shadow(
                                elevation = 12.dp,
                                shape = CircleShape,
                                ambientColor = Color.White.copy(alpha = 0.50f),
                                spotColor = Color.Black.copy(alpha = 0.35f)
                            )
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(listOf(Color.White, Color(0xFFE8EDF7), Color(0xFFD4DCEC))),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_call),
                            contentDescription = "Slide to answer",
                            tint = CallGreen,
                            modifier = Modifier.size(27.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onDecline)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painterResource(R.drawable.ic_call_end),
                    contentDescription = null,
                    tint = CallRed,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Decline",
                    color = CallRed,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

/** Beta v2.1.30-beta.1 "Banner" style: Message / Urgent? chips above a glass pill with Decline · answer · Answer. */
@Composable
private fun BannerControls(
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    onMessage: () -> Unit,
    onUrgent: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BannerChip(iconRes = R.drawable.ic_chat, label = "Message", onClick = onMessage)
            BannerChip(iconRes = R.drawable.ic_bell, label = "Urgent?", onClick = onUrgent)
        }
        Spacer(Modifier.height(8.dp))
        val pillShape = RoundedCornerShape(36.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp)
                .clip(pillShape)
                .liquidGlassSurface(pillShape, alpha = 0.20f, borderAlpha = 0.60f, borderWidth = 1.5.dp)
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BannerSideAction(
                iconRes = R.drawable.ic_call_end,
                label = "Decline",
                color = CallRed,
                trailingIcon = false,
                modifier = Modifier.weight(1f),
                onClick = onDecline
            )
            BannerAnswerCircle(onClick = onAnswer)
            BannerSideAction(
                iconRes = R.drawable.ic_call,
                label = "Answer",
                color = CallGreen,
                trailingIcon = true,
                modifier = Modifier.weight(1f),
                onClick = onAnswer
            )
        }
    }
}

@Composable
private fun BannerChip(
    @DrawableRes iconRes: Int,
    label: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(pressed) {
        if (pressed) {
            try {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            } catch (_: Exception) {
            }
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "bannerChipScale"
    )
    val shape = RoundedCornerShape(50)
    val indication = LocalIndication.current
    Row(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .liquidGlassSurface(shape, alpha = 0.18f, borderAlpha = 0.55f, borderWidth = 1.dp)
            .clickable(
                interactionSource = interaction,
                indication = indication,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painterResource(iconRes),
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.92f),
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun BannerSideAction(
    @DrawableRes iconRes: Int,
    label: String,
    color: Color,
    trailingIcon: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val (interaction, pressed) = rememberPressInteraction()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "bannerSideScale"
    )
    val indication = LocalIndication.current
    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = interaction,
                indication = indication,
                onClick = onClick
            )
            .padding(horizontal = 2.dp, vertical = 8.dp),
        horizontalArrangement = if (trailingIcon) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!trailingIcon) {
            BannerSideIcon(iconRes = iconRes, color = color)
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            color = color,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (trailingIcon) {
            Spacer(Modifier.width(6.dp))
            BannerSideIcon(iconRes = iconRes, color = color)
        }
    }
}

@Composable
private fun BannerSideIcon(
    @DrawableRes iconRes: Int,
    color: Color
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.22f), CircleShape)
            .border(1.dp, color.copy(alpha = 0.55f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painterResource(iconRes),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun BannerAnswerCircle(onClick: () -> Unit) {
    val (interaction, pressed) = rememberPressInteraction()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "bannerAnswerScale"
    )
    val ripple = rememberRippleProgress(pressed)
    val pulseTransition = rememberInfiniteTransition(label = "bannerAnswerPulse")
    val glow by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bannerAnswerGlow"
    )
    val indication = LocalIndication.current
    Box(
        modifier = Modifier
            .size(64.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (pressed) 6.dp else 14.dp,
                shape = CircleShape,
                ambientColor = CallGreen.copy(alpha = 0.55f + 0.20f * glow),
                spotColor = CallGreen.copy(alpha = 0.70f + 0.20f * glow)
            )
            .clip(CircleShape)
            .liquidColorFill(CallGreen, CircleShape, borderWidth = 1.4.dp)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.26f),
                        Color.Transparent,
                        Color.Transparent
                    )
                ),
                CircleShape
            )
            .drawWithContent {
                drawPressRipple(ripple)
                drawContent()
            }
            .clickable(
                interactionSource = interaction,
                indication = indication,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painterResource(R.drawable.ic_call),
            contentDescription = "Answer",
            tint = Color.White,
            modifier = Modifier.size(27.dp)
        )
    }
}

@Composable
private fun GestureAnswer(
    gesture: String,
    onAnswer: () -> Unit,
    onDecline: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val offset = remember(gesture) { Animatable(Offset.Zero, Offset.VectorConverter) }
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val threshold = with(density) { 105.dp.toPx() }
    val limit = with(density) { 114.dp.toPx() }
    val bobDistance = with(density) { 7.dp.toPx() }
    var handled by remember(gesture) { mutableStateOf(false) }
    var dragging by remember(gesture) { mutableStateOf(false) }
    val isUpOnly = gesture == "swipe_up_only"
    // Hints fade out as soon as a drag starts (like iOS slide-to-answer), so the travelling
    // knob can never sit on top of a hint pill at rest or mid-drag.
    val hintAlpha by animateFloatAsState(
        targetValue = if (dragging || handled) 0f else 1f,
        animationSpec = tween(durationMillis = 160),
        label = "gestureHintAlpha"
    )

    val idleBob by rememberInfiniteTransition(label = "gestureBob").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gestureBobValue"
    )
    val pulseTransition = rememberInfiniteTransition(label = "gesturePulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.40f,
        animationSpec = infiniteRepeatable(animation = tween(1600), repeatMode = RepeatMode.Restart),
        label = "gesturePulseScale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.34f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(animation = tween(1600), repeatMode = RepeatMode.Restart),
        label = "gesturePulseAlpha"
    )

    val idleDrift = when (gesture) {
        "swipe_up", "swipe_up_only", "swipe_any" -> Offset(0f, -1f)
        "swipe_right" -> Offset(1f, 0f)
        "swipe_left" -> Offset(-1f, 0f)
        else -> Offset.Zero
    }
    val dragValue = offset.value
    val shownOffset = if (dragging || handled) dragValue else Offset(
        dragValue.x + idleDrift.x * bobDistance * idleBob,
        dragValue.y + idleDrift.y * bobDistance * idleBob
    )
    val progress = (dragValue.getDistance() / threshold).coerceIn(0f, 1f)
    val knobScale = if (dragging) 1.05f + 0.07f * progress else 1f + 0.04f * progress
    val topEmphasis = ((-dragValue.y) / threshold).coerceIn(0f, 1f)
    val bottomEmphasis = (dragValue.y / threshold).coerceIn(0f, 1f)
    val startEmphasis = ((-dragValue.x) / threshold).coerceIn(0f, 1f)
    val endEmphasis = (dragValue.x / threshold).coerceIn(0f, 1f)
    val answerEmphasis = when (gesture) {
        "swipe_up", "swipe_up_only" -> topEmphasis
        "swipe_right" -> endEmphasis
        "swipe_left" -> startEmphasis
        "swipe_any" -> maxOf(topEmphasis, endEmphasis)
        else -> 0f
    }
    val declineEmphasis = when (gesture) {
        "swipe_up" -> bottomEmphasis
        "swipe_right" -> startEmphasis
        "swipe_left" -> endEmphasis
        "swipe_any" -> maxOf(bottomEmphasis, startEmphasis)
        else -> 0f
    }
    // The orb keeps its rich green gradient at rest and tints red while dragged toward decline.
    val knobLight = lerp(PickupAnswerLight, PickupDeclineLight, declineEmphasis)
    val knobMain = lerp(PickupAnswerGreen, PickupDeclineRed, declineEmphasis)
    val knobDeep = lerp(PickupAnswerDeep, PickupDeclineDeep, declineEmphasis)
    // Each stage is tall enough that the resting orb + halo keep a clear gap to every hint chip.
    // Slide up + Decline is slightly shorter so its stage + Decline pill still fit on 720dp phones.
    val stageHeight = when (gesture) {
        "swipe_right", "swipe_left" -> 204.dp
        "swipe_any" -> 240.dp
        "swipe_up_only" -> 208.dp
        else -> 228.dp
    }

    fun clampDrag(current: Offset, drag: Offset): Offset {
        var x = current.x + drag.x
        var y = current.y + drag.y
        when (gesture) {
            "swipe_up" -> x = 0f
            "swipe_up_only" -> {
                x = 0f
                // Slide up + Decline only travels upward; dragging down just stays put.
                y = y.coerceAtMost(0f)
            }
            "swipe_right", "swipe_left" -> y = 0f
        }
        return Offset(x.coerceIn(-limit, limit), y.coerceIn(-limit, limit))
    }

    fun decide(value: Offset): String? {
        val x = value.x
        val y = value.y
        return when (gesture) {
            "swipe_up_only" -> if (-y >= threshold) "answer" else null
            "swipe_up" -> when {
                -y >= threshold -> "answer"
                y >= threshold -> "decline"
                else -> null
            }
            "swipe_right" -> when {
                x >= threshold -> "answer"
                -x >= threshold -> "decline"
                else -> null
            }
            "swipe_left" -> when {
                -x >= threshold -> "answer"
                x >= threshold -> "decline"
                else -> null
            }
            "swipe_any" -> if (abs(x) >= abs(y)) {
                when {
                    x >= threshold -> "answer"
                    -x >= threshold -> "decline"
                    else -> null
                }
            } else {
                when {
                    -y >= threshold -> "answer"
                    y >= threshold -> "decline"
                    else -> null
                }
            }
            else -> null
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(stageHeight)
                .pointerInput(gesture) {
                    var lastDecision: String? = null
                    fun tick() {
                        try {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        } catch (_: Exception) {
                        }
                    }
                    detectDragGestures(
                        onDragStart = {
                            if (handled) return@detectDragGestures
                            dragging = true
                            lastDecision = null
                            scope.launch { offset.stop() }
                        },
                        onDragCancel = {
                            dragging = false
                            lastDecision = null
                            if (handled) return@detectDragGestures
                            scope.launch {
                                offset.animateTo(
                                    Offset.Zero,
                                    spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
                                )
                            }
                        },
                        onDragEnd = {
                            dragging = false
                            lastDecision = null
                            if (handled) return@detectDragGestures
                            val decision = decide(offset.value)
                            if (decision == null) {
                                scope.launch {
                                    offset.animateTo(
                                        Offset.Zero,
                                        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
                                    )
                                }
                            } else {
                                handled = true
                                tick()
                                val start = offset.value
                                val target = when (gesture) {
                                    "swipe_up", "swipe_up_only" -> Offset(0f, -limit)
                                    "swipe_right" -> Offset(limit, 0f)
                                    "swipe_left" -> Offset(-limit, 0f)
                                    else -> if (abs(start.x) >= abs(start.y)) {
                                        Offset(if (start.x >= 0) limit else -limit, 0f)
                                    } else {
                                        Offset(0f, if (start.y <= 0) -limit else limit)
                                    }
                                }
                                scope.launch {
                                    offset.animateTo(target, tween(130, easing = FastOutSlowInEasing))
                                    if (decision == "answer") onAnswer() else onDecline()
                                }
                            }
                        },
                        onDrag = { change, dragAmount ->
                            if (handled) return@detectDragGestures
                            change.consume()
                            scope.launch {
                                val next = clampDrag(offset.value, dragAmount)
                                offset.snapTo(next)
                                val d = decide(next)
                                if (d != lastDecision) {
                                    lastDecision = d
                                    if (d != null) tick()
                                }
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            // Open, atmospheric radial glow (no rectangular panel): follows the drag colour.
            Box(
                modifier = Modifier
                    .size(272.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                knobMain.copy(alpha = 0.20f + 0.22f * maxOf(answerEmphasis, declineEmphasis)),
                                Color.Transparent
                            )
                        ),
                        CircleShape
                    )
            )
            when (gesture) {
                "swipe_up" -> {
                    GestureHintChip(
                        "↑  Swipe up to answer",
                        PickupAnswerGreen,
                        Modifier.align(Alignment.TopCenter).padding(top = 6.dp),
                        emphasis = topEmphasis,
                        alpha = hintAlpha
                    )
                    GestureHintChip(
                        "↓  Swipe down to decline",
                        PickupDeclineRed,
                        Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp),
                        emphasis = bottomEmphasis,
                        alpha = hintAlpha
                    )
                }
                "swipe_up_only" -> {
                    GestureHintChip(
                        "↑  Slide up to answer",
                        PickupAnswerGreen,
                        Modifier.align(Alignment.TopCenter).padding(top = 6.dp),
                        emphasis = topEmphasis,
                        alpha = hintAlpha
                    )
                }
                "swipe_right" -> {
                    GestureHintChip(
                        "←  Decline",
                        PickupDeclineRed,
                        Modifier.align(Alignment.CenterStart).padding(start = 4.dp),
                        compact = true,
                        emphasis = startEmphasis,
                        alpha = hintAlpha
                    )
                    GestureHintChip(
                        "Answer  →",
                        PickupAnswerGreen,
                        Modifier.align(Alignment.CenterEnd).padding(end = 4.dp),
                        compact = true,
                        emphasis = endEmphasis,
                        alpha = hintAlpha
                    )
                }
                "swipe_left" -> {
                    GestureHintChip(
                        "←  Answer",
                        PickupAnswerGreen,
                        Modifier.align(Alignment.CenterStart).padding(start = 4.dp),
                        compact = true,
                        emphasis = startEmphasis,
                        alpha = hintAlpha
                    )
                    GestureHintChip(
                        "Decline  →",
                        PickupDeclineRed,
                        Modifier.align(Alignment.CenterEnd).padding(end = 4.dp),
                        compact = true,
                        emphasis = endEmphasis,
                        alpha = hintAlpha
                    )
                }
                "swipe_any" -> {
                    GestureHintChip(
                        "↑  Answer",
                        PickupAnswerGreen,
                        Modifier.align(Alignment.TopCenter).padding(top = 6.dp),
                        emphasis = topEmphasis,
                        alpha = hintAlpha
                    )
                    GestureHintChip(
                        "↓  Decline",
                        PickupDeclineRed,
                        Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp),
                        emphasis = bottomEmphasis,
                        alpha = hintAlpha
                    )
                    GestureHintChip(
                        "←  Decline",
                        PickupDeclineRed,
                        Modifier.align(Alignment.CenterStart).padding(start = 4.dp),
                        compact = true,
                        emphasis = startEmphasis,
                        alpha = hintAlpha
                    )
                    GestureHintChip(
                        "Answer  →",
                        PickupAnswerGreen,
                        Modifier.align(Alignment.CenterEnd).padding(end = 4.dp),
                        compact = true,
                        emphasis = endEmphasis,
                        alpha = hintAlpha
                    )
                }
            }
            Box(
                modifier = Modifier
                    .offset { IntOffset(shownOffset.x.roundToInt(), shownOffset.y.roundToInt()) }
                    .graphicsLayer {
                        scaleX = knobScale
                        scaleY = knobScale
                    },
                contentAlignment = Alignment.Center
            ) {
                // Soft outer halo ring.
                Box(
                    Modifier
                        .size(108.dp)
                        .clip(CircleShape)
                        .background(knobMain.copy(alpha = 0.12f + 0.12f * progress))
                        .border(1.dp, Color.White.copy(alpha = 0.26f), CircleShape)
                )
                // Expanding pulse ring.
                Box(
                    Modifier
                        .size(88.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(knobMain.copy(alpha = pulseAlpha))
                )
                // Glossy colour-shifting geo orb.
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .shadow(
                            elevation = 20.dp,
                            shape = CircleShape,
                            ambientColor = knobMain.copy(alpha = 0.62f),
                            spotColor = knobDeep.copy(alpha = 0.85f)
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(listOf(knobLight, knobMain, knobDeep)),
                            CircleShape
                        )
                        .border(
                            width = 1.5.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.86f),
                                    Color.White.copy(alpha = 0.16f),
                                    knobDeep.copy(alpha = 0.55f)
                                )
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 4.dp)
                            .size(width = 50.dp, height = 22.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                    )
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .border(1.dp, Color.White.copy(alpha = 0.26f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painterResource(
                                if (declineEmphasis >= 0.45f) R.drawable.ic_call_end else R.drawable.ic_call
                            ),
                            contentDescription = if (declineEmphasis >= 0.45f) "Decline" else "Answer",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
        }
        if (isUpOnly) {
            Spacer(Modifier.height(4.dp))
            GestureDeclinePill(onClick = onDecline)
        }
    }
}

/** Glass hint chip used on the gesture stage; fades away while dragging so nothing overlaps the orb. */
@Composable
private fun GestureHintChip(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    emphasis: Float = 0f,
    alpha: Float = 1f
) {
    val shape = RoundedCornerShape(50)
    val e = emphasis.coerceIn(0f, 1f)
    val deep = lerp(color, Color.Black, 0.28f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .graphicsLayer {
                this.alpha = alpha
                val s = 1f + 0.05f * e
                scaleX = s
                scaleY = s
            }
            .shadow(
                elevation = (if (compact) 3.dp else 6.dp) + 5.dp * e,
                shape = shape,
                ambientColor = color.copy(alpha = 0.55f + 0.30f * e),
                spotColor = color.copy(alpha = 0.65f + 0.30f * e)
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.22f),
                        Color.Transparent
                    )
                ),
                shape
            )
            .background(
                Brush.verticalGradient(
                    listOf(
                        color.copy(alpha = 0.52f + 0.24f * e),
                        deep.copy(alpha = 0.50f + 0.22f * e)
                    )
                ),
                shape
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.78f),
                        color.copy(alpha = 0.55f + 0.35f * e),
                        Color.White.copy(alpha = 0.22f)
                    )
                ),
                shape = shape
            )
            .padding(horizontal = if (compact) 12.dp else 14.dp, vertical = if (compact) 7.dp else 8.dp)
    ) {
        if (!compact) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(lerp(color, Color.White, 0.60f))
            )
            Spacer(Modifier.width(7.dp))
        }
        Text(
            text = text,
            color = Color.White,
            fontSize = if (compact) 12.sp else 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

/** Glossy red Decline pill used by the Slide up + Decline hybrid gesture. */
@Composable
private fun GestureDeclinePill(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(pressed) {
        if (pressed) {
            try {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            } catch (_: Exception) {
            }
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "declinePillScale"
    )
    val shape = RoundedCornerShape(50)
    val indication = LocalIndication.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .height(48.dp)
            .widthIn(min = 132.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (pressed) 6.dp else 14.dp,
                shape = shape,
                ambientColor = PickupDeclineRed.copy(alpha = 0.55f),
                spotColor = PickupDeclineDeep.copy(alpha = 0.75f)
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(PickupDeclineLight, PickupDeclineRed, PickupDeclineDeep)
                ),
                shape
            )
            .border(
                width = 1.5.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.82f),
                        Color.White.copy(alpha = 0.16f),
                        PickupDeclineDeep.copy(alpha = 0.55f)
                    )
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interaction,
                indication = indication,
                onClick = onClick
            )
            .padding(horizontal = 22.dp)
    ) {
        Icon(
            painterResource(R.drawable.ic_call_end),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(21.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "Decline",
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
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
    val haloScale by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.10f,
        animationSpec = infiniteRepeatable(animation = tween(1400), repeatMode = RepeatMode.Reverse),
        label = "auraScale"
    )
    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(92.dp)
                .graphicsLayer {
                    scaleX = haloScale
                    scaleY = haloScale
                }
                .background(color.copy(alpha = alpha * 0.35f), CircleShape)
        )
        CallCircleButton(iconRes = iconRes, label = label, background = color, size = 66.dp, onClick = onClick)
    }
}

@Composable
private fun BannerButton(iconRes: Int, label: String, color: Color, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(pressed) {
        if (pressed) {
            try {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            } catch (_: Exception) {
            }
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "bannerButtonScale"
    )
    val container by animateColorAsState(
        targetValue = if (pressed) color.copy(alpha = 0.34f) else color.copy(alpha = 0.16f),
        animationSpec = tween(150),
        label = "bannerButtonTint"
    )
    val indication = LocalIndication.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .background(container, CircleShape)
                .background(Color.White.copy(alpha = 0.08f), CircleShape)
                .border(
                    width = 1.2.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.60f),
                            color.copy(alpha = 0.25f),
                            Color.White.copy(alpha = 0.20f)
                        )
                    ),
                    shape = CircleShape
                )
                .clickable(
                    interactionSource = interaction,
                    indication = indication,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(iconRes), contentDescription = label, tint = color, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(label, color = color, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SmallGlassButton(iconRes: Int, label: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(pressed) {
        if (pressed) {
            try {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            } catch (_: Exception) {
            }
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "glassButtonScale"
    )
    val rim by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = tween(160),
        label = "glassButtonRim"
    )
    val indication = LocalIndication.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(88.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interaction,
                indication = indication,
                onClick = onClick
            )
            .padding(vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = Color.White.copy(alpha = 0.25f + 0.25f * rim),
                    spotColor = Color.Black.copy(alpha = 0.35f)
                )
                .clip(CircleShape)
                .liquidGlassSurface(
                    CircleShape,
                    alpha = 0.20f + 0.10f * rim,
                    borderAlpha = 0.62f + 0.25f * rim,
                    borderWidth = 1.2.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(iconRes), contentDescription = label, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(6.dp))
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
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(pressed) {
        if (pressed) {
            try {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            } catch (_: Exception) {
            }
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "callButtonScale"
    )
    val tint by animateColorAsState(
        targetValue = if (pressed) lerp(background, Color.White, 0.20f) else background,
        animationSpec = tween(150),
        label = "callButtonTint"
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(88.dp)) {
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .shadow(
                    elevation = if (pressed) 6.dp else 16.dp,
                    shape = CircleShape,
                    ambientColor = tint.copy(alpha = 0.55f),
                    spotColor = tint.copy(alpha = 0.70f)
                )
                .clip(CircleShape)
                .liquidColorFill(tint, CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.22f),
                            Color.Transparent,
                            Color.Transparent
                        )
                    ),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            IconButton(
                onClick = onClick,
                interactionSource = interaction,
                modifier = Modifier.fillMaxSize()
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
private fun CallPhotoRing(
    name: String?,
    number: String,
    contactId: Long,
    size: Dp,
    pulse: Boolean
) {
    val transition = rememberInfiniteTransition(label = "photoRing")
    val ringScale by transition.animateFloat(
        initialValue = 1f,
        targetValue = if (pulse) 1.06f else 1.015f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (pulse) 900 else 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ringScale"
    )
    val ringAlpha by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(animation = tween(2200), repeatMode = RepeatMode.Reverse),
        label = "ringAlpha"
    )
    val rippleTransition = rememberInfiniteTransition(label = "photoRingRipple")
    val rippleScale by rippleTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.28f,
        animationSpec = infiniteRepeatable(animation = tween(1700, easing = FastOutSlowInEasing), repeatMode = RepeatMode.Restart),
        label = "ringRippleScale"
    )
    val rippleAlpha by rippleTransition.animateFloat(
        initialValue = 0.38f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(animation = tween(1700, easing = FastOutSlowInEasing), repeatMode = RepeatMode.Restart),
        label = "ringRippleAlpha"
    )
    Box(
        modifier = Modifier.size(size * 1.78f),
        contentAlignment = Alignment.Center
    ) {
        if (pulse) {
            // Hero ripple ring while the call is ringing (no layout shift: drawn inside the ring box).
            Box(
                modifier = Modifier
                    .size(size * 1.62f)
                    .graphicsLayer {
                        scaleX = rippleScale
                        scaleY = rippleScale
                        alpha = rippleAlpha
                    }
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(1.5.dp, Color.White.copy(alpha = 0.38f), CircleShape)
            )
        }
        Box(
            modifier = Modifier
                .size(size * 1.70f)
                .graphicsLayer {
                    scaleX = ringScale
                    scaleY = ringScale
                    this.alpha = ringAlpha
                }
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.07f))
                .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
        )
        Box(
            modifier = Modifier
                .size(size * 1.38f)
                .graphicsLayer {
                    scaleX = ringScale
                    scaleY = ringScale
                }
                .clip(CircleShape)
                .background(Color(0xFF8DBBFF).copy(alpha = 0.30f))
                .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
        )
        Box(
            modifier = Modifier
                .size(size * 1.12f)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.16f))
        )
        Box(
            modifier = Modifier
                .size(size)
                .shadow(12.dp, CircleShape, clip = false)
                .clip(CircleShape)
                .border(2.5.dp, Color.White.copy(alpha = 0.92f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            ContactAvatar(
                name = name,
                number = number,
                contactId = contactId,
                size = size
            )
        }
    }
}

@Composable
private fun GlassCircleButton(
    @DrawableRes iconRes: Int,
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.18f))
            .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painterResource(iconRes),
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )
    }
}

/** Shared press interaction: light haptic tick on press + pressed-state flag for scale/rim animations. */
@Composable
private fun rememberPressInteraction(): Pair<MutableInteractionSource, Boolean> {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(pressed) {
        if (pressed) {
            try {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            } catch (_: Exception) {
            }
        }
    }
    return interaction to pressed
}

/** 0 → 1 ripple progress triggered by a press: expands and fades like a liquid-glass drop. */
@Composable
private fun rememberRippleProgress(pressed: Boolean): Float {
    val ripple = remember { Animatable(0f) }
    LaunchedEffect(pressed) {
        if (pressed) {
            ripple.snapTo(0f)
            ripple.animateTo(1f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
        } else {
            ripple.snapTo(0f)
        }
    }
    return ripple.value
}

/** Draws an expanding white radial ripple inside the current clipped bounds. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPressRipple(progress: Float) {
    if (progress <= 0f || progress >= 1f) return
    val radius = size.minDimension * 0.25f + size.maxDimension * 0.65f * progress
    val alpha = (1f - progress) * 0.42f
    if (alpha <= 0.01f) return
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = alpha), Color.Transparent),
            center = center,
            radius = radius.coerceAtLeast(1f)
        )
    )
}

@Composable
private fun GlassPillButton(
    @DrawableRes iconRes: Int,
    label: String,
    active: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val (interaction, pressed) = rememberPressInteraction()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "glassPillScale"
    )
    val press by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = tween(140),
        label = "glassPillPress"
    )
    val ripple = rememberRippleProgress(pressed)
    val shape = RoundedCornerShape(22.dp)
    val indication = LocalIndication.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .shadow(
                    elevation = if (pressed) 4.dp else 10.dp,
                    shape = shape,
                    ambientColor = Color.White.copy(alpha = 0.20f + 0.25f * press),
                    spotColor = Color.Black.copy(alpha = 0.30f)
                )
                .clip(shape)
                .background(if (active) Color.White else Color.White.copy(alpha = 0.16f), shape)
                .liquidGlassSurface(
                    shape,
                    alpha = if (active) 0f else 0.16f + 0.14f * press,
                    borderAlpha = if (active) 0f else 0.46f + 0.38f * press,
                    borderWidth = 1.2.dp
                )
                .drawWithContent {
                    drawPressRipple(ripple)
                    drawContent()
                }
                .clickable(
                    interactionSource = interaction,
                    indication = indication,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(iconRes),
                contentDescription = label,
                tint = if (active) Color(0xFF1C5FD6) else Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            label,
            color = Color.White.copy(alpha = 0.95f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun CompactGlassButton(
    @DrawableRes iconRes: Int,
    label: String,
    active: Boolean = false,
    enabled: Boolean = true,
    activeTint: Color = Color(0xFF1C5FD6),
    onClick: () -> Unit
) {
    val (interaction, pressed) = rememberPressInteraction()
    val effectivePressed = pressed && enabled
    val scale by animateFloatAsState(
        targetValue = if (effectivePressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "compactGlassScale"
    )
    val press by animateFloatAsState(
        targetValue = if (effectivePressed) 1f else 0f,
        animationSpec = tween(140),
        label = "compactGlassPress"
    )
    val ripple = rememberRippleProgress(effectivePressed)
    val indication = LocalIndication.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(58.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .shadow(
                    elevation = if (effectivePressed) 3.dp else 8.dp,
                    shape = CircleShape,
                    ambientColor = Color.White.copy(alpha = 0.18f + 0.25f * press),
                    spotColor = Color.Black.copy(alpha = 0.28f)
                )
                .clip(CircleShape)
                .background(if (active) Color.White else Color.White.copy(alpha = 0.14f), CircleShape)
                .liquidGlassSurface(
                    CircleShape,
                    alpha = if (active) 0f else 0.15f + 0.14f * press,
                    borderAlpha = if (active) 0f else 0.46f + 0.38f * press,
                    borderWidth = 1.1.dp
                )
                .drawWithContent {
                    drawPressRipple(ripple)
                    drawContent()
                }
                .clickable(
                    enabled = enabled,
                    interactionSource = interaction,
                    indication = indication,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(iconRes),
                contentDescription = label,
                tint = when {
                    !enabled -> Color.White.copy(alpha = 0.35f)
                    active -> activeTint
                    else -> Color.White
                },
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            color = if (enabled) Color.White.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.4f),
            fontSize = 10.sp,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun EndCallPill(onClick: () -> Unit) {
    val (interaction, pressed) = rememberPressInteraction()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "endCallScale"
    )
    val ripple = rememberRippleProgress(pressed)
    val shape = RoundedCornerShape(50)
    val indication = LocalIndication.current
    Box(
        modifier = Modifier
            .width(104.dp)
            .height(50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (pressed) 5.dp else 12.dp,
                shape = shape,
                ambientColor = CallRed.copy(alpha = 0.65f),
                spotColor = CallRed.copy(alpha = 0.80f)
            )
            .clip(shape)
            .liquidColorFill(CallRed, shape, borderWidth = 1.3.dp)
            .drawWithContent {
                drawPressRipple(ripple)
                drawContent()
            }
            .clickable(
                interactionSource = interaction,
                indication = indication,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painterResource(R.drawable.ic_call_end),
            contentDescription = "End call",
            tint = Color.White,
            modifier = Modifier.size(25.dp)
        )
    }
}

@Composable
private fun PendingCallControls(onEnd: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        EndCallPill(onClick = onEnd)
    }
}

@Composable
private fun ActiveCallControls(
    current: InCallManager.CallUiState,
    resolved: ResolvedCall,
    showMore: Boolean,
    recording: Boolean,
    onToggleRecord: () -> Unit,
    onToggleMore: () -> Unit,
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
        AnimatedVisibility(
            visible = showMore,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            val density = LocalDensity.current
            val collapseThreshold = with(density) { 42.dp.toPx() }
            val haptics = LocalHapticFeedback.current
            var dragTotal by remember { mutableStateOf(0f) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(showMore) {
                        detectVerticalDragGestures(
                            onDragStart = { dragTotal = 0f },
                            onDragCancel = { dragTotal = 0f },
                            onDragEnd = { dragTotal = 0f },
                            onVerticalDrag = { change, dragAmount ->
                                if (dragAmount > 0f) {
                                    change.consume()
                                    dragTotal += dragAmount
                                    if (dragTotal >= collapseThreshold) {
                                        dragTotal = 0f
                                        try {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        } catch (_: Exception) {
                                        }
                                        onToggleMore()
                                    }
                                }
                            }
                        )
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Swipe the expanded More row down to close it (handle bar is a visual hint).
                Box(
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .width(34.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.45f))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                    CompactGlassButton(
                        iconRes = R.drawable.ic_pause,
                        label = if (current.isHeld) "Resume" else "Hold",
                        active = current.isHeld,
                        enabled = canHold,
                        onClick = onHold
                    )
                    CompactGlassButton(
                        iconRes = R.drawable.ic_add_call,
                        label = "Add call",
                        enabled = current.canAddCall,
                        onClick = onAddCall
                    )
                    if (resolved.showAddNotes) {
                        CompactGlassButton(
                            iconRes = R.drawable.ic_notes,
                            label = "Note",
                            onClick = onNote
                        )
                    }
                    CompactGlassButton(
                        iconRes = R.drawable.ic_record,
                        label = if (recording) "Stop" else "Record",
                        active = recording,
                        enabled = recording || current.isActive,
                        activeTint = CallRed,
                        onClick = onToggleRecord
                    )
                    if (current.callCount > 1) {
                        CompactGlassButton(
                            iconRes = R.drawable.ic_swap_calls,
                            label = "Swap",
                            enabled = !current.isConference,
                            onClick = onSwap
                        )
                    }
                    if (current.canMerge) {
                        CompactGlassButton(
                            iconRes = R.drawable.ic_call_merge,
                            label = "Merge",
                            onClick = onMerge
                        )
                    }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            GlassPillButton(
                iconRes = if (current.isMuted) R.drawable.ic_mic_off else R.drawable.ic_mic,
                label = if (current.isMuted) "Unmute" else "Mute",
                active = current.isMuted,
                modifier = Modifier.weight(1f),
                onClick = onMute
            )
            GlassPillButton(
                iconRes = R.drawable.ic_dialpad,
                label = "Keypad",
                modifier = Modifier.weight(1f),
                onClick = onDtmf
            )
            GlassPillButton(
                iconRes = R.drawable.ic_volume_up,
                label = "Speaker",
                active = current.isSpeaker,
                modifier = Modifier.weight(1f),
                onClick = onSpeaker
            )
            GlassPillButton(
                iconRes = if (showMore) R.drawable.ic_expand_more_22px else R.drawable.ic_more_horiz,
                label = if (showMore) "Less" else "More",
                active = showMore,
                modifier = Modifier.weight(1f),
                onClick = onToggleMore
            )
        }
        Spacer(Modifier.height(18.dp))
        EndCallPill(onClick = onEnd)
        if (current.callCount > 1) {
            Spacer(Modifier.height(2.dp))
            TextButton(onClick = onEndAll) {
                Text("End all calls", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun InCallKeypadSheet(
    displayNumber: String,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onClose: () -> Unit,
    onEnd: () -> Unit,
    onSpeaker: () -> Unit,
    speakerOn: Boolean,
    pad: AppCustomSettings,
    modifier: Modifier = Modifier
) {
    val systemDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val accent = MaterialTheme.colorScheme.primary
    val palette = dialPadPalette(pad.dialPadBackground, systemDark, accent)
    val dark = palette.dark
    val sheetBg = palette.card
    val keyBg = palette.suggestionChip
    val digitColor = palette.digit
    val letterColor = palette.letter
    val subtle = palette.subtle
    val visual = dialPadKeyVisual(pad.dialPadKeyStyle, dark, palette)
    val (digitFontFamily, digitFontWeight) = dialPadDigitFont(pad.dialPadFont)
    val keySize = pad.dialPadKeySize.coerceIn(52, 64)
    val digitSize = pad.dialPadDigitSize.coerceIn(18, 30)
    val letterSize = pad.dialPadLetterSize.coerceIn(8, 16)
    val rowGap = pad.dialPadGap.coerceIn(4, 12)
    val columnGap = pad.dialPadColumnGap.coerceIn(4, 14)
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
        Triple("0", "", ""),
        Triple("#", "", "")
    )
    val keyShape = dialPadShapeFor(pad.dialPadShape, keySize.toFloat(), pad.dialPadCorner)
    val sheetInteraction = remember { MutableInteractionSource() }
    val maxSheetHeight = (LocalConfiguration.current.screenHeightDp - 32).coerceAtLeast(240).dp
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = maxSheetHeight),
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        color = sheetBg,
        shadowElevation = 18.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(interactionSource = sheetInteraction, indication = null) {}
                .background(Brush.verticalGradient(listOf(palette.top, palette.bottom)))
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 10.dp, bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(palette.suggestionChip)
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.ic_close),
                        contentDescription = "Close keypad",
                        tint = subtle,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        displayNumber,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = digitColor,
                        letterSpacing = 0.4.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.size(34.dp))
            }
            Spacer(Modifier.height(6.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(rowGap.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                keys.chunked(3).forEach { rowKeys ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(columnGap.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        rowKeys.forEach { (digit, letters, badge) ->
                            Box(
                                modifier = Modifier.shadow(
                                    elevation = visual.shadowElevation,
                                    shape = keyShape,
                                    clip = false
                                )
                            ) {
                                DialpadKey(
                                    digit = digit,
                                    letters = letters,
                                    badge = badge,
                                    digitColor = digitColor,
                                    letterColor = letterColor,
                                    accentColor = accent,
                                    keyColor = visual.keyColor,
                                    size = keySize.dp,
                                    digitSize = digitSize,
                                    shape = keyShape,
                                    showLetters = pad.dialPadShowLetters,
                                    haptic = pad.dialPadHaptic,
                                    letterSize = letterSize,
                                    borderColor = visual.borderColor,
                                    digitFontFamily = digitFontFamily,
                                    digitFontWeight = digitFontWeight,
                                    onClick = { onDigit(digit) },
                                    onLongClick = { onDigit(digit) }
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(26.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(keyBg)
                        .clickable(onClick = onBackspace),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.ic_round_backspace_24),
                        contentDescription = "Delete digit",
                        tint = subtle,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .width(96.dp)
                        .height(46.dp)
                        .shadow(8.dp, RoundedCornerShape(50), clip = false)
                        .clip(RoundedCornerShape(50))
                        .background(CallRed)
                        .clickable(onClick = onEnd),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.ic_call_end),
                        contentDescription = "End call",
                        tint = Color.White,
                        modifier = Modifier.size(23.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(if (speakerOn) accent else keyBg)
                        .clickable(onClick = onSpeaker),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.ic_volume_up),
                        contentDescription = if (speakerOn) "Speaker on" else "Speaker",
                        tint = if (speakerOn) MaterialTheme.colorScheme.onPrimary else subtle,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

// ---- In-call dialogs -----------------------------------------------------

@Composable
private fun RejectMessageDialog(onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val messages = remember {
        try {
            val saved = CustomizationStore(context).load().settings.quickRejectMessages
            CustomizationStore.resolveQuickRejectMessages(saved)
        } catch (_: Exception) {
            CustomizationStore.DEFAULT_QUICK_REJECT_MESSAGES
        }
    }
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
