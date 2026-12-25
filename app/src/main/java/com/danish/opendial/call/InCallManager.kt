package com.danish.opendial.call

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.telecom.Call
import android.telecom.CallAudioState
import com.danish.opendial.data.ContactsRepository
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
        val activeSinceMillis: Long?
    ) {
        val isRinging: Boolean get() = state == Call.STATE_RINGING
        val isActive: Boolean get() = state == Call.STATE_ACTIVE
        val isHeld: Boolean get() = state == Call.STATE_HOLDING
        val isIncoming: Boolean get() = direction == Call.Details.DIRECTION_INCOMING
        val isDialing: Boolean get() = state == Call.STATE_NEW ||
            state == Call.STATE_DIALING ||
            state == Call.STATE_SELECT_PHONE_ACCOUNT
    }

    private val _state = MutableStateFlow<CallUiState?>(null)
    val state: StateFlow<CallUiState?> = _state.asStateFlow()

    private val calls = mutableListOf<Call>()
    private val callbacks = mutableMapOf<Call, Call.Callback>()
    private val resolvedNames = mutableMapOf<String, String?>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var service: OpenDialInCallService? = null
    private var appContext: Context? = null
    private var isMuted = false
    private var isSpeaker = false
    private var activeSince: Long? = null

    fun bindService(service: OpenDialInCallService) {
        this.service = service
        appContext = service.applicationContext
    }

    fun onServiceDestroyed(service: OpenDialInCallService) {
        calls.forEach { call -> callbacks.remove(call)?.let { call.unregisterCallback(it) } }
        calls.clear()
        callbacks.clear()
        resolvedNames.clear()
        activeSince = null
        isMuted = false
        isSpeaker = false
        if (this.service === service) this.service = null
        _state.value = null
    }

    fun addCall(call: Call) {
        if (calls.any { it === call }) return
        calls.add(call)
        val callback = object : Call.Callback() {
            override fun onStateChanged(call: Call, state: Int) {
                publish()
            }

            override fun onDetailsChanged(call: Call, details: Call.Details?) {
                publish()
            }
        }
        callbacks[call] = callback
        call.registerCallback(callback, Handler(Looper.getMainLooper()))
        if (calls.size == 1) {
            isMuted = false
            isSpeaker = false
            activeSince = null
        }
        publish()
    }

    fun removeCall(call: Call) {
        callbacks.remove(call)?.let { call.unregisterCallback(it) }
        calls.remove(call)
        if (calls.isEmpty()) {
            activeSince = null
            isMuted = false
            isSpeaker = false
            _state.value = null
            service?.onCallStateChanged(null)
        } else {
            publish()
        }
    }

    private fun primaryCall(): Call? =
        calls.firstOrNull { it.details.state != Call.STATE_DISCONNECTED } ?: calls.firstOrNull()

    private fun publish() {
        val primary = primaryCall()
        if (primary == null) {
            _state.value = null
            service?.onCallStateChanged(null)
            return
        }
        val details = primary.details
        val state = details.state
        val rawNumber = details.handle?.schemeSpecificPart
            ?.let { Uri.decode(it) }
            ?.trim()
            .orEmpty()
        val displayNumber = rawNumber.ifEmpty { "Unknown" }

        var name = details.callerDisplayName?.trim()
            ?.takeIf { it.isNotEmpty() && it != rawNumber }
        if (name == null && rawNumber.isNotEmpty()) {
            if (resolvedNames.containsKey(rawNumber)) {
                name = resolvedNames[rawNumber]
            } else {
                resolvedNames[rawNumber] = null
                resolveName(rawNumber)
            }
        }

        if (state == Call.STATE_ACTIVE) {
            if (activeSince == null) activeSince = System.currentTimeMillis()
        } else if (state == Call.STATE_DISCONNECTED || state == Call.STATE_DISCONNECTING) {
            activeSince = null
        }

        val newState = CallUiState(
            number = displayNumber,
            displayName = name,
            state = state,
            direction = details.callDirection,
            isMuted = isMuted,
            isSpeaker = isSpeaker,
            activeSinceMillis = activeSince
        )
        _state.value = newState
        service?.onCallStateChanged(newState)
    }

    private fun resolveName(number: String) {
        val context = appContext ?: return
        scope.launch {
            val name = ContactsRepository.lookupName(context, number)
            withContext(Dispatchers.Main) {
                resolvedNames[number] = name
                if (calls.isNotEmpty()) publish()
            }
        }
    }

    fun answer() {
        primaryCall()?.answer(0)
    }

    fun reject() {
        primaryCall()?.reject(false, null)
    }

    fun hangup() {
        primaryCall()?.disconnect()
    }

    fun toggleHold() {
        val call = primaryCall() ?: return
        when (call.details.state) {
            Call.STATE_ACTIVE -> call.hold()
            Call.STATE_HOLDING -> call.unhold()
        }
    }

    fun toggleMute() {
        val service = service ?: return
        if (calls.isEmpty()) return
        isMuted = !isMuted
        service.setMuted(isMuted)
        publish()
    }

    @Suppress("DEPRECATION")
    fun toggleSpeaker() {
        val service = service ?: return
        if (calls.isEmpty()) return
        isSpeaker = !isSpeaker
        service.setAudioRoute(
            if (isSpeaker) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_EARPIECE
        )
        publish()
    }
}
