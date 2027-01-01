package com.danish.opendial.call

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.DisconnectCause
import android.telecom.TelecomManager
import android.telephony.PhoneNumberUtils
import android.telephony.TelephonyManager
import com.danish.opendial.data.ContactsRepository
import com.danish.opendial.data.CustomizationStore
import com.danish.opendial.data.PrefsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Bridges Telecom's Call objects (which are not Compose-friendly) to a single
 * observable UI state. All mutations happen on the main thread.
 */
object InCallManager {

    data class CallUiState(
        val number: String,
        val displayName: String?,
        val state: Int,
        val direction: Int,
        val isMuted: Boolean,
        val isSpeaker: Boolean,
        val activeSinceMillis: Long?,
        val callCount: Int = 1,
        val isConference: Boolean = false,
        val canMerge: Boolean = false,
        val canAddCall: Boolean = true,
        val isBluetooth: Boolean = false,
        val simLabel: String? = null,
        val isWiredHeadset: Boolean = false
    ) {
        val isRinging: Boolean get() = state == Call.STATE_RINGING || state == Call.STATE_SIMULATED_RINGING
        val isActive: Boolean get() = state == Call.STATE_ACTIVE
        val isHeld: Boolean get() = state == Call.STATE_HOLDING
        val isIncoming: Boolean get() = direction == Call.Details.DIRECTION_INCOMING
        val isOutgoing: Boolean get() = direction == Call.Details.DIRECTION_OUTGOING
        val isDialing: Boolean get() = state == Call.STATE_NEW ||
            state == Call.STATE_DIALING ||
            state == Call.STATE_CONNECTING ||
            state == Call.STATE_SELECT_PHONE_ACCOUNT
    }

    private val _state = MutableStateFlow<CallUiState?>(null)
    val state: StateFlow<CallUiState?> = _state.asStateFlow()

    /** A call requested from inside OpenDial while Telecom has not bound/reported it yet. */
    data class PendingCall(val number: String, val startedAt: Long)

    private val _pending = MutableStateFlow<PendingCall?>(null)
    val pending: StateFlow<PendingCall?> = _pending.asStateFlow()

    /** Summary of the call that just ended (beta: optional call-ended summary card). */
    data class EndedCallSummary(
        val number: String,
        val displayName: String?,
        val isIncoming: Boolean,
        val wasConnected: Boolean,
        val durationSeconds: Long,
        val timestampMillis: Long,
        val recordingPath: String?
    )

    private val _lastEnded = MutableStateFlow<EndedCallSummary?>(null)
    val lastEnded: StateFlow<EndedCallSummary?> = _lastEnded.asStateFlow()

    fun clearLastEnded() {
        _lastEnded.value = null
    }

    private val calls = mutableListOf<Call>()
    private val callbacks = mutableMapOf<Call, Call.Callback>()
    private val everActiveCalls = mutableSetOf<Call>()
    private val activeSinceByCall = mutableMapOf<Call, Long>()
    private val resolvedNames = mutableMapOf<String, String>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var service: OpenDialInCallService? = null
    private var appContext: Context? = null
    private var isMuted = false
    private var speakerOn = false
    private var bluetoothOn = false
    private var wiredHeadsetOn = false
    private var lastAttemptedCall: Call? = null
    private var vibratedConnectFor = mutableSetOf<Call>()
    private var autoCompletedCallbackCalls = mutableSetOf<Call>()
    private var callLimitTargetCall: Call? = null
    private var callLimitGeneration = 0L
    private var callLimitWarnRunnable: Runnable? = null
    private var callLimitHangupRunnable: Runnable? = null
    private val callLimitElapsedMsByCall = mutableMapOf<Call, Long>()
    private var callLimitActiveStartElapsedMs = 0L

    fun bindService(service: OpenDialInCallService) {
        this.service = service
        appContext = service.applicationContext
    }

    fun onServiceDestroyed(service: OpenDialInCallService) {
        if (this.service !== service) return
        cancelCallLimitTimers()
        callLimitElapsedMsByCall.clear()
        calls.forEach { call ->
            callbacks.remove(call)?.let { cb ->
                try {
                    call.unregisterCallback(cb)
                } catch (_: Exception) {
                }
            }
        }
        calls.clear()
        callbacks.clear()
        everActiveCalls.clear()
        activeSinceByCall.clear()
        vibratedConnectFor.clear()
        autoCompletedCallbackCalls.clear()
        resolvedNames.clear()
        isMuted = false
        speakerOn = false
        bluetoothOn = false
        wiredHeadsetOn = false
        lastAttemptedCall = null
        this.service = null
        _pending.value = null
        _state.value = null
        CallRecorder.stopIfRecording()
    }

    fun activeCallKey(): String? = primaryCall()?.let { System.identityHashCode(it).toString() }

    fun addCall(call: Call) {
        if (calls.any { it === call }) return
        val freshSession = calls.isEmpty()
        calls.add(call)
        if (freshSession) {
            _lastEnded.value = null
            everActiveCalls.clear()
            activeSinceByCall.clear()
            vibratedConnectFor.clear()
            autoCompletedCallbackCalls.clear()
            resolvedNames.clear()
            lastAttemptedCall = null
        }
        val callback = object : Call.Callback() {
            override fun onStateChanged(call: Call, state: Int) {
                if (state == Call.STATE_ACTIVE || state == Call.STATE_HOLDING) {
                    everActiveCalls.add(call)
                }
                publish()
            }

            override fun onDetailsChanged(call: Call, details: Call.Details?) {
                val st = details?.state
                if (st == Call.STATE_ACTIVE || st == Call.STATE_HOLDING) {
                    everActiveCalls.add(call)
                }
                publish()
            }
        }
        callbacks[call] = callback
        call.registerCallback(callback, mainHandler)
        if (calls.size == 1) {
            isMuted = false
            speakerOn = false
            bluetoothOn = false
            wiredHeadsetOn = false
        }
        publish()
    }

    fun removeCall(call: Call) {
        val details = detailsOf(call)
        val causeCode = details?.disconnectCause?.code
        val wasCallActive = everActiveCalls.remove(call)
        val startedAt = activeSinceByCall.remove(call)
        vibratedConnectFor.remove(call)
        autoCompletedCallbackCalls.remove(call)
        if (lastAttemptedCall === call) lastAttemptedCall = null
        if (callLimitTargetCall === call) cancelCallLimitTimers(clearElapsedFor = call)
        else callLimitElapsedMsByCall.remove(call)

        val callIsIncoming = directionOf(details) == Call.Details.DIRECTION_INCOMING
        val callIsOutgoing = directionOf(details) == Call.Details.DIRECTION_OUTGOING
        val callRawNumber = numberOf(details)
        val callId = System.identityHashCode(call).toString()

        callbacks.remove(call)?.let { cb ->
            try {
                call.unregisterCallback(cb)
            } catch (_: Exception) {
            }
        }
        val ended = _state.value
        calls.remove(call)

        // Check missed call PER removed call using a strict DisconnectCause.MISSED allowlist.
        val ctxForMissed = appContext
        if (ctxForMissed != null && callIsIncoming && !wasCallActive && causeCode == DisconnectCause.MISSED) {
            val resolvedLabel = resolvedNames[callRawNumber]?.takeIf { it.isNotBlank() }
                ?: ended?.takeIf { it.number == callRawNumber }?.displayName?.takeIf { it.isNotBlank() }
                ?: details?.callerDisplayName?.takeIf { it.isNotBlank() }
            MissedCallNotifier.show(ctxForMissed, callRawNumber, resolvedLabel)
        }

        if (calls.isEmpty()) {
            cancelCallLimitTimers()
            val now = System.currentTimeMillis()
            val wasConnected = startedAt != null || wasCallActive
            val ctx = appContext
            if (wasConnected && ctx != null) {
                scope.launch {
                    try {
                        if (PrefsStore(ctx).getUiPrefs().vibrateOnDisconnect) {
                            vibratePattern(ctx, longArrayOf(0L, 45L, 50L, 45L))
                        }
                    } catch (_: Exception) {
                    }
                }
            }
            val durationSeconds = if (startedAt != null) {
                ((now - startedAt) / 1000L).coerceAtLeast(0L)
            } else {
                0L
            }
            val savedRecording = CallRecorder.stopIfRecording()
            val redialNumber = callRawNumber.takeIf { it.isNotBlank() && it != "Unknown" }
                ?: ended?.number?.takeIf { it.isNotBlank() && it != "Unknown" }
            val wasOutgoing = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                callIsOutgoing
            } else {
                ended?.isOutgoing == true
            }
            if (ctx != null && redialNumber != null && wasOutgoing && !wasConnected &&
                causeCode != null && causeCode in REDIAL_CAUSES
            ) {
                scope.launch {
                    val settings = try {
                        CustomizationStore(ctx).load().settings
                    } catch (_: Exception) {
                        null
                    } ?: return@launch
                    if (!settings.autoRedial) return@launch
                    withContext(Dispatchers.Main) {
                        if (calls.isEmpty()) {
                            CallAutoRedial.schedule(
                                ctx,
                                redialNumber,
                                settings.autoRedialIntervalMs,
                                settings.autoRedialMaxCount
                            )
                        }
                    }
                }
            }
            if (ended != null) {
                _lastEnded.value = EndedCallSummary(
                    number = ended.number.takeIf { it.isNotBlank() } ?: "Unknown",
                    displayName = ended.displayName,
                    isIncoming = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) callIsIncoming else ended.isIncoming,
                    wasConnected = wasConnected,
                    durationSeconds = durationSeconds,
                    timestampMillis = now,
                    recordingPath = savedRecording
                )
            }
            activeSinceByCall.clear()
            isMuted = false
            speakerOn = false
            bluetoothOn = false
            wiredHeadsetOn = false
            lastAttemptedCall = null
            _pending.value = null
            _state.value = null
            service?.onCallStateChanged(null)
        } else {
            CallRecorder.stopIfRecordingForCall(callId)
            publish()
        }
    }

    private fun topLevelCalls(): List<Call> = calls.filter { call ->
        try {
            call.parent == null
        } catch (_: Exception) {
            true
        }
    }

    private fun primaryCall(): Call? {
        val candidates = topLevelCalls().ifEmpty { calls }
        // A waiting call that is ringing takes priority so its answer/decline screen is shown.
        val ringing = candidates.firstOrNull {
            val s = stateOf(it)
            s == Call.STATE_RINGING || s == Call.STATE_SIMULATED_RINGING
        }
        if (ringing != null) return ringing
        val active = candidates.firstOrNull { stateOf(it) == Call.STATE_ACTIVE }
        if (active != null) return active
        val dialing = candidates.firstOrNull {
            val s = stateOf(it)
            s == Call.STATE_NEW || s == Call.STATE_DIALING || s == Call.STATE_CONNECTING ||
                s == Call.STATE_SELECT_PHONE_ACCOUNT
        }
        if (dialing != null) return dialing
        val holding = candidates.firstOrNull { stateOf(it) == Call.STATE_HOLDING }
        if (holding != null) return holding
        return candidates.firstOrNull { stateOf(it) != Call.STATE_DISCONNECTED } ?: candidates.firstOrNull()
    }

    private fun publish() {
        val primary = primaryCall()
        if (primary == null) {
            cancelCallLimitTimers()
            _state.value = null
            service?.onCallStateChanged(null)
            return
        }
        // Telecom has reported the real call; the placeholder is no longer needed.
        _pending.value = null
        val details = detailsOf(primary)
        val state = details?.state ?: Call.STATE_NEW
        val rawNumber = numberOf(details)
        val displayNumber = rawNumber.ifEmpty { "Unknown" }
        if (primary !== lastAttemptedCall) {
            lastAttemptedCall = primary
            CallAutoRedial.onCallAttempted(rawNumber, appContext)
        }
        val isOutgoingOrDialing = directionOf(details) == Call.Details.DIRECTION_OUTGOING ||
            state == Call.STATE_DIALING ||
            state == Call.STATE_CONNECTING ||
            state == Call.STATE_SELECT_PHONE_ACCOUNT
        if (isOutgoingOrDialing && rawNumber.isNotBlank() && autoCompletedCallbackCalls.add(primary)) {
            autoCompleteCallbacks(appContext, rawNumber)
        }

        var name: String? = details?.callerDisplayName?.trim()
            ?.takeIf { it.isNotEmpty() && it != rawNumber }
        if (name == null && rawNumber.isNotEmpty()) {
            if (resolvedNames.containsKey(rawNumber)) {
                name = resolvedNames[rawNumber]?.takeIf { it.isNotBlank() }
            } else {
                resolvedNames[rawNumber] = ""
                resolveName(rawNumber)
            }
        }

        val currentLimitTarget = callLimitTargetCall
        if (currentLimitTarget != null &&
            (calls.none { it === currentLimitTarget } || stateOf(currentLimitTarget) != Call.STATE_ACTIVE)
        ) {
            cancelCallLimitTimers()
        }

        if (state == Call.STATE_ACTIVE) {
            activeSinceByCall.getOrPut(primary) { System.currentTimeMillis() }
            if (directionOf(details) == Call.Details.DIRECTION_OUTGOING && vibratedConnectFor.add(primary)) {
                appContext?.let { ctx ->
                    scope.launch {
                        try {
                            if (PrefsStore(ctx).getUiPrefs().vibrateOnConnect) {
                                vibrateOneShot(ctx, 60L)
                            }
                        } catch (_: Exception) {
                        }
                    }
                }
            }
            if (callLimitTargetCall !== primary) {
                cancelCallLimitTimers()
                scheduleCallLimitIfEnabled(primary, details, rawNumber)
            }
            CallAutoRedial.onCallConnected(appContext, rawNumber)
        } else if (state == Call.STATE_DISCONNECTED || state == Call.STATE_DISCONNECTING) {
            activeSinceByCall.remove(primary)
            if (callLimitTargetCall === primary) cancelCallLimitTimers(clearElapsedFor = primary)
            else callLimitElapsedMsByCall.remove(primary)
        }

        val visibleCalls = topLevelCalls()
        val activeCalls = visibleCalls.count { stateOf(it) != Call.STATE_DISCONNECTED }
        val audioState = try {
            service?.callAudioState
        } catch (_: Exception) {
            null
        }
        if (audioState != null) {
            isMuted = audioState.isMuted
        }
        val route = audioState?.route ?: CallAudioState.ROUTE_EARPIECE
        speakerOn = route == CallAudioState.ROUTE_SPEAKER
        bluetoothOn = route == CallAudioState.ROUTE_BLUETOOTH
        wiredHeadsetOn = route == CallAudioState.ROUTE_WIRED_HEADSET
        val isConference = try {
            ((details?.callProperties ?: 0) and Call.Details.PROPERTY_CONFERENCE) != 0
        } catch (_: Exception) {
            false
        }
        val canMerge = activeCalls >= 2 && !isConference && visibleCalls.any { other ->
            other !== primary && stateOf(other) != Call.STATE_DISCONNECTED
        }
        val canAdd = try {
            service?.canAddCall() ?: true
        } catch (_: Exception) {
            true
        }
        // SIM / phone-account label for the caller card (device dependent; null when unavailable).
        val simLabel = try {
            details?.accountHandle?.let { handle ->
                appContext?.getSystemService(TelecomManager::class.java)
                    ?.getPhoneAccount(handle)?.label?.toString()?.trim()
            }?.takeIf { it.isNotEmpty() }
        } catch (_: Exception) {
            null
        }

        val newState = CallUiState(
            number = displayNumber,
            displayName = name?.takeIf { it.isNotBlank() },
            state = state,
            direction = directionOf(details),
            isMuted = isMuted,
            isSpeaker = speakerOn,
            activeSinceMillis = activeSinceByCall[primary],
            callCount = activeCalls.coerceAtLeast(1),
            isConference = isConference,
            canMerge = canMerge,
            canAddCall = canAdd,
            isBluetooth = bluetoothOn,
            simLabel = simLabel,
            isWiredHeadset = wiredHeadsetOn
        )
        _state.value = newState
        service?.onCallStateChanged(newState)
    }

    private fun resolveName(number: String) {
        val context = appContext ?: return
        scope.launch {
            val name = ContactsRepository.lookupName(context, number)
            withContext(Dispatchers.Main) {
                resolvedNames[number] = name.orEmpty()
                if (calls.isNotEmpty()) publish()
            }
        }
    }

    fun onAudioStateChanged() {
        if (calls.isNotEmpty()) publish()
    }

    fun onMuteStateChanged(muted: Boolean) {
        isMuted = muted
        if (calls.isNotEmpty()) publish()
    }

    fun answer() {
        val call = primaryCall() ?: return
        val st = stateOf(call)
        if (st == Call.STATE_RINGING || st == Call.STATE_SIMULATED_RINGING) {
            try {
                call.answer(0)
            } catch (_: Exception) {
            }
        }
    }

    /** Stops the custom app ringtone (used by Flip to silence). */
    fun silenceRinger() {
        try {
            service?.silenceAppRinger()
        } catch (_: Exception) {
        }
    }

    fun reject() {
        val call = primaryCall() ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                call.reject(Call.REJECT_REASON_DECLINED)
            } else {
                @Suppress("DEPRECATION")
                call.reject(false, null)
            }
        } catch (_: Exception) {
        }
    }

    fun rejectWithMessage(message: String) {
        val call = primaryCall() ?: return
        val st = stateOf(call)
        if (st != Call.STATE_RINGING && st != Call.STATE_SIMULATED_RINGING) return
        try {
            @Suppress("DEPRECATION")
            call.reject(true, message)
        } catch (_: Exception) {
        }
    }

    fun hangup() {
        try {
            primaryCall()?.disconnect()
        } catch (_: Exception) {
        }
    }

    fun hangupAll() {
        calls.toList().forEach { call ->
            try {
                if (stateOf(call) != Call.STATE_DISCONNECTED) call.disconnect()
            } catch (_: Exception) {
            }
        }
    }

    fun toggleHold() {
        val call = primaryCall() ?: return
        try {
            when (stateOf(call)) {
                Call.STATE_ACTIVE -> call.hold()
                Call.STATE_HOLDING -> call.unhold()
            }
        } catch (_: Exception) {
        }
    }

    fun toggleMute() {
        val svc = service ?: return
        if (calls.isEmpty()) return
        isMuted = !isMuted
        try {
            svc.setMuted(isMuted)
        } catch (_: Exception) {
        }
        publish()
    }

    fun toggleSpeaker() {
        val svc = service ?: return
        if (calls.isEmpty()) return
        val audioState = try {
            svc.callAudioState
        } catch (_: Exception) {
            null
        }
        val currentlySpeaker = (audioState?.route ?: if (speakerOn) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_EARPIECE) ==
            CallAudioState.ROUTE_SPEAKER
        val supported = audioState?.supportedRouteMask ?: 0
        val targetRoute = if (!currentlySpeaker) {
            CallAudioState.ROUTE_SPEAKER
        } else if ((supported and CallAudioState.ROUTE_BLUETOOTH) != 0) {
            CallAudioState.ROUTE_BLUETOOTH
        } else {
            CallAudioState.ROUTE_WIRED_OR_EARPIECE
        }
        speakerOn = targetRoute == CallAudioState.ROUTE_SPEAKER
        try {
            svc.setAudioRoute(targetRoute)
        } catch (_: Exception) {
        }
        publish()
    }

    fun mergeCalls() {
        val candidates = topLevelCalls()
        val active = candidates.firstOrNull { call ->
            val s = stateOf(call)
            s == Call.STATE_ACTIVE || s == Call.STATE_HOLDING
        } ?: return
        val other = candidates.firstOrNull { call ->
            val s = stateOf(call)
            call !== active && (s == Call.STATE_ACTIVE || s == Call.STATE_HOLDING || s == Call.STATE_DIALING)
        } ?: return
        try {
            active.conference(other)
        } catch (_: Exception) {
        }
    }

    fun swapCalls() {
        val candidates = topLevelCalls()
        val active = candidates.firstOrNull { stateOf(it) == Call.STATE_ACTIVE }
        val held = candidates.firstOrNull { stateOf(it) == Call.STATE_HOLDING }
        try {
            if (held != null) held.unhold()
            if (active != null && held != null) active.hold()
        } catch (_: Exception) {
        }
    }

    /**
     * Marks an outgoing call placed from OpenDial's UI as pending so the full-screen call
     * page can be opened immediately from the foreground activity (background activity
     * launch limits otherwise keep the in-call page behind the notification).
     */
    fun setPendingOutgoing(rawNumber: String) {
        val number = rawNumber.trim()
        if (number.isNotEmpty()) _pending.value = PendingCall(number, System.currentTimeMillis())
    }

    fun clearPending() {
        _pending.value = null
    }

    /** Cancels a pending outgoing call before Telecom has reported it (best effort). */
    fun cancelPendingOutgoing(context: Context) {
        _pending.value = null
        if (calls.isNotEmpty()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                @Suppress("DEPRECATION")
                context.applicationContext.getSystemService(TelecomManager::class.java)?.endCall()
            } catch (_: Exception) {
            }
        }
    }

    /** Places a second outgoing call (Add call) through the system Telecom service. */
    fun dialNumber(context: Context, rawNumber: String) {
        val number = rawNumber.trim()
        if (number.isEmpty()) return
        val app = context.applicationContext
        CallAutoRedial.cancel(app)
        try {
            val telecom = app.getSystemService(TelecomManager::class.java)
            telecom?.placeCall(Uri.fromParts("tel", number, null), android.os.Bundle())
            if (telecom != null) autoCompleteCallbacks(app, number)
        } catch (_: Exception) {
        }
    }

    private fun autoCompleteCallbacks(context: Context?, rawNumber: String) {
        val ctx = context?.applicationContext ?: return
        val clean = rawNumber.trim()
        if (clean.isEmpty() || clean.equals("Unknown", ignoreCase = true)) return
        scope.launch {
            try {
                val doneIds = com.danish.opendial.data.CallbackReminderRepository.get(ctx)
                    .markDoneForNumber(clean)
                doneIds.forEach { id -> CallbackReminderNotifier.cancel(ctx, id) }
                MissedCallNotifier.dismiss(ctx, MissedCallNotifier.NOTIFICATION_ID, clean)
            } catch (_: Exception) {
            }
        }
    }

    fun playDtmf(key: Char) {
        try {
            primaryCall()?.playDtmfTone(key)
        } catch (_: Exception) {
        }
    }

    fun stopDtmf() {
        try {
            primaryCall()?.stopDtmfTone()
        } catch (_: Exception) {
        }
    }

    private fun scheduleCallLimitIfEnabled(target: Call, details: Call.Details?, rawNumber: String) {
        val ctx = appContext ?: return
        if (isEmergencyCall(ctx, details, rawNumber)) return
        cancelCallLimitTimers()
        callLimitTargetCall = target
        val myGen = ++callLimitGeneration
        scope.launch {
            val minutes = try {
                PrefsStore(ctx).getUiPrefs().callLimitMinutes
            } catch (_: Exception) {
                0
            }
            if (minutes <= 0) {
                withContext(Dispatchers.Main) {
                    if (myGen == callLimitGeneration && callLimitTargetCall === target) {
                        callLimitTargetCall = null
                    }
                }
                return@launch
            }
            withContext(Dispatchers.Main) {
                if (myGen != callLimitGeneration || callLimitTargetCall !== target) return@withContext
                val liveDetails = detailsOf(target)
                if (calls.none { it === target } || liveDetails?.state != Call.STATE_ACTIVE) {
                    callLimitTargetCall = null
                    return@withContext
                }
                if (isEmergencyCall(appContext, liveDetails, numberOf(liveDetails))) {
                    callLimitTargetCall = null
                    return@withContext
                }
                val totalMs = minutes * 60_000L
                val elapsedMs = callLimitElapsedMsByCall[target] ?: 0L
                val remainingMs = (totalMs - elapsedMs).coerceAtLeast(0L)
                if (remainingMs == 0L) {
                    callLimitTargetCall = null
                    callLimitActiveStartElapsedMs = 0L
                    callLimitElapsedMsByCall.remove(target)
                    try {
                        target.disconnect()
                    } catch (_: Exception) {
                    }
                    return@withContext
                }
                val warn = Runnable {
                    callLimitWarnRunnable = null
                    if (myGen != callLimitGeneration || callLimitTargetCall !== target) return@Runnable
                    val currentDetails = detailsOf(target)
                    if (calls.none { it === target } || currentDetails?.state != Call.STATE_ACTIVE) return@Runnable
                    if (isEmergencyCall(appContext, currentDetails, numberOf(currentDetails))) return@Runnable
                    var tg: ToneGenerator? = null
                    try {
                        val generator = ToneGenerator(AudioManager.STREAM_VOICE_CALL, 70)
                        tg = generator
                        generator.startTone(ToneGenerator.TONE_PROP_BEEP2, 260)
                        mainHandler.postDelayed({ try { generator.release() } catch (_: Exception) {} }, 400L)
                        tg = null
                    } catch (_: Exception) {
                        try {
                            tg?.release()
                        } catch (_: Exception) {
                        }
                    }
                }
                val end = Runnable {
                    callLimitHangupRunnable = null
                    if (myGen != callLimitGeneration || callLimitTargetCall !== target) return@Runnable
                    callLimitTargetCall = null
                    callLimitActiveStartElapsedMs = 0L
                    callLimitElapsedMsByCall.remove(target)
                    val currentDetails = detailsOf(target)
                    if (calls.none { it === target } || currentDetails?.state != Call.STATE_ACTIVE) return@Runnable
                    if (isEmergencyCall(appContext, currentDetails, numberOf(currentDetails))) return@Runnable
                    try {
                        target.disconnect()
                    } catch (_: Exception) {
                    }
                }
                callLimitActiveStartElapsedMs = SystemClock.elapsedRealtime()
                if (remainingMs > 1_000L) {
                    val warnMs = (remainingMs - 10_000L).coerceAtLeast(1_000L)
                    if (warnMs < remainingMs) {
                        callLimitWarnRunnable = warn
                        mainHandler.postDelayed(warn, warnMs)
                    }
                }
                callLimitHangupRunnable = end
                mainHandler.postDelayed(end, remainingMs)
            }
        }
    }

    private fun cancelCallLimitTimers(clearElapsedFor: Call? = null) {
        val previousTarget = callLimitTargetCall
        if (previousTarget != null && callLimitActiveStartElapsedMs > 0L) {
            val delta = (SystemClock.elapsedRealtime() - callLimitActiveStartElapsedMs).coerceAtLeast(0L)
            callLimitElapsedMsByCall[previousTarget] = (callLimitElapsedMsByCall[previousTarget] ?: 0L) + delta
        }
        callLimitActiveStartElapsedMs = 0L
        if (clearElapsedFor != null) {
            callLimitElapsedMsByCall.remove(clearElapsedFor)
        }
        callLimitGeneration++
        callLimitTargetCall = null
        callLimitWarnRunnable?.let { mainHandler.removeCallbacks(it) }
        callLimitHangupRunnable?.let { mainHandler.removeCallbacks(it) }
        callLimitWarnRunnable = null
        callLimitHangupRunnable = null
    }

    private fun detailsOf(call: Call): Call.Details? = try {
        call.details
    } catch (_: Exception) {
        null
    }

    private fun stateOf(call: Call): Int? = detailsOf(call)?.state

    private fun directionOf(details: Call.Details?): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            details?.callDirection ?: Call.Details.DIRECTION_UNKNOWN
        } else {
            Call.Details.DIRECTION_UNKNOWN
        }

    private fun numberOf(details: Call.Details?): String = try {
        details?.handle?.schemeSpecificPart?.let { Uri.decode(it) }?.trim().orEmpty()
    } catch (_: Exception) {
        ""
    }

    private fun isEmergencyCall(context: Context?, details: Call.Details?, rawNumber: String): Boolean {
        val isEcbm = try {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1 &&
                ((details?.callProperties ?: 0) and Call.Details.PROPERTY_EMERGENCY_CALLBACK_MODE) != 0
        } catch (_: Exception) {
            true
        }
        if (isEcbm) return true
        if (context == null || rawNumber.isBlank()) return false
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                context.getSystemService(TelephonyManager::class.java)?.isEmergencyNumber(rawNumber) == true
            } else {
                @Suppress("DEPRECATION")
                PhoneNumberUtils.isEmergencyNumber(rawNumber)
            }
        } catch (_: Exception) {
            // Fail safe: never auto-disconnect when emergency status cannot be verified.
            true
        }
    }

    private fun vibrateOneShot(context: Context, durationMs: Long) {
        val vibrator = getVibrator(context) ?: return
        try {
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        } catch (_: Exception) {
        }
    }

    private fun vibratePattern(context: Context, timings: LongArray) {
        val vibrator = getVibrator(context) ?: return
        try {
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(timings, -1)
            }
        } catch (_: Exception) {
        }
    }

    private fun getVibrator(context: Context): Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }
    } catch (_: Exception) {
        null
    }

    private val REDIAL_CAUSES = setOf(
        DisconnectCause.BUSY,
        DisconnectCause.ERROR
    )
}
