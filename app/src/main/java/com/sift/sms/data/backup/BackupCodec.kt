package com.sift.sms.data.backup

import com.sift.sms.data.local.entity.BlockedSenderEntity
import com.sift.sms.data.local.entity.CategoryOverrideEntity
import com.sift.sms.data.local.entity.ConversationEntity
import com.sift.sms.data.local.entity.MessageEntity
import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val schemaVersion: Int,
    val appVersion: String,
    val exportedAt: Long,
    val conversations: List<ConversationEntity>,
    val messages: List<MessageEntity>,
    val blockedSenders: List<BlockedSenderEntity>,
    val categoryOverrides: List<CategoryOverrideEntity>
)

data class BackupStats(
    val conversationsCount: Int,
    val messagesCount: Int,
    val blockedCount: Int = 0
)

/**
 * Versioned, forward- and backward-compatible JSON codec for local SMS backup & restore.
 *
 * Uses `opt*` accessors everywhere so:
 * - Older backups missing newer optional fields import cleanly.
 * - Newer backups containing unknown extra fields import cleanly.
 */
object BackupCodec {
    const val FORMAT_ID = "sift-sms-backup"
    const val CURRENT_SCHEMA_VERSION = 1

    fun encode(payload: BackupPayload): String {
        val root = JSONObject().apply {
            put("format", FORMAT_ID)
            put("schemaVersion", payload.schemaVersion)
            put("appVersion", payload.appVersion)
            put("exportedAt", payload.exportedAt)

            put("conversations", JSONArray().apply {
                payload.conversations.forEach { c ->
                    put(JSONObject().apply {
                        put("threadId", c.threadId)
                        put("address", c.address)
                        put("displayName", c.displayName)
                        if (c.contactPhotoUri != null) put("contactPhotoUri", c.contactPhotoUri)
                        put("isKnownContact", c.isKnownContact)
                        put("snippet", c.snippet)
                        put("lastTimestamp", c.lastTimestamp)
                        put("unreadCount", c.unreadCount)
                        put("category", c.category)
                        put("isCategoryPinned", c.isCategoryPinned)
                        put("isArchived", c.isArchived)
                        put("isSpam", c.isSpam)
                        put("isBlocked", c.isBlocked)
                        put("hasStarred", c.hasStarred)
                        put("lastDirection", c.lastDirection)
                        if (c.lastOtpCode != null) put("lastOtpCode", c.lastOtpCode)
                        put("messageCount", c.messageCount)
                        put("subscriptionId", c.subscriptionId)
                        if (c.deletedAt != null) put("deletedAt", c.deletedAt)
                    })
                }
            })

            put("messages", JSONArray().apply {
                payload.messages.forEach { m ->
                    put(JSONObject().apply {
                        if (m.systemId != null) put("systemId", m.systemId)
                        put("threadId", m.threadId)
                        put("address", m.address)
                        put("body", m.body)
                        put("timestamp", m.timestamp)
                        put("direction", m.direction)
                        put("status", m.status)
                        put("isRead", m.isRead)
                        put("isStarred", m.isStarred)
                        put("category", m.category)
                        if (m.otpCode != null) put("otpCode", m.otpCode)
                        put("subscriptionId", m.subscriptionId)
                        put("isMultipart", m.isMultipart)
                        if (m.deletedAt != null) put("deletedAt", m.deletedAt)
                    })
                }
            })

            put("blockedSenders", JSONArray().apply {
                payload.blockedSenders.forEach { b ->
                    put(JSONObject().apply {
                        put("address", b.address)
                        if (b.displayName != null) put("displayName", b.displayName)
                        put("blockedAt", b.blockedAt)
                        if (b.reason != null) put("reason", b.reason)
                    })
                }
            })

            put("categoryOverrides", JSONArray().apply {
                payload.categoryOverrides.forEach { o ->
                    put(JSONObject().apply {
                        put("normalizedAddress", o.normalizedAddress)
                        put("category", o.category)
                        put("updatedAt", o.updatedAt)
                    })
                }
            })
        }
        return root.toString(2)
    }

    fun decode(json: String): BackupPayload {
        val root = JSONObject(json)
        val format = root.optString("format", "")
        require(format == FORMAT_ID) {
            "Unrecognized backup file format. Expected Sift SMS backup JSON."
        }
        val schemaVersion = root.optInt("schemaVersion", 1)
        val appVersion = root.optString("appVersion", "unknown")
        val exportedAt = root.optLong("exportedAt", 0L)

        val conversations = buildList {
            val arr = root.optJSONArray("conversations") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    ConversationEntity(
                        threadId = o.optLong("threadId", 0L),
                        address = o.optString("address", "Unknown"),
                        displayName = o.optString("displayName", o.optString("address", "Unknown")),
                        contactPhotoUri = o.optNullableString("contactPhotoUri"),
                        isKnownContact = o.optBoolean("isKnownContact", false),
                        snippet = o.optString("snippet", ""),
                        lastTimestamp = o.optLong("lastTimestamp", 0L),
                        unreadCount = o.optInt("unreadCount", 0),
                        category = o.optString("category", "other"),
                        isCategoryPinned = o.optBoolean("isCategoryPinned", false),
                        isArchived = o.optBoolean("isArchived", false),
                        isSpam = o.optBoolean("isSpam", false),
                        isBlocked = o.optBoolean("isBlocked", false),
                        hasStarred = o.optBoolean("hasStarred", false),
                        lastDirection = o.optString("lastDirection", "INCOMING"),
                        lastOtpCode = o.optNullableString("lastOtpCode"),
                        messageCount = o.optInt("messageCount", 1),
                        subscriptionId = o.optInt("subscriptionId", -1),
                        deletedAt = if (o.has("deletedAt") && !o.isNull("deletedAt")) o.optLong("deletedAt") else null
                    )
                )
            }
        }

        val messages = buildList {
            val arr = root.optJSONArray("messages") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    MessageEntity(
                        systemId = if (o.has("systemId") && !o.isNull("systemId")) o.optLong("systemId") else null,
                        threadId = o.optLong("threadId", 0L),
                        address = o.optString("address", "Unknown"),
                        body = o.optString("body", ""),
                        timestamp = o.optLong("timestamp", 0L),
                        direction = o.optString("direction", "INCOMING"),
                        status = o.optString("status", "RECEIVED"),
                        isRead = o.optBoolean("isRead", true),
                        isStarred = o.optBoolean("isStarred", false),
                        category = o.optString("category", "other"),
                        otpCode = o.optNullableString("otpCode"),
                        subscriptionId = o.optInt("subscriptionId", -1),
                        isMultipart = o.optBoolean("isMultipart", false),
                        deletedAt = if (o.has("deletedAt") && !o.isNull("deletedAt")) o.optLong("deletedAt") else null
                    )
                )
            }
        }

        val blockedSenders = buildList {
            val arr = root.optJSONArray("blockedSenders") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val addr = o.optString("address", "")
                if (addr.isEmpty()) continue
                add(
                    BlockedSenderEntity(
                        address = addr,
                        displayName = o.optNullableString("displayName"),
                        blockedAt = o.optLong("blockedAt", 0L),
                        reason = o.optNullableString("reason")
                    )
                )
            }
        }

        val categoryOverrides = buildList {
            val arr = root.optJSONArray("categoryOverrides") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val key = o.optString("normalizedAddress", "")
                if (key.isEmpty()) continue
                add(
                    CategoryOverrideEntity(
                        normalizedAddress = key,
                        category = o.optString("category", "other"),
                        updatedAt = o.optLong("updatedAt", 0L)
                    )
                )
            }
        }

        return BackupPayload(
            schemaVersion = schemaVersion,
            appVersion = appVersion,
            exportedAt = exportedAt,
            conversations = conversations,
            messages = messages,
            blockedSenders = blockedSenders,
            categoryOverrides = categoryOverrides
        )
    }

    /** Stable deduplication key across devices/versions even when systemId differs or is null. */
    fun messageSignature(m: MessageEntity): String =
        "${m.address.trim()}|${m.timestamp}|${m.direction}|${m.body}"

    private fun JSONObject.optNullableString(key: String): String? =
        if (has(key) && !isNull(key)) optString(key).takeIf { it.isNotEmpty() } else null
}
