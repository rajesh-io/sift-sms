package com.sift.sms.sms

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.Telephony
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class SystemSmsRecord(
    val systemId: Long,
    val threadId: Long,
    val address: String,
    val body: String,
    val timestamp: Long,
    val type: Int, // 1 = inbox, 2 = sent, 3 = draft, 4 = outbox, 5 = failed, 6 = queued
    val isRead: Boolean,
    val status: Int, // -1 none, 0 complete, 32 pending, 64 failed
    val subscriptionId: Int
)

/**
 * Reads and writes Android's authoritative Telephony SMS ContentProvider.
 * Gracefully handles missing READ_SMS permission or non-default SMS role restrictions.
 */
@Singleton
class SmsContentProviderDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val roleHelper: SmsRoleHelper
) {
    private val smsProjection = arrayOf(
        Telephony.Sms._ID,
        Telephony.Sms.THREAD_ID,
        Telephony.Sms.ADDRESS,
        Telephony.Sms.BODY,
        Telephony.Sms.DATE,
        Telephony.Sms.TYPE,
        Telephony.Sms.READ,
        Telephony.Sms.STATUS,
        Telephony.Sms.SUBSCRIPTION_ID
    )

    fun queryMessages(sinceTimestamp: Long = 0L, limit: Int = 2500): List<SystemSmsRecord> {
        if (!roleHelper.hasReadSmsPermission()) return emptyList()
        val selection = if (sinceTimestamp > 0L) "${Telephony.Sms.DATE} > ?" else null
        val selectionArgs = if (sinceTimestamp > 0L) arrayOf(sinceTimestamp.toString()) else null
        val sortOrder = "${Telephony.Sms.DATE} DESC"

        val results = ArrayList<SystemSmsRecord>(256)
        runCatching {
            context.contentResolver.query(
                Telephony.Sms.CONTENT_URI,
                smsProjection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(Telephony.Sms._ID)
                val threadIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.THREAD_ID)
                val addrIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                val bodyIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
                val dateIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)
                val typeIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.TYPE)
                val readIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.READ)
                val statusIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.STATUS)
                val subIdx = cursor.getColumnIndex(Telephony.Sms.SUBSCRIPTION_ID)

                var count = 0
                while (cursor.moveToNext() && count < limit) {
                    val address = cursor.getString(addrIdx)?.trim().orEmpty()
                    val body = cursor.getString(bodyIdx).orEmpty()
                    if (address.isEmpty() && body.isEmpty()) continue
                    results.add(
                        SystemSmsRecord(
                            systemId = cursor.getLong(idIdx),
                            threadId = cursor.getLong(threadIdx),
                            address = address.ifEmpty { "Unknown" },
                            body = body,
                            timestamp = cursor.getLong(dateIdx),
                            type = cursor.getInt(typeIdx),
                            isRead = cursor.getInt(readIdx) == 1,
                            status = cursor.getInt(statusIdx),
                            subscriptionId = if (subIdx >= 0) cursor.getInt(subIdx) else -1
                        )
                    )
                    count++
                }
            }
        }
        return results
    }

    fun getOrCreateThreadId(address: String): Long {
        return runCatching {
            Telephony.Threads.getOrCreateThreadId(context, address)
        }.getOrElse {
            address.hashCode().toLong().let { h -> if (h == 0L) 1L else kotlin.math.abs(h) }
        }
    }

    fun insertIncomingSms(
        address: String,
        body: String,
        timestamp: Long,
        subscriptionId: Int,
        isRead: Boolean = false
    ): Long? {
        if (!roleHelper.isDefaultSmsApp()) return null
        return runCatching {
            val values = ContentValues().apply {
                put(Telephony.Sms.ADDRESS, address)
                put(Telephony.Sms.BODY, body)
                put(Telephony.Sms.DATE, timestamp)
                put(Telephony.Sms.READ, if (isRead) 1 else 0)
                put(Telephony.Sms.SEEN, if (isRead) 1 else 0)
                put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX)
                if (subscriptionId >= 0) put(Telephony.Sms.SUBSCRIPTION_ID, subscriptionId)
            }
            val uri = context.contentResolver.insert(Telephony.Sms.Inbox.CONTENT_URI, values)
            uri?.let { ContentUris.parseId(it) }
        }.getOrNull()
    }

    fun insertOutgoingSms(
        address: String,
        body: String,
        timestamp: Long,
        subscriptionId: Int,
        threadId: Long
    ): Long? {
        if (!roleHelper.isDefaultSmsApp()) return null
        return runCatching {
            val values = ContentValues().apply {
                put(Telephony.Sms.ADDRESS, address)
                put(Telephony.Sms.BODY, body)
                put(Telephony.Sms.DATE, timestamp)
                put(Telephony.Sms.READ, 1)
                put(Telephony.Sms.SEEN, 1)
                put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_SENT)
                put(Telephony.Sms.THREAD_ID, threadId)
                if (subscriptionId >= 0) put(Telephony.Sms.SUBSCRIPTION_ID, subscriptionId)
            }
            val uri = context.contentResolver.insert(Telephony.Sms.Sent.CONTENT_URI, values)
            uri?.let { ContentUris.parseId(it) }
        }.getOrNull()
    }

    fun markThreadRead(threadId: Long, read: Boolean = true): Boolean {
        if (!roleHelper.isDefaultSmsApp()) return false
        return runCatching {
            val values = ContentValues().apply {
                put(Telephony.Sms.READ, if (read) 1 else 0)
                put(Telephony.Sms.SEEN, if (read) 1 else 0)
            }
            val updated = context.contentResolver.update(
                Telephony.Sms.CONTENT_URI,
                values,
                "${Telephony.Sms.THREAD_ID} = ?",
                arrayOf(threadId.toString())
            )
            updated > 0
        }.getOrDefault(false)
    }

    fun deleteMessage(systemId: Long): Boolean {
        if (!roleHelper.isDefaultSmsApp()) return false
        return runCatching {
            val uri: Uri = ContentUris.withAppendedId(Telephony.Sms.CONTENT_URI, systemId)
            context.contentResolver.delete(uri, null, null) > 0
        }.getOrDefault(false)
    }

    fun deleteThread(threadId: Long): Boolean {
        if (!roleHelper.isDefaultSmsApp()) return false
        return runCatching {
            context.contentResolver.delete(
                Telephony.Sms.CONTENT_URI,
                "${Telephony.Sms.THREAD_ID} = ?",
                arrayOf(threadId.toString())
            ) > 0
        }.getOrDefault(false)
    }
}
