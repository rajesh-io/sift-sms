package com.sift.sms.sms.receiver

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sift.sms.data.repository.SmsRepository
import com.sift.sms.domain.model.MessageStatus
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Tracks sent and delivered status callbacks from SmsManager PendingIntents.
 */
@AndroidEntryPoint
class SmsStatusReceiver : BroadcastReceiver() {

    @Inject
    lateinit var repository: SmsRepository

    companion object {
        const val ACTION_SMS_SENT = "com.sift.sms.ACTION_SMS_SENT"
        const val ACTION_SMS_DELIVERED = "com.sift.sms.ACTION_SMS_DELIVERED"
        const val EXTRA_LOCAL_MESSAGE_ID = "extra_local_message_id"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val localMessageId = intent.getLongExtra(EXTRA_LOCAL_MESSAGE_ID, -1L)
        if (localMessageId <= 0L) return

        val status = when (intent.action) {
            ACTION_SMS_SENT -> {
                if (resultCode == Activity.RESULT_OK) MessageStatus.SENT else MessageStatus.FAILED
            }
            ACTION_SMS_DELIVERED -> {
                if (resultCode == Activity.RESULT_OK) MessageStatus.DELIVERED else MessageStatus.SENT
            }
            else -> return
        }

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                repository.updateMessageStatus(localMessageId, status)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
