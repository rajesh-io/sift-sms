package com.sift.sms.sms.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Required WAP_PUSH_DELIVER receiver for Android's Default SMS App role.
 * MMS binary transport is intentionally not implemented in this offline-first SMS phase.
 */
class MmsDeliverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Acknowledge broadcast safely as required by the SMS role contract.
    }
}
