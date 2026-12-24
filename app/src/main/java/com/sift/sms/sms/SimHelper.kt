package com.sift.sms.sms

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import com.sift.sms.domain.model.SimInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SimHelper @Inject constructor(
    @ApplicationContext private val context: Context,
    private val roleHelper: SmsRoleHelper
) {
    fun hasPhoneStatePermission(): Boolean = roleHelper.hasPhoneStatePermission()

    @SuppressLint("MissingPermission")
    fun getActiveSims(): List<SimInfo> {
        if (!roleHelper.hasPhoneStatePermission()) return emptyList()
        return runCatching {
            val sm = context.getSystemService(SubscriptionManager::class.java) ?: return emptyList()
            val list = sm.activeSubscriptionInfoList ?: return emptyList()
            list.map { info ->
                // Guard getPhoneNumber separately: on Android 13+ (API 33+) it throws
                // SecurityException unless READ_PHONE_NUMBERS is also granted.
                val num = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        sm.getPhoneNumber(info.subscriptionId).takeIf { it.isNotBlank() }
                    } else {
                        @Suppress("DEPRECATION")
                        info.number?.takeIf { it.isNotBlank() }
                    }
                }.getOrNull()

                val slot = info.simSlotIndex.coerceAtLeast(0)
                val carrier = info.carrierName?.toString()?.trim().orEmpty()
                val label = info.displayName?.toString()?.trim()?.takeIf { it.isNotBlank() }
                    ?: "SIM ${slot + 1}"

                SimInfo(
                    subscriptionId = info.subscriptionId,
                    slotIndex = slot,
                    displayName = label,
                    carrierName = carrier,
                    number = num
                )
            }.sortedBy { it.slotIndex }
        }.getOrDefault(emptyList())
    }

    /** Best-effort SIM count even before READ_PHONE_STATE is granted (API 30+). */
    fun getSimSlotCount(): Int = runCatching {
        val tm = context.getSystemService(TelephonyManager::class.java) ?: return 1
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            tm.activeModemCount.coerceAtLeast(1)
        } else {
            @Suppress("DEPRECATION")
            tm.phoneCount.coerceAtLeast(1)
        }
    }.getOrDefault(1)

    /**
     * Resolves a human-readable SIM label ("SIM 1", "SIM 2") for a message's subscriptionId.
     */
    fun resolveSimLabel(subscriptionId: Int, sims: List<SimInfo> = getActiveSims()): String? {
        if (subscriptionId < 0) return null
        val match = sims.firstOrNull { it.subscriptionId == subscriptionId }
        if (match != null) {
            return "SIM ${match.slotIndex + 1}"
        }
        // Fallback for messages whose subscriptionId was recorded before SIM swap or matches slot index directly
        if (sims.size == 1) {
            return "SIM ${sims.first().slotIndex + 1}"
        }
        return null
    }
}
