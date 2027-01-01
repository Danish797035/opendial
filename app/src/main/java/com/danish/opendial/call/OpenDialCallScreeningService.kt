package com.danish.opendial.call

import android.Manifest
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallScreeningService
import android.telecom.TelecomManager
import android.telephony.PhoneNumberUtils
import android.telephony.TelephonyManager
import com.danish.opendial.data.CustomizationStore
import com.danish.opendial.data.PrefsStore
import com.danish.opendial.util.SpamShield
import com.danish.opendial.util.SystemState
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Handles blocked numbers, prefix/wildcard spam rules, private callers, VIP bypass,
 * and reject rules of active call profiles when OpenDial holds the call screening role.
 * All screening decisions run 100% locally off the main thread and fail open on error.
 */
class OpenDialCallScreeningService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        // Immediately allow outgoing calls and emergency callback mode calls.
        val isNonIncoming = try {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                callDetails.callDirection != Call.Details.DIRECTION_INCOMING
        } catch (_: Exception) {
            true
        }
        val isEcbm = try {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1 &&
                (callDetails.callProperties and Call.Details.PROPERTY_EMERGENCY_CALLBACK_MODE) != 0
        } catch (_: Exception) {
            true
        }
        if (isNonIncoming || isEcbm) {
            allowCall(callDetails)
            return
        }

        val app = applicationContext
        val task = Runnable {
            try {
                screenOnBackground(app, callDetails)
            } catch (_: Exception) {
                allowCall(callDetails)
            }
        }
        try {
            executor.execute(task)
        } catch (_: Exception) {
            allowCall(callDetails)
        }
    }

    private fun screenOnBackground(app: Context, callDetails: Call.Details) {
        val number = try {
            callDetails.handle?.schemeSpecificPart?.let { Uri.decode(it) }?.trim().orEmpty()
        } catch (_: Exception) {
            ""
        }

        if (number.isNotEmpty() && isEmergencyOrError(app, number)) {
            allowCall(callDetails)
            return
        }

        val presentation = try {
            callDetails.handlePresentation
        } catch (_: Exception) {
            TelecomManager.PRESENTATION_ALLOWED
        }
        val lower = number.lowercase(Locale.US)
        val isWithheldLabel = number.isNotEmpty() &&
            number.none { it.isDigit() } &&
            PRIVATE_LABELS.any { lower == it || lower.contains(it) }
        val key = CustomizationStore.keyOf(number)
        val effectivePrivate = presentation == TelecomManager.PRESENTATION_RESTRICTED ||
            presentation == TelecomManager.PRESENTATION_UNKNOWN ||
            isWithheldLabel ||
            key.isEmpty()

        val store = CustomizationStore(app)
        val data = store.load()

        val vipKeys = if (!effectivePrivate) {
            try {
                PrefsStore(app).getFavourites()
                    .map { CustomizationStore.keyOf(it.number) }
                    .filter { it.isNotEmpty() }
                    .toSet()
            } catch (_: Exception) {
                emptySet()
            }
        } else {
            emptySet()
        }
        val isVip = !effectivePrivate && key.isNotEmpty() && key in vipKeys

        val activeProfiles = data.profiles.filter {
            it.enabled && it.action != "none" && store.matchesProfile(it, System.currentTimeMillis())
        }
        val profileRejectAll = activeProfiles.any { it.action == "reject_all" }
        val rawRejectUnknown = activeProfiles.any { it.action == "reject_unknown" }

        var effectiveRejectUnknown = rawRejectUnknown
        var isKnown = false
        if (!effectivePrivate && rawRejectUnknown) {
            if (!SystemState.isGranted(app, Manifest.permission.READ_CONTACTS)) {
                // Fail open when contacts permission is missing so saved contacts are never rejected.
                effectiveRejectUnknown = false
            } else {
                val lookup = lookupIsKnownContact(app, number)
                if (lookup == null) {
                    // Fail open if PhoneLookup fails or returns a null cursor.
                    effectiveRejectUnknown = false
                } else {
                    isKnown = lookup
                }
            }
        }

        val decision = SpamShield.evaluate(
            normalizedKey = if (effectivePrivate) "" else key,
            rawNumber = if (effectivePrivate) "" else number,
            blockedNumbers = data.blockedNumbers.toSet(),
            blockedPrefixes = data.blockedPrefixes,
            blockPrivateNumbers = data.settings.blockPrivateNumbers,
            vipBypassSpamShield = data.settings.vipBypassSpamShield,
            isVip = isVip,
            isKnownContact = isKnown,
            profileRejectAll = profileRejectAll,
            profileRejectUnknown = effectiveRejectUnknown
        )
        respond(callDetails, decision.reject)
    }

    private fun isEmergencyOrError(context: Context, number: String): Boolean = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.getSystemService(TelephonyManager::class.java)?.isEmergencyNumber(number) == true
        } else {
            @Suppress("DEPRECATION")
            PhoneNumberUtils.isEmergencyNumber(number)
        }
    } catch (_: Exception) {
        // Fail open on screening so an emergency call is never blocked.
        true
    }

    private fun lookupIsKnownContact(context: Context, number: String): Boolean? = try {
        val uri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(number)
        )
        context.contentResolver.query(
            uri,
            arrayOf(ContactsContract.PhoneLookup._ID),
            null,
            null,
            null
        )?.use { cursor -> cursor.moveToFirst() }
    } catch (_: Exception) {
        null
    }

    private fun allowCall(callDetails: Call.Details) {
        respond(callDetails, reject = false)
    }

    private fun respond(callDetails: Call.Details, reject: Boolean) {
        val response = CallResponse.Builder()
            .setDisallowCall(reject)
            .setRejectCall(reject)
            .setSilenceCall(reject)
            .setSkipCallLog(false)
            .setSkipNotification(reject)
            .build()
        try {
            respondToCall(callDetails, response)
        } catch (_: Exception) {
        }
    }

    companion object {
        private val PRIVATE_LABELS = setOf(
            "anonymous",
            "restricted",
            "private",
            "unknown",
            "withheld",
            "unavailable"
        )
        private val executor = Executors.newFixedThreadPool(2) { runnable ->
            Thread(runnable, "OpenDialCallScreening").apply { isDaemon = true }
        }
    }
}
