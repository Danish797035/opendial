package com.danish.opendial.call

import android.content.Intent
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
    }

    /** Stops the app ringtone player (used by Flip to silence). */
    fun silenceAppRinger() {
        stopCustomRingtone()
    }

    override fun onDestroy() {
        stopCustomRingtone()
        notifications.cancel()
        InCallManager.onServiceDestroyed(this)
        super.onDestroy()
    }

    fun onCallStateChanged(state: InCallManager.CallUiState?) {
        if (state == null) {
            notifications.cancel()
            stopCustomRingtone()
            return
        }
        notifications.show(state)
        if (state.isRinging) {
            startCustomRingtoneIfAny(state.number)
        } else {
            stopCustomRingtone()
        }
    }

    /**
     * The telecom framework plays the system ringtone. When the caller has a custom
     * ringtone or a video ringtone, OpenDial silences the system ringer and plays the
     * custom audio itself; the in-call screen shows the video ringtone visual.
     */
    private fun startCustomRingtoneIfAny(number: String) {
        if (customPlayer != null && customRingNumber == number) return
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
