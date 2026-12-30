package com.danish.opendial.call

import android.net.Uri
import android.telecom.Call
import android.telecom.CallScreeningService
import com.danish.opendial.data.ContactsRepository
import com.danish.opendial.data.CustomizationStore
import com.danish.opendial.data.PrefsStore
import com.danish.opendial.util.SpamShield

/**
 * Handles blocked numbers, prefix/wildcard spam rules, private callers, VIP bypass,
 * and reject rules of active call profiles when OpenDial holds the call screening role.
 * All screening decisions run 100% locally.
 */
class OpenDialCallScreeningService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        val number = try {
            callDetails.handle?.schemeSpecificPart?.let { Uri.decode(it) }.orEmpty()
        } catch (_: Exception) {
            ""
        }
        val store = CustomizationStore(this)
        val data = store.load()
        val key = CustomizationStore.keyOf(number)

        val vipKeys = try {
            PrefsStore(this).getFavourites()
                .map { CustomizationStore.keyOf(it.number) }
                .filter { it.isNotEmpty() }
                .toSet()
        } catch (_: Exception) {
            emptySet()
        }
        val isVip = key.isNotEmpty() && key in vipKeys

        val activeProfiles = data.profiles.filter {
            it.enabled && it.action != "none" && store.matchesProfile(it, System.currentTimeMillis())
        }
        val profileRejectAll = activeProfiles.any { it.action == "reject_all" }
        val profileRejectUnknown = activeProfiles.any { it.action == "reject_unknown" }
        val isKnown = if (key.isNotEmpty() && profileRejectUnknown) {
            ContactsRepository.lookupName(this, number) != null
        } else {
            false
        }

        val decision = SpamShield.evaluate(
            normalizedKey = key,
            rawNumber = number,
            blockedNumbers = data.blockedNumbers.toSet(),
            blockedPrefixes = data.blockedPrefixes,
            blockPrivateNumbers = data.settings.blockPrivateNumbers,
            vipBypassSpamShield = data.settings.vipBypassSpamShield,
            isVip = isVip,
            isKnownContact = isKnown,
            profileRejectAll = profileRejectAll,
            profileRejectUnknown = profileRejectUnknown
        )
        val reject = decision.reject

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
}
