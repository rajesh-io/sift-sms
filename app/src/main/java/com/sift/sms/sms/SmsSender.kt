package com.sift.sms.sms

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.telephony.SmsManager
import com.sift.sms.sms.receiver.SmsStatusReceiver
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class SendSmsResult(
    val dispatched: Boolean,
    val isMultipart: Boolean,
    val partCount: Int,
    val error: String? = null
)

@Singleton
class SmsSender @Inject constructor(
    @ApplicationContext private val context: Context,
    private val roleHelper: SmsRoleHelper
) {
    fun sendSms(
        localMessageId: Long,
        destinationAddress: String,
        body: String,
        subscriptionId: Int = -1
    ): SendSmsResult {
        if (!roleHelper.hasSendSmsPermission()) {
            return SendSmsResult(false, false, 0, "SMS permission is not granted")
        }
        val cleanDest = destinationAddress.trim()
        if (cleanDest.isEmpty() || body.isBlank()) {
            return SendSmsResult(false, false, 0, "Recipient or message is empty")
        }

        return runCatching {
            val manager = obtainSmsManager(subscriptionId)
            val parts = manager.divideMessage(body)
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE

            if (parts.size > 1) {
                val sentIntents = ArrayList<PendingIntent>(parts.size)
                val deliveryIntents = ArrayList<PendingIntent>(parts.size)
                parts.indices.forEach { idx ->
                    val reqBase = (localMessageId.toInt() * 31) + idx
                    sentIntents.add(createSentPendingIntent(reqBase, localMessageId, flags))
                    deliveryIntents.add(createDeliveredPendingIntent(reqBase + 100_000, localMessageId, flags))
                }
                manager.sendMultipartTextMessage(
                    cleanDest,
                    null,
                    parts,
                    sentIntents,
                    deliveryIntents
                )
                SendSmsResult(true, isMultipart = true, partCount = parts.size)
            } else {
                val reqCode = localMessageId.toInt()
                val sentIntent = createSentPendingIntent(reqCode, localMessageId, flags)
                val deliveredIntent = createDeliveredPendingIntent(reqCode + 100_000, localMessageId, flags)
                manager.sendTextMessage(cleanDest, null, body, sentIntent, deliveredIntent)
                SendSmsResult(true, isMultipart = false, partCount = 1)
            }
        }.getOrElse { err ->
            SendSmsResult(false, false, 0, err.localizedMessage ?: "Failed to send SMS")
        }
    }

    private fun obtainSmsManager(subscriptionId: Int): SmsManager {
        return if (subscriptionId >= 0) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java).createForSubscriptionId(subscriptionId)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getSmsManagerForSubscriptionId(subscriptionId)
            }
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
        }
    }

    private fun createSentPendingIntent(reqCode: Int, localMessageId: Long, flags: Int): PendingIntent {
        val intent = Intent(context, SmsStatusReceiver::class.java).apply {
            action = SmsStatusReceiver.ACTION_SMS_SENT
            putExtra(SmsStatusReceiver.EXTRA_LOCAL_MESSAGE_ID, localMessageId)
        }
        return PendingIntent.getBroadcast(context, reqCode, intent, flags)
    }

    private fun createDeliveredPendingIntent(reqCode: Int, localMessageId: Long, flags: Int): PendingIntent {
        val intent = Intent(context, SmsStatusReceiver::class.java).apply {
            action = SmsStatusReceiver.ACTION_SMS_DELIVERED
            putExtra(SmsStatusReceiver.EXTRA_LOCAL_MESSAGE_ID, localMessageId)
        }
        return PendingIntent.getBroadcast(context, reqCode, intent, flags)
    }
}
