package com.sift.sms.sms.notification

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import com.sift.sms.MainActivity
import com.sift.sms.R
import com.sift.sms.domain.model.NotificationPrivacy
import com.sift.sms.domain.model.SmsCategory
import com.sift.sms.sms.SmsRoleHelper
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context,
    private val roleHelper: SmsRoleHelper
) {
    companion object {
        const val CHANNEL_PERSONAL = "sift_personal"
        const val CHANNEL_OTP = "sift_otp"
        const val CHANNEL_TRANSACTIONS = "sift_transactions"
        const val CHANNEL_PROMOTIONS = "sift_promotions"
        const val CHANNEL_OTHER = "sift_other"

        const val GROUP_KEY_SMS = "com.sift.sms.GROUP_MESSAGES"
        const val SUMMARY_NOTIFICATION_ID = 10_000

        const val ACTION_MARK_READ = "com.sift.sms.ACTION_MARK_READ"
        const val ACTION_COPY_OTP = "com.sift.sms.ACTION_COPY_OTP"
        const val ACTION_REPLY = "com.sift.sms.ACTION_REPLY"
        const val KEY_REPLY_TEXT = "key_reply_text"

        const val EXTRA_THREAD_ID = "extra_thread_id"
        const val EXTRA_ADDRESS = "extra_address"
        const val EXTRA_OTP_CODE = "extra_otp_code"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }

    fun ensureChannelsCreated() {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channels = listOf(
            NotificationChannel(
                CHANNEL_PERSONAL,
                context.getString(R.string.notification_channel_personal),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_personal_desc)
                enableVibration(true)
            },
            NotificationChannel(
                CHANNEL_OTP,
                context.getString(R.string.notification_channel_otp),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_otp_desc)
                enableVibration(true)
            },
            NotificationChannel(
                CHANNEL_TRANSACTIONS,
                context.getString(R.string.notification_channel_transactions),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_transactions_desc)
            },
            NotificationChannel(
                CHANNEL_PROMOTIONS,
                context.getString(R.string.notification_channel_promotions),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.notification_channel_promotions_desc)
                setShowBadge(false)
            },
            NotificationChannel(
                CHANNEL_OTHER,
                context.getString(R.string.notification_channel_other),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_other_desc)
            }
        )
        manager.createNotificationChannels(channels)
    }

    @SuppressLint("MissingPermission")
    fun showIncomingMessageNotification(
        threadId: Long,
        address: String,
        displayName: String,
        body: String,
        category: SmsCategory,
        otpCode: String?,
        privacy: NotificationPrivacy,
        notificationsEnabled: Boolean,
        promoNotificationsEnabled: Boolean
    ) {
        if (!notificationsEnabled || !roleHelper.hasNotificationPermission()) return
        if (category == SmsCategory.PROMOTIONS && !promoNotificationsEnabled) return

        ensureChannelsCreated()

        val channelId = when (category) {
            SmsCategory.PERSONAL -> CHANNEL_PERSONAL
            SmsCategory.OTP -> CHANNEL_OTP
            SmsCategory.TRANSACTIONS -> CHANNEL_TRANSACTIONS
            SmsCategory.TRAVEL -> CHANNEL_TRANSACTIONS
            SmsCategory.PROMOTIONS -> CHANNEL_PROMOTIONS
            SmsCategory.OTHER -> CHANNEL_OTHER
        }

        val notificationId = notificationIdForThread(threadId)

        val newMessageText = context.getString(R.string.notification_new_message)
        val appName = context.getString(R.string.app_name)
        val (title, text) = when (privacy) {
            NotificationPrivacy.FULL -> displayName to body
            NotificationPrivacy.SENDER_ONLY -> displayName to newMessageText
            NotificationPrivacy.HIDDEN -> appName to newMessageText
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_THREAD_ID, threadId)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(contentPendingIntent)
            .setAutoCancel(true)
            .setGroup(GROUP_KEY_SMS)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(
                if (category == SmsCategory.PERSONAL || category == SmsCategory.OTP) {
                    NotificationCompat.PRIORITY_HIGH
                } else {
                    NotificationCompat.PRIORITY_DEFAULT
                }
            )
            .setVisibility(
                if (privacy == NotificationPrivacy.FULL) {
                    NotificationCompat.VISIBILITY_PRIVATE
                } else {
                    NotificationCompat.VISIBILITY_SECRET
                }
            )

        // Action 1: Mark as read
        val markReadIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = ACTION_MARK_READ
            putExtra(EXTRA_THREAD_ID, threadId)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        builder.addAction(
            0,
            context.getString(R.string.notification_action_mark_read),
            PendingIntent.getBroadcast(
                context,
                notificationId + 1,
                markReadIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )

        // Action 2: Copy OTP (if detected & full privacy) or Reply (for personal/numeric)
        if (!otpCode.isNullOrBlank() && privacy == NotificationPrivacy.FULL) {
            val copyIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                action = ACTION_COPY_OTP
                putExtra(EXTRA_OTP_CODE, otpCode)
                putExtra(EXTRA_THREAD_ID, threadId)
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            }
            builder.addAction(
                0,
                context.getString(R.string.notification_action_copy_code, otpCode),
                PendingIntent.getBroadcast(
                    context,
                    notificationId + 2,
                    copyIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
        } else if (category == SmsCategory.PERSONAL) {
            val replyLabel = context.getString(R.string.notification_action_reply)
            val remoteInput = RemoteInput.Builder(KEY_REPLY_TEXT)
                .setLabel(replyLabel)
                .build()
            val replyIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                action = ACTION_REPLY
                putExtra(EXTRA_THREAD_ID, threadId)
                putExtra(EXTRA_ADDRESS, address)
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            }
            val replyPendingIntent = PendingIntent.getBroadcast(
                context,
                notificationId + 3,
                replyIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            val replyAction = NotificationCompat.Action.Builder(0, replyLabel, replyPendingIntent)
                .addRemoteInput(remoteInput)
                .build()
            builder.addAction(replyAction)
        }

        val manager = NotificationManagerCompat.from(context)
        manager.notify(notificationId, builder.build())

        // Group summary notification
        val summary = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(appName)
            .setContentText(context.getString(R.string.notification_new_messages))
            .setGroup(GROUP_KEY_SMS)
            .setGroupSummary(true)
            .setAutoCancel(true)
            .build()
        manager.notify(SUMMARY_NOTIFICATION_ID, summary)
    }

    fun cancelThreadNotification(threadId: Long) {
        NotificationManagerCompat.from(context).cancel(notificationIdForThread(threadId))
    }

    private fun notificationIdForThread(threadId: Long): Int =
        (20_000 + (threadId % 50_000).toInt()).coerceAtLeast(20_000)
}
