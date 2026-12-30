package com.danish.opendial.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import androidx.core.content.ContextCompat

/**
 * Dual-SIM helpers built on TelecomManager.callCapablePhoneAccounts.
 * All queries are local and gracefully return empty when READ_PHONE_STATE is missing.
 */
object SimUtils {

    data class SimAccount(
        val handle: PhoneAccountHandle,
        val label: String,
        val slotNumber: Int
    )

    fun listSimAccounts(context: Context): List<SimAccount> {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return emptyList()
        return try {
            val telecom = context.applicationContext.getSystemService(TelecomManager::class.java)
                ?: return emptyList()
            val accounts = telecom.callCapablePhoneAccounts ?: return emptyList()
            accounts.mapIndexed { idx, handle ->
                val info = try {
                    telecom.getPhoneAccount(handle)
                } catch (_: Exception) {
                    null
                }
                val label = info?.label?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                    ?: "SIM ${idx + 1}"
                SimAccount(handle = handle, label = label, slotNumber = idx + 1)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** Places an outgoing call using an explicit SIM [PhoneAccountHandle] when OpenDial is default dialer. */
    fun placeCallWithSim(context: Context, rawNumber: String, handle: PhoneAccountHandle): Boolean {
        val number = rawNumber.trim()
        if (number.isEmpty()) return false
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return false
        return try {
            val telecom = context.applicationContext.getSystemService(TelecomManager::class.java)
                ?: return false
            val extras = Bundle().apply {
                putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, handle)
            }
            telecom.placeCall(Uri.fromParts("tel", number, null), extras)
            true
        } catch (_: Exception) {
            false
        }
    }
}
