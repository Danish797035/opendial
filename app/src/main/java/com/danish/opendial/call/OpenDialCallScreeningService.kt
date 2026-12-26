package com.danish.opendial.call

import android.net.Uri
import android.telecom.Call
import android.telecom.CallScreeningService
import com.danish.opendial.data.ContactsRepository
import com.danish.opendial.data.CustomizationStore

/**
 * Handles blocked numbers and the reject rules of active call profiles when the user
 * has granted OpenDial the call screening role. All decisions are local.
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

        val blocked = key.isNotEmpty() && key in data.blockedNumbers
        val activeProfiles = data.profiles.filter {
            it.enabled && it.action != "none" && store.matchesProfile(it, System.currentTimeMillis())
        }
        val rejectAll = activeProfiles.any { it.action == "reject_all" }
        var rejectUnknown = activeProfiles.any { it.action == "reject_unknown" }
        if (rejectUnknown && key.isNotEmpty()) {
            val known = ContactsRepository.lookupName(this, number) != null
            if (known) rejectUnknown = false
        } else if (rejectUnknown && key.isEmpty()) {
            // Private/unknown caller: keep the call allowed so the user can decide.
            rejectUnknown = false
        }
        val reject = blocked || rejectAll || rejectUnknown

        val response = CallResponse.Builder()
            .setDisallowCall(reject)
            .setRejectCall(reject)
            .setSilenceCall(reject)
            .setSkipCallLog(false)
            .setSkipNotification(false)
            .build()
        try {
            respondToCall(callDetails, response)
        } catch (_: Exception) {
        }
    }
}
