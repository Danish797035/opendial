package com.danish.opendial.call

import android.app.Notification
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.TelecomManager
import com.danish.opendial.InCallActivity
import com.danish.opendial.data.CustomizationStore
import com.danish.opendial.data.PrefsStore
import com.danish.opendial.data.UiPrefs
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class OpenDialInCallService : InCallService() {

    private lateinit var notifications: CallNotifications
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var customPlayer: MediaPlayer? = null
    private var customRingNumber: String? = null
    private var ringGeneration = 0
    private var isForeground = false
    private var isServiceDestroyed = false

    @Volatile
    private var cachedCallScreenEnabled: Boolean? = null

    private var silencedCallId: String? = null
    private var activeRingConfigKey: String? = null
    private var activeUiPrefs: UiPrefs? = null
    private var lastNotifiedWaitingKey: String? = null

    private var raiseSensorManager: SensorManager? = null
    private var raiseListener: SensorEventListener? = null
    private var raiseDwellRunnable: Runnable? = null
    private var lastAccelY = 0f
    private var lastAccelZ = 0f
    private var seenFarProximity = false
    private var raiseAnswered = false

    override fun onCreate() {
        super.onCreate()
        notifications = CallNotifications(this)
        InCallManager.bindService(this)
        serviceScope.launch {
            cachedCallScreenEnabled = try {
                CustomizationStore(this@OpenDialInCallService).load().settings.callScreenEnabled
            } catch (_: Exception) {
                true
            }
        }
    }

    override fun onCallAdded(call: Call) {
        InCallManager.addCall(call)
        val number = try {
            call.details?.handle?.schemeSpecificPart?.let { Uri.decode(it) }.orEmpty()
        } catch (_: Exception) {
            ""
        }
        CallAutoRedial.cancelIfOther(this, number)
        val cached = cachedCallScreenEnabled
        if (cached != null) {
            if (cached) launchInCallActivity()
        } else {
            serviceScope.launch {
                val openScreen = try {
                    CustomizationStore(this@OpenDialInCallService).load().settings.callScreenEnabled
                } catch (_: Exception) {
                    true
                }
                cachedCallScreenEnabled = openScreen
                if (openScreen && !isServiceDestroyed) {
                    withContext(Dispatchers.Main) {
                        if (!isServiceDestroyed && InCallManager.state.value != null) {
                            launchInCallActivity()
                        }
                    }
                }
            }
        }
    }

    private fun launchInCallActivity() {
        val intent = Intent(this, InCallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            // The full-screen notification is a fallback entry point.
        }
    }

    override fun onCallRemoved(call: Call) {
        InCallManager.removeCall(call)
    }

    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        InCallManager.onAudioStateChanged()
    }

    override fun onMuteStateChanged(isMuted: Boolean) {
        InCallManager.onMuteStateChanged(isMuted)
    }

    override fun onSilenceRinger() {
        silenceCurrentCall()
    }

    /** Stops the app ringtone player and camera torch flash (used by Flip to silence). */
    fun silenceAppRinger() {
        silenceCurrentCall()
    }

    private fun silenceCurrentCall() {
        val live = InCallManager.state.value
        if (live?.isRinging == true) {
            silencedCallId = InCallManager.activeCallKey() ?: ringKeyOf(live)
        }
        stopCustomRingtone(bumpGeneration = true)
        TorchFlasher.stop()
    }

    override fun onDestroy() {
        isServiceDestroyed = true
        stopRaiseToEar()
        stopCustomRingtone(bumpGeneration = true)
        TorchFlasher.stop()
        CallRecorder.stopIfRecording()
        clearNotification()
        serviceScope.cancel()
        InCallManager.onServiceDestroyed(this)
        super.onDestroy()
    }

    fun onCallStateChanged(state: InCallManager.CallUiState?) {
        if (state == null) {
            silencedCallId = null
            activeRingConfigKey = null
            activeUiPrefs = null
            lastNotifiedWaitingKey = null
            stopRaiseToEar()
            clearNotification()
            stopCustomRingtone(bumpGeneration = true)
            TorchFlasher.stop()
            CallRecorder.stopIfRecording()
            return
        }
        updateNotification(state)
        if (!state.isRinging) {
            silencedCallId = null
            activeRingConfigKey = null
            activeUiPrefs = null
            lastNotifiedWaitingKey = null
            stopRaiseToEar()
            stopCustomRingtone(bumpGeneration = true)
            TorchFlasher.stop()
            return
        }

        val currentCallId = InCallManager.activeCallKey() ?: ringKeyOf(state)
        val ringKey = ringKeyOf(state)
        val isCallWaiting = state.callCount > 1

        if (isCallWaiting) {
            // Never blast custom ringtone, torch flash, or raise-to-ear auto-answer over a live call.
            stopRaiseToEar()
            stopCustomRingtone(bumpGeneration = true)
            TorchFlasher.stop()
            activeRingConfigKey = ringKey
            activeUiPrefs = null
            return
        }

        val isSilenced = silencedCallId != null && silencedCallId == currentCallId
        if (isSilenced) {
            stopCustomRingtone(bumpGeneration = true)
            TorchFlasher.stop()
            val prefs = activeUiPrefs
            if (prefs != null && prefs.raiseToEarAnswer && canUseRaiseToEar(state)) {
                startRaiseToEar()
            } else {
                stopRaiseToEar()
            }
            return
        }

        if (activeRingConfigKey == ringKey) {
            val prefs = activeUiPrefs
            if (prefs != null) {
                if (prefs.raiseToEarAnswer && canUseRaiseToEar(state)) startRaiseToEar() else stopRaiseToEar()
            }
            return
        }

        activeRingConfigKey = ringKey
        activeUiPrefs = null
        val gen = ++ringGeneration
        val number = state.number
        serviceScope.launch {
            val uiPrefs = try {
                PrefsStore(this@OpenDialInCallService).getUiPrefs()
            } catch (_: Exception) {
                UiPrefs()
            }
            val store = CustomizationStore(this@OpenDialInCallService)
            val settings = try {
                store.load().settings
            } catch (_: Exception) {
                null
            }
            val ringPath = if (settings?.appRingerEnabled == true) {
                try {
                    val resolved = store.resolveForCall(this@OpenDialInCallService, number)
                    resolved.ringtonePath?.takeIf { File(it).exists() }
                        ?: resolved.videoRingtonePath?.takeIf { File(it).exists() }
                        ?: settings.defaultRingtoneUri.takeIf { File(it).exists() }
                } catch (_: Exception) {
                    null
                }
            } else {
                null
            }
            withContext(Dispatchers.Main) {
                if (gen != ringGeneration || isServiceDestroyed) return@withContext
                val live = InCallManager.state.value ?: return@withContext
                if (!live.isRinging || live.callCount > 1 || ringKeyOf(live) != ringKey) return@withContext
                val liveCallId = InCallManager.activeCallKey() ?: ringKey
                activeUiPrefs = uiPrefs
                if (silencedCallId != null && silencedCallId == liveCallId) {
                    stopCustomRingtone(bumpGeneration = false)
                    TorchFlasher.stop()
                    return@withContext
                }
                if (uiPrefs.flashAlerts) TorchFlasher.start(this@OpenDialInCallService) else TorchFlasher.stop()
                if (uiPrefs.raiseToEarAnswer && canUseRaiseToEar(live)) startRaiseToEar() else stopRaiseToEar()
                if (ringPath != null) {
                    startCustomRingtoneAsync(number, ringPath, gen)
                } else {
                    stopCustomRingtone(bumpGeneration = false)
                }
            }
        }
    }

    private fun ringKeyOf(state: InCallManager.CallUiState): String = "${state.number}|${state.callCount}"

    private fun canUseRaiseToEar(state: InCallManager.CallUiState): Boolean {
        if (!state.isRinging || state.callCount != 1) return false
        if (state.isSpeaker || state.isBluetooth || state.isWiredHeadset) return false
        val audioState = try {
            callAudioState
        } catch (_: Exception) {
            null
        }
        if (audioState != null) {
            if (audioState.route == CallAudioState.ROUTE_SPEAKER ||
                audioState.route == CallAudioState.ROUTE_BLUETOOTH ||
                audioState.route == CallAudioState.ROUTE_WIRED_HEADSET
            ) {
                return false
            }
            if ((audioState.supportedRouteMask and CallAudioState.ROUTE_WIRED_HEADSET) != 0) {
                return false
            }
        }
        return true
    }

    private fun startRaiseToEar() {
        if (raiseListener != null) return
        val sm = getSystemService(SensorManager::class.java) ?: return
        val prox = sm.getDefaultSensor(Sensor.TYPE_PROXIMITY) ?: return
        val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        seenFarProximity = false
        raiseAnswered = false
        lastAccelY = 0f
        lastAccelZ = 0f
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (raiseAnswered) return
                when (event.sensor.type) {
                    Sensor.TYPE_ACCELEROMETER -> {
                        if (event.values.size >= 3) {
                            lastAccelY = event.values[1]
                            lastAccelZ = event.values[2]
                        }
                    }
                    Sensor.TYPE_PROXIMITY -> {
                        val distance = event.values.firstOrNull() ?: return
                        val nearThreshold = prox.maximumRange.coerceAtMost(4f)
                        if (distance >= nearThreshold) {
                            seenFarProximity = true
                            cancelRaiseDwell()
                        } else if (seenFarProximity && raiseDwellRunnable == null) {
                            val dwell = Runnable {
                                raiseDwellRunnable = null
                                if (raiseAnswered || raiseListener == null || isServiceDestroyed) return@Runnable
                                val live = InCallManager.state.value ?: return@Runnable
                                if (!canUseRaiseToEar(live)) return@Runnable
                                // Positive upright Y + non-flat Z tilt blocks upside-down/pocket/table triggers.
                                if (lastAccelY > 5.0f && kotlin.math.abs(lastAccelZ) < 7.0f) {
                                    raiseAnswered = true
                                    stopRaiseToEar()
                                    InCallManager.answer()
                                }
                            }
                            raiseDwellRunnable = dwell
                            mainHandler.postDelayed(dwell, RAISE_DWELL_MS)
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        raiseSensorManager = sm
        raiseListener = listener
        try {
            sm.registerListener(listener, prox, SensorManager.SENSOR_DELAY_NORMAL)
            sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_NORMAL)
        } catch (_: Exception) {
            stopRaiseToEar()
        }
    }

    private fun cancelRaiseDwell() {
        raiseDwellRunnable?.let { mainHandler.removeCallbacks(it) }
        raiseDwellRunnable = null
    }

    private fun stopRaiseToEar() {
        cancelRaiseDwell()
        val listener = raiseListener ?: return
        try {
            raiseSensorManager?.unregisterListener(listener)
        } catch (_: Exception) {
        }
        raiseListener = null
        raiseSensorManager = null
    }

    /**
     * Ongoing calls are posted through startForeground() with the phoneCall service type,
     * which keeps the CallStyle card in the notification panel (no full-screen intent /
     * heads-up overlay). If the platform blocks the foreground start, the plain custom
     * RemoteViews notification is posted instead so the call is still controllable.
     */
    private fun updateNotification(state: InCallManager.CallUiState) {
        if (state.isRinging) {
            val waitingKey = ringKeyOf(state)
            val alertForWaiting = state.callCount > 1 && lastNotifiedWaitingKey != waitingKey
            if (state.callCount > 1) lastNotifiedWaitingKey = waitingKey
            val alertOnce = !alertForWaiting
            if (isForeground) {
                try {
                    startForegroundCompat(notifications.buildRinging(state, alertOnce = alertOnce))
                    return
                } catch (_: Exception) {
                }
            }
            notifications.notifyRinging(state, alertOnce = alertOnce)
            return
        }
        lastNotifiedWaitingKey = null
        val ongoing = try {
            notifications.buildOngoing(state)
        } catch (_: RuntimeException) {
            null
        }
        if (ongoing != null) {
            try {
                startForegroundCompat(ongoing)
                isForeground = true
                return
            } catch (_: Exception) {
                // Fall through to a regular panel notification without CallStyle.
            }
        }
        notifications.notifyOngoingPlain(state)
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                CallNotifications.NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL
            )
        } else {
            startForeground(CallNotifications.NOTIFICATION_ID, notification)
        }
    }

    private fun clearNotification() {
        if (isForeground) {
            try {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } catch (_: Exception) {
            }
            isForeground = false
        }
        notifications.cancel()
    }

    /**
     * The telecom framework plays the system ringtone. When the caller has a custom
     * ringtone or a video ringtone, OpenDial prepares it asynchronously, silences the
     * system ringer right before starting playback, and lets the in-call screen show the
     * video ringtone visual.
     */
    private fun startCustomRingtoneAsync(number: String, path: String, gen: Int) {
        if (customPlayer != null && customRingNumber == number) return
        stopCustomRingtone(bumpGeneration = false)
        val player = MediaPlayer()
        customPlayer = player
        customRingNumber = number
        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            player.setDataSource(path)
            player.isLooping = true
            player.setOnErrorListener { mp, _, _ ->
                if (customPlayer === mp) {
                    stopCustomRingtone(bumpGeneration = false)
                } else {
                    try {
                        mp.release()
                    } catch (_: Exception) {
                    }
                }
                true
            }
            player.setOnPreparedListener { mp ->
                val live = InCallManager.state.value
                val liveCallId = InCallManager.activeCallKey() ?: live?.let { ringKeyOf(it) }
                val silenced = silencedCallId != null && silencedCallId == liveCallId
                if (gen != ringGeneration || isServiceDestroyed || customPlayer !== mp ||
                    live == null || !live.isRinging || live.callCount > 1 || silenced
                ) {
                    if (customPlayer === mp) {
                        stopCustomRingtone(bumpGeneration = false)
                    } else {
                        try {
                            mp.release()
                        } catch (_: Exception) {
                        }
                    }
                    return@setOnPreparedListener
                }
                try {
                    getSystemService(TelecomManager::class.java)?.silenceRinger()
                } catch (_: Exception) {
                }
                try {
                    mp.start()
                } catch (_: Exception) {
                    if (customPlayer === mp) stopCustomRingtone(bumpGeneration = false)
                }
            }
            player.prepareAsync()
        } catch (_: Exception) {
            stopCustomRingtone(bumpGeneration = false)
        }
    }

    private fun stopCustomRingtone(bumpGeneration: Boolean = true) {
        if (bumpGeneration) ringGeneration++
        val player = customPlayer
        customPlayer = null
        customRingNumber = null
        if (player != null) {
            try {
                player.stop()
            } catch (_: Exception) {
            }
            try {
                player.release()
            } catch (_: Exception) {
            }
        }
    }

    companion object {
        private const val RAISE_DWELL_MS = 300L
    }
}
