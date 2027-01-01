package com.danish.opendial.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.telecom.PhoneAccount
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.telephony.SubscriptionManager
import android.util.Log
import androidx.core.content.ContextCompat

/**
 * Dual-SIM helpers built on TelecomManager.callCapablePhoneAccounts.
 * All queries are local and gracefully return empty when READ_PHONE_STATE is missing.
 */
object SimUtils {

    private const val TAG = "SimUtils"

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
            val app = context.applicationContext
            val telecom = app.getSystemService(TelecomManager::class.java)
                ?: return emptyList()
            val accounts = telecom.callCapablePhoneAccounts ?: return emptyList()
            val withInfo = accounts.map { handle ->
                val info = try {
                    telecom.getPhoneAccount(handle)
                } catch (_: Exception) {
                    null
                }
                handle to info
            }
            val simOnly = withInfo.filter { (_, info) ->
                info != null && info.hasCapabilities(PhoneAccount.CAPABILITY_SIM_SUBSCRIPTION)
            }
            val candidates = if (simOnly.isNotEmpty()) simOnly else withInfo

            val slotBySubKey = try {
                val subManager = app.getSystemService(SubscriptionManager::class.java)
                val map = HashMap<String, Int>()
                subManager?.activeSubscriptionInfoList.orEmpty().forEach { sub ->
                    if (sub.simSlotIndex >= 0) {
                        val slot = sub.simSlotIndex + 1
                        map[sub.subscriptionId.toString()] = slot
                        val icc = try { sub.iccId } catch (_: Exception) { null }
                        if (!icc.isNullOrBlank()) map[icc] = slot
                    }
                }
                map
            } catch (_: Exception) {
                emptyMap()
            }

            candidates.mapIndexed { idx, (handle, info) ->
                val slotNumber = slotBySubKey[handle.id] ?: (idx + 1)
                val label = info?.label?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                    ?: "SIM $slotNumber"
                SimAccount(handle = handle, label = label, slotNumber = slotNumber)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** Maps Telecom PhoneAccountHandle IDs to 1-based SIM slot numbers (`SIM 1`, `SIM 2`). */
    fun resolveSimSlotMap(context: Context): Map<String, Int> =
        listSimAccounts(context).associate { it.handle.id to it.slotNumber }

    /** Places an outgoing call using an explicit SIM [PhoneAccountHandle] when OpenDial is default dialer. */
    fun placeCallWithSim(context: Context, rawNumber: String, handle: PhoneAccountHandle): Boolean {
        val number = rawNumber.trim()
        if (number.isEmpty()) return false
        if (!SystemState.isDefaultDialer(context)) {
            Log.w(TAG, "placeCallWithSim skipped: app is not default dialer")
            return false
        }
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            Log.w(TAG, "placeCallWithSim skipped: CALL_PHONE permission missing")
            return false
        }
        return try {
            val telecom = context.applicationContext.getSystemService(TelecomManager::class.java)
                ?: return false
            val extras = Bundle().apply {
                putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, handle)
            }
            telecom.placeCall(Uri.fromParts("tel", number, null), extras)
            true
        } catch (e: Exception) {
            Log.w(TAG, "placeCallWithSim failed", e)
            false
        }
    }
}
