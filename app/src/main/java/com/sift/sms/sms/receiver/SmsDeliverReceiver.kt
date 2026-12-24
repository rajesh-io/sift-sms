package com.sift.sms.sms.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.sift.sms.data.repository.SmsRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Required BroadcastReceiver for Android's Default SMS App role.
 * Reassembles multipart PDUs by sender and delegates to [SmsRepository].
 */
@AndroidEntryPoint
class SmsDeliverReceiver : BroadcastReceiver() {

    @Inject
    lateinit var repository: SmsRepository

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_DELIVER_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        val pendingResult = goAsync()
        var subscriptionId = intent.getIntExtra("subscription", -1)
        if (subscriptionId < 0) {
            subscriptionId = intent.getIntExtra("android.telephony.extra.SUBSCRIPTION_INDEX", -1)
        }
        if (subscriptionId < 0) {
            subscriptionId = intent.getIntExtra("sub_id", -1)
        }

        val grouped = LinkedHashMap<String, StringBuilder>()
        var latestTimestamp = System.currentTimeMillis()
        for (sms in messages) {
            val sender = sms.displayOriginatingAddress ?: sms.originatingAddress ?: "Unknown"
            grouped.getOrPut(sender) { StringBuilder() }.append(sms.displayMessageBody ?: sms.messageBody.orEmpty())
            if (sms.timestampMillis > 0L) latestTimestamp = sms.timestampMillis
        }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                for ((sender, bodyBuilder) in grouped) {
                    repository.handleIncomingSms(
                        address = sender,
                        body = bodyBuilder.toString(),
                        timestamp = latestTimestamp,
                        subscriptionId = subscriptionId
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
