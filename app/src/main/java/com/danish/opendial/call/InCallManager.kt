package com.danish.opendial.call

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.DisconnectCause
import android.telecom.TelecomManager
import com.danish.opendial.data.ContactsRepository
import com.danish.opendial.data.CustomizationStore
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
        val simLabel: String? = null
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
    private val resolvedNames = mutableMapOf<String, String>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var service: OpenDialInCallService? = null
    private var appContext: Context? = null
    private var isMuted = false
    private var speakerOn = false
    private var bluetoothOn = false
    private var activeSince: Long? = null
    private var lastNumber: String? = null

    fun bindService(service: OpenDialInCallService) {
        this.service = service
        appContext = service.applicationContext
    }

    fun onServiceDestroyed(service: OpenDialInCallService) {
        calls.forEach { call -> callbacks.remove(call)?.let { call.unregisterCallback(it) } }
        calls.clear()
        callbacks.clear()
        everActiveCalls.clear()
        resolvedNames.clear()
        activeSince = null
        isMuted = false
        speakerOn = false
        bluetoothOn = false
        lastNumber = null
        if (this.service === service) this.service = null
        _pending.value = null
        _state.value = null
        CallRecorder.stopIfRecording()
    }

    fun addCall(call: Call) {
        if (calls.any { it === call }) return
        val freshSession = calls.isEmpty()
        calls.add(call)
        if (freshSession) _lastEnded.value = null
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
            activeSince = null
        }
        publish()
    }

    fun removeCall(call: Call) {
        val details = call.details
        val causeCode = details.disconnectCause?.code
        val wasCallActive = everActiveCalls.remove(call)
        val callIsIncoming = details.callDirection == Call.Details.DIRECTION_INCOMING
        val callRawNumber = try {
            details.handle?.schemeSpecificPart?.let { Uri.decode(it) }?.trim().orEmpty()
        } catch (_: Exception) {
            ""
        }
        callbacks.remove(call)?.let { call.unregisterCallback(it) }
        val ended = _state.value
        calls.remove(call)

        // Check missed call PER removed call (covers Call Waiting AND private callers, skips blocked/rejected/answered-elsewhere).
        val ctxForMissed = appContext
        if (ctxForMissed != null && callIsIncoming && !wasCallActive) {
            val isMissedCause = causeCode == DisconnectCause.MISSED || (
                causeCode != DisconnectCause.REJECTED &&
                    causeCode != DisconnectCause.LOCAL &&
                    causeCode != DisconnectCause.RESTRICTED &&
                    causeCode != DisconnectCause.ANSWERED_ELSEWHERE
                )
            if (isMissedCause) {
                val resolvedLabel = resolvedNames[callRawNumber]
                    ?: ended?.takeIf { it.number == callRawNumber }?.displayName
                    ?: details.callerDisplayName?.takeIf { it.isNotBlank() }
                MissedCallNotifier.show(ctxForMissed, callRawNumber, resolvedLabel)
            }
        }

        if (calls.isEmpty()) {
            val now = System.currentTimeMillis()
            val startedAt = activeSince
            val wasConnected = startedAt != null || wasCallActive
            val durationSeconds = if (startedAt != null) {
                ((now - startedAt) / 1000L).coerceAtLeast(0L)
            } else {
                0L
            }
            val savedRecording = CallRecorder.stopIfRecording()
            val number = ended?.number?.takeIf { it.isNotBlank() && it != "Unknown" }
            val ctx = appContext
            if (ctx != null && ended != null && number != null) {
                val settings = CustomizationStore(ctx).load().settings
                val shouldRedial = settings.autoRedial && ended.isOutgoing && !wasConnected &&
                    causeCode != null && causeCode in REDIAL_CAUSES
                if (shouldRedial) {
                    CallAutoRedial.schedule(ctx, number, settings.autoRedialIntervalMs, settings.autoRedialMaxCount)
                }
            }
            if (ended != null) {
                _lastEnded.value = EndedCallSummary(
                    number = ended.number.takeIf { it.isNotBlank() } ?: "Unknown",
                    displayName = ended.displayName,
                    isIncoming = ended.direction == Call.Details.DIRECTION_INCOMING,
                    wasConnected = wasConnected,
                    durationSeconds = durationSeconds,
                    timestampMillis = now,
                    recordingPath = savedRecording
                )
            }
            activeSince = null
            isMuted = false
            speakerOn = false
            bluetoothOn = false
            _pending.value = null
            _state.value = null
            service?.onCallStateChanged(null)
        } else {
            publish()
        }
    }

    private fun primaryCall(): Call? {
        // A waiting call that is ringing takes priority so its answer/decline screen is shown.
        val ringing = calls.firstOrNull {
            val s = it.details.state
            s == Call.STATE_RINGING || s == Call.STATE_SIMULATED_RINGING
        }
        if (ringing != null) return ringing
        val active = calls.firstOrNull { it.details.state == Call.STATE_ACTIVE }
        if (active != null) return active
        val dialing = calls.firstOrNull {
            val s = it.details.state
            s == Call.STATE_NEW || s == Call.STATE_DIALING || s == Call.STATE_CONNECTING ||
                s == Call.STATE_SELECT_PHONE_ACCOUNT
        }
        if (dialing != null) return dialing
        val holding = calls.firstOrNull { it.details.state == Call.STATE_HOLDING }
        if (holding != null) return holding
        return calls.firstOrNull { it.details.state != Call.STATE_DISCONNECTED } ?: calls.firstOrNull()
    }

    private fun audioRoute(): Int =
        try {
            service?.callAudioState?.route ?: CallAudioState.ROUTE_EARPIECE
        } catch (_: Exception) {
            CallAudioState.ROUTE_EARPIECE
        }

    private fun publish() {
        val primary = primaryCall()
        if (primary == null) {
            _state.value = null
            service?.onCallStateChanged(null)
            return
        }
        // Telecom has reported the real call; the placeholder is no longer needed.
        _pending.value = null
        val details = primary.details
        val state = details.state
        val rawNumber = details.handle?.schemeSpecificPart
            ?.let { Uri.decode(it) }
            ?.trim()
            .orEmpty()
        val displayNumber = rawNumber.ifEmpty { "Unknown" }
        if (rawNumber.isNotEmpty() && rawNumber != lastNumber) {
            lastNumber = rawNumber
            CallAutoRedial.onCallAttempted(rawNumber)
        }

        var name: String? = details.callerDisplayName?.trim()
            ?.takeIf { it.isNotEmpty() && it != rawNumber }
        if (name == null && rawNumber.isNotEmpty()) {
            if (resolvedNames.containsKey(rawNumber)) {
                name = resolvedNames[rawNumber]
            } else {
                resolvedNames[rawNumber] = ""
                resolveName(rawNumber)
            }
        }

        if (state == Call.STATE_ACTIVE) {
            if (activeSince == null) activeSince = System.currentTimeMillis()
            CallAutoRedial.onCallConnected(appContext, rawNumber)
        } else if (state == Call.STATE_DISCONNECTED || state == Call.STATE_DISCONNECTING) {
            activeSince = null
        }

        val activeCalls = calls.count { it.details.state != Call.STATE_DISCONNECTED }
        val route = audioRoute()
        speakerOn = route == CallAudioState.ROUTE_SPEAKER
        bluetoothOn = route == CallAudioState.ROUTE_BLUETOOTH
        val isConference = try {
            (details.callProperties and Call.Details.PROPERTY_CONFERENCE) != 0
        } catch (_: Exception) {
            false
        }
        val canMerge = activeCalls >= 2 && !isConference && calls.any { other ->
            other !== primary && other.details.state != Call.STATE_DISCONNECTED
        }
        val canAdd = try {
            service?.canAddCall() ?: true
        } catch (_: Exception) {
            true
        }
        // SIM / phone-account label for the caller card (device dependent; null when unavailable).
        val simLabel = try {
            details.accountHandle?.let { handle ->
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
            direction = details.callDirection,
            isMuted = isMuted,
            isSpeaker = speakerOn,
            activeSinceMillis = activeSince,
            callCount = activeCalls.coerceAtLeast(1),
            isConference = isConference,
            canMerge = canMerge,
            canAddCall = canAdd,
            isBluetooth = bluetoothOn,
            simLabel = simLabel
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
        primaryCall()?.takeIf { it.details.state == Call.STATE_RINGING || it.details.state == Call.STATE_SIMULATED_RINGING }?.answer(0)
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            call.reject(Call.REJECT_REASON_DECLINED)
        } else {
            @Suppress("DEPRECATION")
            call.reject(false, null)
        }
    }

    fun rejectWithMessage(message: String) {
        val call = primaryCall() ?: return
        @Suppress("DEPRECATION")
        call.reject(true, message)
    }

    fun hangup() {
        primaryCall()?.disconnect()
    }

    fun hangupAll() {
        calls.toList().forEach { call ->
            try {
                if (call.details.state != Call.STATE_DISCONNECTED) call.disconnect()
            } catch (_: Exception) {
            }
        }
    }

    fun toggleHold() {
        val call = primaryCall() ?: return
        when (call.details.state) {
            Call.STATE_ACTIVE -> call.hold()
            Call.STATE_HOLDING -> call.unhold()
        }
    }

    fun toggleMute() {
        val svc = service ?: return
        if (calls.isEmpty()) return
        isMuted = !isMuted
        svc.setMuted(isMuted)
        publish()
    }

    fun toggleSpeaker() {
        val svc = service ?: return
        if (calls.isEmpty()) return
        speakerOn = !speakerOn
        val route = if (speakerOn) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_EARPIECE
        svc.setAudioRoute(route)
        publish()
    }

    fun mergeCalls() {
        val active = calls.firstOrNull { call ->
            val s = call.details.state
            s == Call.STATE_ACTIVE || s == Call.STATE_HOLDING
        } ?: return
        val other = calls.firstOrNull { call ->
            call !== active && (call.details.state == Call.STATE_ACTIVE ||
                call.details.state == Call.STATE_HOLDING ||
                call.details.state == Call.STATE_DIALING)
        } ?: return
        try {
            active.conference(other)
        } catch (_: Exception) {
        }
    }

    fun swapCalls() {
        val active = calls.firstOrNull { it.details.state == Call.STATE_ACTIVE }
        val held = calls.firstOrNull { it.details.state == Call.STATE_HOLDING }
        if (held != null) held.unhold()
        if (active != null && held != null) active.hold()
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                @Suppress("DEPRECATION")
                context.applicationContext.getSystemService(android.telecom.TelecomManager::class.java)?.endCall()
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
            val telecom = app.getSystemService(android.telecom.TelecomManager::class.java)
            telecom?.placeCall(Uri.fromParts("tel", number, null), android.os.Bundle())
        } catch (_: Exception) {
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

    private val REDIAL_CAUSES = setOf(
        DisconnectCause.BUSY,
        DisconnectCause.ERROR,
        DisconnectCause.REMOTE
    )
}
