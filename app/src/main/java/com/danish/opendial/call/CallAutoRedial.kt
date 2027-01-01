package com.danish.opendial.call

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.telecom.TelecomManager
import android.telephony.PhoneNumberUtils
import android.telephony.TelephonyManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.danish.opendial.MainActivity
import com.danish.opendial.R
import com.danish.opendial.data.CustomizationStore
import com.danish.opendial.util.SystemState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Schedules automatic redial when an outgoing call ends busy or with a network error. */
object CallAutoRedial {

    private const val CHANNEL_ID = "opendial_auto_redial"
    private const val NOTIFICATION_ID = 2002

    private val handler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pending: Runnable? = null
    private var pendingNumber: String? = null
    private var lastAppContext: Context? = null
    private var attempts = 0
    private var lastFailedNumber: String? = null
    private var lastFailedAt = 0L
    private var generation = 0L

    fun schedule(context: Context, number: String, intervalMs: Int, maxCount: Int) {
        val app = context.applicationContext
        lastAppContext = app
        if (isEmergencyFailClosed(app, number)) {
            cancel(app)
            return
        }
        val now = System.currentTimeMillis()
        if (number == lastFailedNumber && now - lastFailedAt < 15 * 60_000L) {
            attempts += 1
        } else {
            attempts = 1
            lastFailedNumber = number
        }
        lastFailedAt = now
        if (attempts > maxCount) {
            cancel(app)
            return
        }
        cancelPendingOnly()
        val myGen = ++generation
        val delay = intervalMs.coerceIn(1000, 30_000).toLong()
        val runnable = Runnable {
            pending = null
            pendingNumber = null
            cancelNotification(app)
            if (generation != myGen) return@Runnable
            if (InCallManager.state.value != null) return@Runnable
            if (!SystemState.isGranted(app, Manifest.permission.CALL_PHONE)) return@Runnable
            if (isEmergencyFailClosed(app, number)) return@Runnable
            scope.launch {
                val stillEnabled = try {
                    CustomizationStore(app).load().settings.autoRedial
                } catch (_: Exception) {
                    false
                }
                if (!stillEnabled) return@launch
                handler.post {
                    if (generation != myGen) return@post
                    if (InCallManager.state.value != null) return@post
                    if (!SystemState.isGranted(app, Manifest.permission.CALL_PHONE)) return@post
                    if (isEmergencyFailClosed(app, number)) return@post
                    try {
                        val telecom = app.getSystemService(TelecomManager::class.java)
                        telecom?.placeCall(Uri.fromParts("tel", number, null), Bundle())
                    } catch (_: Exception) {
                    }
                }
            }
        }
        pending = runnable
        pendingNumber = number
        showNotification(app, number, delay, attempts, maxCount)
        handler.postDelayed(runnable, delay)
    }

    fun cancelIfOther(context: Context, number: String) {
        if (pending != null || (!pendingNumber.isNullOrEmpty() && (number.isBlank() || pendingNumber != number))) {
            cancel(context)
        }
    }

    fun cancel(context: Context) {
        val app = context.applicationContext
        lastAppContext = app
        generation++
        cancelPendingOnly()
        pendingNumber = null
        attempts = 0
        lastFailedNumber = null
        lastFailedAt = 0L
        cancelNotification(app)
    }

    fun onCallConnected(context: Context?, number: String) {
        val app = context?.applicationContext ?: lastAppContext
        if (pending != null || pendingNumber == number || lastFailedNumber == number || pendingNumber != null) {
            generation++
            cancelPendingOnly()
            pendingNumber = null
            attempts = 0
            lastFailedNumber = null
            lastFailedAt = 0L
        }
        if (app != null) cancelNotification(app)
    }

    fun onCallAttempted(number: String, context: Context? = null) {
        val app = context?.applicationContext ?: lastAppContext
        if (context != null) lastAppContext = app
        if (pending != null || (!pendingNumber.isNullOrEmpty() && (number.isBlank() || pendingNumber != number))) {
            generation++
            cancelPendingOnly()
            pendingNumber = null
            attempts = 0
            lastFailedNumber = null
            lastFailedAt = 0L
            if (app != null) cancelNotification(app)
        }
    }

    private fun isEmergencyFailClosed(context: Context, number: String): Boolean = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.getSystemService(TelephonyManager::class.java)?.isEmergencyNumber(number) == true
        } else {
            @Suppress("DEPRECATION")
            PhoneNumberUtils.isEmergencyNumber(number)
        }
    } catch (_: Exception) {
        // Fail closed for auto-redial: never repeatedly redial when emergency status cannot be verified.
        true
    }

    private fun cancelPendingOnly() {
        pending?.let { handler.removeCallbacks(it) }
        pending = null
    }

    private fun cancelNotification(context: Context) {
        try {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        } catch (_: Exception) {
        }
    }

    private fun showNotification(context: Context, number: String, delayMs: Long, attempt: Int, max: Int) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager?.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Auto redial",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Shown while OpenDial waits to redial a busy number"
                    lockscreenVisibility = Notification.VISIBILITY_PRIVATE
                }
            )
        }
        val open = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val openPending = PendingIntent.getActivity(
            context, 44, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val cancel = PendingIntent.getBroadcast(
            context,
            45,
            Intent(context, CallActionReceiver::class.java).setAction(CallActionReceiver.ACTION_CANCEL_AUTO_REDIAL),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val seconds = (delayMs / 1000L).coerceAtLeast(1L)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_call)
            .setContentTitle("Auto redialing $number")
            .setContentText("Attempt $attempt of $max · redialing in ${seconds}s")
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(
                NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_call)
                    .setContentTitle("Auto redial scheduled")
                    .setContentText("Unlock to view details")
                    .build()
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPending)
            .addAction(R.drawable.ic_close, "Cancel", cancel)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
        }
    }
}
