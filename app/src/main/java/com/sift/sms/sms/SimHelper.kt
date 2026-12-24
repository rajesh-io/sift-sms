package com.sift.sms.sms

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.telephony.SubscriptionManager
import com.sift.sms.domain.model.SimInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SimHelper @Inject constructor(
    @ApplicationContext private val context: Context,
    private val roleHelper: SmsRoleHelper
) {
    @SuppressLint("MissingPermission")
    fun getActiveSims(): List<SimInfo> {
        if (!roleHelper.hasPhoneStatePermission()) return emptyList()
        return runCatching {
            val sm = context.getSystemService(SubscriptionManager::class.java) ?: return emptyList()
            val list = sm.activeSubscriptionInfoList ?: return emptyList()
            list.map { info ->
                val num = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    sm.getPhoneNumber(info.subscriptionId).takeIf { it.isNotBlank() }
                } else {
                    @Suppress("DEPRECATION")
                    info.number?.takeIf { it.isNotBlank() }
                }
                SimInfo(
                    subscriptionId = info.subscriptionId,
                    slotIndex = info.simSlotIndex,
                    displayName = info.displayName?.toString()?.takeIf { it.isNotBlank() }
                        ?: "SIM ${info.simSlotIndex + 1}",
                    carrierName = info.carrierName?.toString().orEmpty(),
                    number = num
                )
            }.sortedBy { it.slotIndex }
        }.getOrDefault(emptyList())
    }
}
