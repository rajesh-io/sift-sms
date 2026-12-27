package com.sift.sms.sms.notification

import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.app.RemoteInput
import com.sift.sms.R
import com.sift.sms.data.repository.SmsRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class NotificationActionReceiver : BroadcastReceiver() {

    @Inject
    lateinit var repository: SmsRepository

    @Inject
    lateinit var notificationHelper: NotificationHelper

    override fun onReceive(context: Context, intent: Intent) {
        val threadId = intent.getLongExtra(NotificationHelper.EXTRA_THREAD_ID, -1L)
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    NotificationHelper.ACTION_MARK_READ -> {
                        if (threadId > 0L) {
                            repository.markConversationsRead(listOf(threadId))
                        }
                    }
                    NotificationHelper.ACTION_COPY_OTP -> {
                        val otp = intent.getStringExtra(NotificationHelper.EXTRA_OTP_CODE)
                        if (!otp.isNullOrBlank()) {
                            val clipboard = context.getSystemService(ClipboardManager::class.java)
                            clipboard?.setPrimaryClip(ClipData.newPlainText("OTP", otp))
                            CoroutineScope(Dispatchers.Main).launch {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.toast_otp_copied, otp),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                        if (threadId > 0L) {
                            repository.markConversationsRead(listOf(threadId))
                        }
                    }
                    NotificationHelper.ACTION_REPLY -> {
                        val replyText = RemoteInput.getResultsFromIntent(intent)
                            ?.getCharSequence(NotificationHelper.KEY_REPLY_TEXT)
                            ?.toString()
                            ?.trim()
                        val address = intent.getStringExtra(NotificationHelper.EXTRA_ADDRESS)
                        if (!replyText.isNullOrEmpty() && !address.isNullOrBlank()) {
                            repository.sendMessage(address = address, body = replyText)
                            if (threadId > 0L) {
                                repository.markConversationsRead(listOf(threadId))
                                notificationHelper.cancelThreadNotification(threadId)
                            }
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
