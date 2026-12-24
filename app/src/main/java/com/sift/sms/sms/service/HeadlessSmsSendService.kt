package com.sift.sms.sms.service

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.telephony.TelephonyManager
import com.sift.sms.data.repository.SmsRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Required service for Android's Default SMS App role.
 * Supports "Respond via message" quick replies directly from the incoming call screen.
 */
@AndroidEntryPoint
class HeadlessSmsSendService : Service() {

    @Inject
    lateinit var repository: SmsRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == TelephonyManager.ACTION_RESPOND_VIA_MESSAGE) {
            val destination = intent.data?.schemeSpecificPart?.substringBefore("?")?.trim()
            val message = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()
            if (!destination.isNullOrEmpty() && !message.isNullOrEmpty()) {
                scope.launch {
                    try {
                        repository.sendMessage(address = destination, body = message)
                    } finally {
                        stopSelf(startId)
                    }
                }
                return START_NOT_STICKY
            }
        }
        stopSelf(startId)
        return START_NOT_STICKY
    }
}
