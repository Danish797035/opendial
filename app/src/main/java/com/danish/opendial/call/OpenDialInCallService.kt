package com.danish.opendial.call

import android.content.Intent
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.telecom.Call
import android.telecom.InCallService
import com.danish.opendial.InCallActivity

class OpenDialInCallService : InCallService() {

    private lateinit var notifications: CallNotifications
    private var ringtone: Ringtone? = null
    private var vibrating = false
    private val vibrator: Vibrator? by lazy { getSystemService(Vibrator::class.java) }

    override fun onCreate() {
        super.onCreate()
        notifications = CallNotifications(this)
        InCallManager.bindService(this)
    }

    override fun onCallAdded(call: Call) {
        InCallManager.addCall(call)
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

    fun onCallStateChanged(state: InCallManager.CallUiState?) {
        if (state == null) {
            notifications.cancel()
            stopRinging()
        } else {
            notifications.show(state)
            if (state.isRinging) startRinging() else stopRinging()
        }
    }

    override fun onDestroy() {
        stopRinging()
        notifications.cancel()
        InCallManager.onServiceDestroyed(this)
        super.onDestroy()
    }

    private fun startRinging() {
        if (ringtone != null || vibrating) return
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            val r = RingtoneManager.getRingtone(applicationContext, uri)
            r.audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                r.isLooping = true
            }
            r.play()
            ringtone = r

            val v = vibrator
            if (v?.hasVibrator() == true) {
                val pattern = longArrayOf(0, 800, 800)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v.vibrate(VibrationEffect.createWaveform(pattern, 0))
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(pattern, 0)
                }
                vibrating = true
            }
        } catch (_: Exception) {
            stopRinging()
        }
    }

    private fun stopRinging() {
        try {
            ringtone?.stop()
        } catch (_: Exception) {
        }
        ringtone = null
        try {
            vibrator?.cancel()
        } catch (_: Exception) {
        }
        vibrating = false
    }
}
