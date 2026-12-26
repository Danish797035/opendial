package com.danish.opendial.call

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
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.danish.opendial.MainActivity
import com.danish.opendial.R

/** Schedules automatic redial when an outgoing call ends busy or with a network error. */
object CallAutoRedial {

    private const val CHANNEL_ID = "opendial_auto_redial"
    private const val NOTIFICATION_ID = 2002

    private val handler = Handler(Looper.getMainLooper())
    private var pending: Runnable? = null
    private var pendingNumber: String? = null
    private var attempts = 0
    private var lastFailedNumber: String? = null
    private var lastFailedAt = 0L

    fun schedule(context: Context, number: String, intervalMs: Int, maxCount: Int) {
        val app = context.applicationContext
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
        val delay = intervalMs.coerceIn(1000, 30_000).toLong()
        val runnable = Runnable {
            pending = null
            val ctx = app
            try {
                NotificationManagerCompat.from(ctx).cancel(NOTIFICATION_ID)
            } catch (_: Exception) {
            }
            try {
                val telecom = ctx.getSystemService(TelecomManager::class.java)
                telecom?.placeCall(Uri.fromParts("tel", number, null), Bundle())
            } catch (_: Exception) {
            }
        }
        pending = runnable
        pendingNumber = number
        showNotification(app, number, delay, attempts, maxCount)
        handler.postDelayed(runnable, delay)
    }

    fun cancelIfOther(context: Context, number: String) {
        if (!pendingNumber.isNullOrEmpty() && pendingNumber != number) cancel(context)
    }

    fun cancel(context: Context) {
        val app = context.applicationContext
        cancelPendingOnly()
        pendingNumber = null
        attempts = 0
        lastFailedNumber = null
        try {
            NotificationManagerCompat.from(app).cancel(NOTIFICATION_ID)
        } catch (_: Exception) {
        }
    }

    fun onCallConnected(context: Context?, number: String) {
        if (context == null) return
        if (pendingNumber == number || lastFailedNumber == number || pending == null) {
            cancelPendingOnly()
            pendingNumber = null
            attempts = 0
            lastFailedNumber = null
            try {
                NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
            } catch (_: Exception) {
            }
        }
    }

    fun onCallAttempted(number: String) {
        if (pendingNumber != null && pendingNumber != number) {
            cancelPendingOnly()
            pendingNumber = null
        }
    }

    private fun cancelPendingOnly() {
        pending?.let { handler.removeCallbacks(it) }
        pending = null
    }

    private fun showNotification(context: Context, number: String, delayMs: Long, attempt: Int, max: Int) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager?.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Auto redial",
                    NotificationManager.IMPORTANCE_LOW
                ).apply { description = "Shown while OpenDial waits to redial a busy number" }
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
