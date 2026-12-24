package com.sift.sms.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "conversations",
    indices = [
        Index(value = ["lastTimestamp"]),
        Index(value = ["category"]),
        Index(value = ["isArchived", "isSpam", "lastTimestamp"]),
        Index(value = ["deletedAt"]),
        Index(value = ["address"])
    ]
)
data class ConversationEntity(
    @PrimaryKey val threadId: Long,
    val address: String,
    val displayName: String,
    val contactPhotoUri: String? = null,
    val isKnownContact: Boolean = false,
    val snippet: String,
    val lastTimestamp: Long,
    val unreadCount: Int = 0,
    val category: String = "other",
    val isCategoryPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isSpam: Boolean = false,
    val isBlocked: Boolean = false,
    val hasStarred: Boolean = false,
    val lastDirection: String = "INCOMING",
    val lastOtpCode: String? = null,
    val messageCount: Int = 1,
    val subscriptionId: Int = -1,
    val deletedAt: Long? = null
)

@Entity(
    tableName = "messages",
    indices = [
        Index(value = ["threadId", "timestamp"]),
        Index(value = ["systemId"], unique = true),
        Index(value = ["isStarred"]),
        Index(value = ["category"]),
        Index(value = ["timestamp"]),
        Index(value = ["deletedAt"])
    ]
)
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val systemId: Long? = null,
    val threadId: Long,
    val address: String,
    val body: String,
    val timestamp: Long,
    val direction: String, // INCOMING | OUTGOING
    val status: String,    // RECEIVED | SENDING | SENT | DELIVERED | FAILED
    val isRead: Boolean = true,
    val isStarred: Boolean = false,
    val category: String = "other",
    val otpCode: String? = null,
    val subscriptionId: Int = -1,
    val isMultipart: Boolean = false,
    val deletedAt: Long? = null
)

@Entity(tableName = "blocked_senders")
data class BlockedSenderEntity(
    @PrimaryKey val address: String,
    val displayName: String? = null,
    val blockedAt: Long,
    val reason: String? = null
)

@Entity(tableName = "category_overrides")
data class CategoryOverrideEntity(
    @PrimaryKey val normalizedAddress: String,
    val category: String,
    val updatedAt: Long
)

@Entity(
    tableName = "search_history",
    indices = [Index(value = ["timestamp"])]
)
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val timestamp: Long
)
