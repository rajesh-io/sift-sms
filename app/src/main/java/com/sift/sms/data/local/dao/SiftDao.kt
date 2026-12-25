package com.sift.sms.data.local.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.sift.sms.data.local.entity.BlockedSenderEntity
import com.sift.sms.data.local.entity.CategoryOverrideEntity
import com.sift.sms.data.local.entity.ConversationEntity
import com.sift.sms.data.local.entity.MessageEntity
import com.sift.sms.data.local.entity.SearchHistoryEntity
import kotlinx.coroutines.flow.Flow

data class CategoryCountRow(
    val category: String,
    val conversationCount: Int,
    val unreadCount: Int
)

@Dao
interface SiftDao {

    // ── Conversations ─────────────────────────────────────────

    @Query(
        """
        SELECT * FROM conversations
        WHERE isArchived = 0 AND isSpam = 0 AND isBlocked = 0 AND deletedAt IS NULL
        ORDER BY lastTimestamp DESC
        """
    )
    fun observeInboxConversations(): Flow<List<ConversationEntity>>

    @Query(
        """
        SELECT * FROM conversations
        WHERE isArchived = 0 AND isSpam = 0 AND isBlocked = 0 AND deletedAt IS NULL
        ORDER BY lastTimestamp DESC
        """
    )
    fun pagingInboxConversations(): PagingSource<Int, ConversationEntity>

    @Query(
        """
        SELECT * FROM conversations
        WHERE isArchived = 0 AND isSpam = 0 AND isBlocked = 0 AND deletedAt IS NULL AND category = :category
        ORDER BY lastTimestamp DESC
        """
    )
    fun observeConversationsByCategory(category: String): Flow<List<ConversationEntity>>

    @Query(
        """
        SELECT * FROM conversations
        WHERE isArchived = 1 AND deletedAt IS NULL
        ORDER BY lastTimestamp DESC
        """
    )
    fun observeArchivedConversations(): Flow<List<ConversationEntity>>

    @Query(
        """
        SELECT * FROM conversations
        WHERE (isSpam = 1 OR isBlocked = 1) AND deletedAt IS NULL
        ORDER BY lastTimestamp DESC
        """
    )
    fun observeSpamConversations(): Flow<List<ConversationEntity>>

    @Query(
        """
        SELECT * FROM conversations
        WHERE deletedAt IS NOT NULL
        ORDER BY deletedAt DESC
        """
    )
    fun observeTrashedConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE threadId = :threadId LIMIT 1")
    fun observeConversation(threadId: Long): Flow<ConversationEntity?>

    @Query("SELECT * FROM conversations WHERE threadId = :threadId LIMIT 1")
    suspend fun getConversation(threadId: Long): ConversationEntity?

    @Query("SELECT * FROM conversations WHERE address = :address LIMIT 1")
    suspend fun getConversationByAddress(address: String): ConversationEntity?

    @Query(
        """
        SELECT category,
               COUNT(*) AS conversationCount,
               SUM(CASE WHEN unreadCount > 0 THEN 1 ELSE 0 END) AS unreadCount
        FROM conversations
        WHERE isArchived = 0 AND isSpam = 0 AND isBlocked = 0 AND deletedAt IS NULL
        GROUP BY category
        """
    )
    fun observeCategorySummaries(): Flow<List<CategoryCountRow>>

    @Query(
        """
        SELECT COALESCE(SUM(unreadCount), 0)
        FROM conversations
        WHERE isArchived = 0 AND isSpam = 0 AND isBlocked = 0 AND deletedAt IS NULL
        """
    )
    fun observeTotalUnreadCount(): Flow<Int>

    @Upsert
    suspend fun upsertConversations(conversations: List<ConversationEntity>)

    @Upsert
    suspend fun upsertConversation(conversation: ConversationEntity)

    @Query("UPDATE conversations SET isArchived = :archived WHERE threadId IN (:threadIds)")
    suspend fun setArchived(threadIds: List<Long>, archived: Boolean)

    @Query("UPDATE conversations SET isSpam = :spam WHERE threadId IN (:threadIds)")
    suspend fun setSpam(threadIds: List<Long>, spam: Boolean)

    @Query("UPDATE conversations SET isBlocked = :blocked WHERE address = :address")
    suspend fun setBlockedByAddress(address: String, blocked: Boolean)

    @Query("UPDATE conversations SET category = :category, isCategoryPinned = 1 WHERE threadId = :threadId")
    suspend fun setConversationCategory(threadId: Long, category: String)

    @Query("UPDATE conversations SET unreadCount = :unreadCount WHERE threadId = :threadId")
    suspend fun setConversationUnreadCount(threadId: Long, unreadCount: Int)

    @Query("UPDATE conversations SET unreadCount = 0 WHERE threadId IN (:threadIds)")
    suspend fun markConversationsRead(threadIds: List<Long>)

    @Query("UPDATE conversations SET deletedAt = :deletedAt WHERE threadId IN (:threadIds)")
    suspend fun moveConversationsToTrash(threadIds: List<Long>, deletedAt: Long)

    @Query("UPDATE conversations SET deletedAt = NULL WHERE threadId IN (:threadIds)")
    suspend fun restoreConversationsFromTrash(threadIds: List<Long>)

    @Query("DELETE FROM conversations WHERE threadId IN (:threadIds)")
    suspend fun deleteConversationsByIds(threadIds: List<Long>)

    @Query("SELECT threadId FROM conversations")
    suspend fun getAllThreadIds(): List<Long>

    @Query("SELECT threadId FROM conversations WHERE deletedAt IS NOT NULL")
    suspend fun getAllTrashedThreadIds(): List<Long>

    @Query("SELECT threadId FROM conversations WHERE deletedAt IS NOT NULL AND deletedAt <= :cutoffTimestamp")
    suspend fun getExpiredTrashedThreadIds(cutoffTimestamp: Long): List<Long>

    @Query(
        """
        SELECT threadId FROM conversations
        WHERE isArchived = 0 AND isSpam = 0 AND isBlocked = 0 AND deletedAt IS NULL AND category = :category
        """
    )
    suspend fun getThreadIdsByCategory(category: String): List<Long>

    // ── Messages ──────────────────────────────────────────────

    @Query("SELECT * FROM messages WHERE threadId = :threadId AND deletedAt IS NULL ORDER BY timestamp ASC, id ASC")
    fun observeMessagesForThread(threadId: Long): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE threadId = :threadId AND deletedAt IS NULL ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestMessageForThread(threadId: Long): MessageEntity?

    @Query("SELECT * FROM messages WHERE id = :id LIMIT 1")
    suspend fun getMessageById(id: Long): MessageEntity?

    @Query("SELECT * FROM messages WHERE systemId = :systemId LIMIT 1")
    suspend fun getMessageBySystemId(systemId: Long): MessageEntity?

    @Query("SELECT * FROM messages WHERE isStarred = 1 AND deletedAt IS NULL ORDER BY timestamp DESC")
    fun observeStarredMessages(): Flow<List<MessageEntity>>

    @Query("SELECT COUNT(*) FROM messages WHERE threadId = :threadId AND isRead = 0 AND direction = 'INCOMING' AND deletedAt IS NULL")
    suspend fun countUnreadInThread(threadId: Long): Int

    @Query("SELECT COUNT(*) FROM messages WHERE threadId = :threadId AND deletedAt IS NULL")
    suspend fun countMessagesInThread(threadId: Long): Int

    @Query("SELECT EXISTS(SELECT 1 FROM messages WHERE threadId = :threadId AND isStarred = 1 AND deletedAt IS NULL)")
    suspend fun hasStarredInThread(threadId: Long): Boolean

    @Query("SELECT MAX(timestamp) FROM messages WHERE systemId IS NOT NULL")
    suspend fun getMaxSyncedTimestamp(): Long?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMessage(message: MessageEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMessages(messages: List<MessageEntity>): List<Long>

    @Query("UPDATE messages SET subscriptionId = :subscriptionId WHERE systemId = :systemId AND subscriptionId < 0")
    suspend fun backfillMessageSubscriptionId(systemId: Long, subscriptionId: Int)

    @Query("UPDATE messages SET status = :status WHERE id = :id")
    suspend fun updateMessageStatus(id: Long, status: String)

    @Query("UPDATE messages SET systemId = :systemId, status = :status WHERE id = :id")
    suspend fun updateMessageSystemIdAndStatus(id: Long, systemId: Long, status: String)

    @Query("UPDATE messages SET isStarred = :starred WHERE id = :id")
    suspend fun setMessageStarred(id: Long, starred: Boolean)

    @Query("UPDATE messages SET isRead = 1 WHERE threadId IN (:threadIds) AND isRead = 0")
    suspend fun markMessagesReadInThreads(threadIds: List<Long>)

    @Query("UPDATE messages SET isRead = 0 WHERE id = (SELECT id FROM messages WHERE threadId = :threadId AND deletedAt IS NULL ORDER BY timestamp DESC LIMIT 1)")
    suspend fun markLatestMessageUnread(threadId: Long)

    @Query("UPDATE messages SET category = :category WHERE threadId = :threadId")
    suspend fun updateMessagesCategoryForThread(threadId: Long, category: String)

    @Query("UPDATE messages SET deletedAt = :deletedAt WHERE id IN (:messageIds)")
    suspend fun moveMessagesToTrash(messageIds: List<Long>, deletedAt: Long)

    @Query("UPDATE messages SET deletedAt = :deletedAt WHERE threadId IN (:threadIds) AND deletedAt IS NULL")
    suspend fun moveMessagesToTrashByThreads(threadIds: List<Long>, deletedAt: Long)

    @Query("UPDATE messages SET deletedAt = NULL WHERE id IN (:messageIds)")
    suspend fun restoreMessagesFromTrash(messageIds: List<Long>)

    @Query("UPDATE messages SET deletedAt = NULL WHERE threadId IN (:threadIds)")
    suspend fun restoreMessagesByThreads(threadIds: List<Long>)

    @Query("SELECT id FROM messages WHERE deletedAt IS NOT NULL AND deletedAt <= :cutoffTimestamp")
    suspend fun getExpiredTrashedMessageIds(cutoffTimestamp: Long): List<Long>

    @Query("SELECT * FROM messages WHERE deletedAt IS NOT NULL ORDER BY deletedAt DESC")
    fun observeTrashedMessages(): Flow<List<MessageEntity>>

    @Query("SELECT id FROM messages WHERE deletedAt IS NOT NULL")
    suspend fun getAllTrashedMessageIds(): List<Long>

    @Query("DELETE FROM messages WHERE id IN (:messageIds)")
    suspend fun deleteMessagesByIds(messageIds: List<Long>)

    @Query("DELETE FROM messages WHERE threadId IN (:threadIds)")
    suspend fun deleteMessagesByThreadIds(threadIds: List<Long>)

    @Query("SELECT * FROM messages WHERE id IN (:messageIds)")
    suspend fun getMessagesByIds(messageIds: List<Long>): List<MessageEntity>

    // ── Search ────────────────────────────────────────────────

    @Query(
        """
        SELECT * FROM conversations
        WHERE deletedAt IS NULL AND (
            displayName LIKE '%' || :query || '%'
            OR address LIKE '%' || :query || '%'
            OR snippet LIKE '%' || :query || '%'
        )
        ORDER BY lastTimestamp DESC
        LIMIT 30
        """
    )
    suspend fun searchConversations(query: String): List<ConversationEntity>

    @Query(
        """
        SELECT * FROM messages
        WHERE deletedAt IS NULL AND (
            body LIKE '%' || :query || '%'
            OR address LIKE '%' || :query || '%'
        ) AND timestamp >= :minTimestamp
        ORDER BY timestamp DESC
        LIMIT 100
        """
    )
    suspend fun searchMessages(query: String, minTimestamp: Long = 0L): List<MessageEntity>

    @Query("SELECT * FROM search_history ORDER BY timestamp DESC LIMIT 10")
    fun observeSearchHistory(): Flow<List<SearchHistoryEntity>>

    @Upsert
    suspend fun saveSearchQuery(entry: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE query = :query")
    suspend fun deleteSearchQuery(query: String)

    @Query("DELETE FROM search_history")
    suspend fun clearSearchHistory()

    // ── Blocked senders ───────────────────────────────────────

    @Query("SELECT * FROM blocked_senders ORDER BY blockedAt DESC")
    fun observeBlockedSenders(): Flow<List<BlockedSenderEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM blocked_senders WHERE address = :address)")
    suspend fun isSenderBlocked(address: String): Boolean

    @Upsert
    suspend fun insertBlockedSender(sender: BlockedSenderEntity)

    @Query("DELETE FROM blocked_senders WHERE address = :address")
    suspend fun deleteBlockedSender(address: String)

    // ── Category overrides ────────────────────────────────────

    @Query("SELECT category FROM category_overrides WHERE normalizedAddress = :normalizedAddress LIMIT 1")
    suspend fun getCategoryOverride(normalizedAddress: String): String?

    @Upsert
    suspend fun upsertCategoryOverride(override: CategoryOverrideEntity)

    // ── Backup / Export / Travel scanning ─────────────────────

    @Query("SELECT * FROM conversations")
    suspend fun getAllConversations(): List<ConversationEntity>

    @Query("SELECT * FROM messages ORDER BY timestamp ASC")
    suspend fun getAllMessages(): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE deletedAt IS NULL ORDER BY timestamp DESC")
    fun observeAllActiveMessages(): Flow<List<MessageEntity>>

    @Query("SELECT * FROM blocked_senders")
    suspend fun getAllBlockedSenders(): List<BlockedSenderEntity>

    @Query("SELECT * FROM category_overrides")
    suspend fun getAllCategoryOverrides(): List<CategoryOverrideEntity>

    // ── Helper transaction ────────────────────────────────────

    @Transaction
    suspend fun refreshConversationMetadata(threadId: Long) {
        val latest = getLatestMessageForThread(threadId)
        if (latest == null) {
            deleteConversationsByIds(listOf(threadId))
            return
        }
        val existing = getConversation(threadId)
        val unread = countUnreadInThread(threadId)
        val count = countMessagesInThread(threadId)
        val starred = hasStarredInThread(threadId)
        if (existing != null) {
            upsertConversation(
                existing.copy(
                    snippet = latest.body,
                    lastTimestamp = latest.timestamp,
                    unreadCount = unread,
                    messageCount = count,
                    hasStarred = starred,
                    lastDirection = latest.direction,
                    lastOtpCode = if (latest.direction == "INCOMING") latest.otpCode else null,
                    category = if (existing.isCategoryPinned) existing.category else latest.category,
                    subscriptionId = if (latest.subscriptionId >= 0) latest.subscriptionId else existing.subscriptionId
                )
            )
        }
    }
}
