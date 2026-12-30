package com.danish.opendial.call

import android.app.Notification
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.TelecomManager
import com.danish.opendial.InCallActivity
import com.danish.opendial.data.CustomizationStore
import java.io.File

class OpenDialInCallService : InCallService() {

    private lateinit var notifications: CallNotifications
    private var customPlayer: MediaPlayer? = null
    private var customRingNumber: String? = null
    private var isForeground = false

    override fun onCreate() {
        super.onCreate()
        notifications = CallNotifications(this)
        InCallManager.bindService(this)
    }

    override fun onCallAdded(call: Call) {
        InCallManager.addCall(call)
        val number = call.details.handle?.schemeSpecificPart?.let { Uri.decode(it) }.orEmpty()
        if (number.isNotEmpty()) CallAutoRedial.cancelIfOther(this, number)
        val openScreen = try {
            CustomizationStore(this).load().settings.callScreenEnabled
        } catch (_: Exception) {
            true
        }
        if (openScreen) {
            val intent = Intent(this, InCallActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            try {
                startActivity(intent)
            } catch (_: Exception) {
                // The full-screen notification is a fallback entry point.
            }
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
        stopCustomRingtone()
        TorchFlasher.stop()
    }

    /** Stops the app ringtone player and camera torch flash (used by Flip to silence). */
    fun silenceAppRinger() {
        stopCustomRingtone()
        TorchFlasher.stop()
    }

    override fun onDestroy() {
        stopCustomRingtone()
        TorchFlasher.stop()
        CallRecorder.stopIfRecording()
        clearNotification()
        InCallManager.onServiceDestroyed(this)
        super.onDestroy()
    }

    fun onCallStateChanged(state: InCallManager.CallUiState?) {
        if (state == null) {
            clearNotification()
            stopCustomRingtone()
            TorchFlasher.stop()
            CallRecorder.stopIfRecording()
            return
        }
        updateNotification(state)
        if (state.isRinging) {
            startCustomRingtoneIfAny(state.number)
            val flashEnabled = try {
                com.danish.opendial.data.PrefsStore(this).getUiPrefs().flashAlerts
            } catch (_: Exception) {
                false
            }
            if (flashEnabled) TorchFlasher.start(this) else TorchFlasher.stop()
        } else {
            stopCustomRingtone()
            TorchFlasher.stop()
        }
    }

    /**
     * Ongoing calls are posted through startForeground() with the phoneCall service type,
     * which keeps the CallStyle card in the notification panel (no full-screen intent /
     * heads-up overlay). If the platform blocks the foreground start, the plain custom
     * RemoteViews notification is posted instead so the call is still controllable.
     */
    private fun updateNotification(state: InCallManager.CallUiState) {
        if (state.isRinging) {
            if (isForeground) {
                try {
                    startForegroundCompat(notifications.buildRinging(state))
                    return
                } catch (_: Exception) {
                }
            }
            notifications.notifyRinging(state)
            return
        }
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
     * ringtone or a video ringtone, OpenDial silences the system ringer and plays the
     * custom audio itself; the in-call screen shows the video ringtone visual.
     */
    private fun startCustomRingtoneIfAny(number: String) {
        if (customPlayer != null && customRingNumber == number) return
        stopCustomRingtone()
        val store = CustomizationStore(this)
        val settings = try {
            store.load().settings
        } catch (_: Exception) {
            return
        }
        if (!settings.appRingerEnabled) return
        val resolved = try {
            store.resolveForCall(this, number)
        } catch (_: Exception) {
            return
        }
        val path = resolved.ringtonePath?.takeIf { File(it).exists() }
            ?: resolved.videoRingtonePath?.takeIf { File(it).exists() }
            ?: settings.defaultRingtoneUri.takeIf { File(it).exists() }
            ?: return
        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(path)
                isLooping = true
                prepare()
                start()
            }
            customPlayer = player
            customRingNumber = number
            try {
                getSystemService(TelecomManager::class.java)?.silenceRinger()
            } catch (_: Exception) {
            }
        } catch (_: Exception) {
            stopCustomRingtone()
        }
    }

    private fun stopCustomRingtone() {
        try {
            customPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            customPlayer?.release()
        } catch (_: Exception) {
        }
        customPlayer = null
        customRingNumber = null
    }
}
