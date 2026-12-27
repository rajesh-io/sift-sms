package com.sift.sms.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import com.sift.sms.data.local.PreferencesDataSource
import com.sift.sms.data.local.dao.SiftDao
import com.sift.sms.data.local.entity.BlockedSenderEntity
import com.sift.sms.data.local.entity.CategoryOverrideEntity
import com.sift.sms.data.local.entity.ConversationEntity
import com.sift.sms.data.local.entity.MessageEntity
import com.sift.sms.data.local.entity.SearchHistoryEntity
import com.sift.sms.domain.classifier.SenderNormalizer
import com.sift.sms.domain.classifier.SmsClassifier
import com.sift.sms.domain.model.AppPreferences
import com.sift.sms.domain.model.BlockedSender
import com.sift.sms.domain.model.CategorySummary
import com.sift.sms.domain.model.Conversation
import com.sift.sms.domain.model.MessageDirection
import com.sift.sms.domain.model.MessageStatus
import com.sift.sms.domain.model.SmsCategory
import com.sift.sms.domain.model.SmsMessage
import com.sift.sms.sms.ContactsResolver
import com.sift.sms.sms.SmsContentProviderDataSource
import com.sift.sms.sms.SmsSender
import com.sift.sms.sms.notification.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class SearchResults(
    val conversations: List<Conversation>,
    val messages: List<SmsMessage>
)

@Singleton
class SmsRepository @Inject constructor(
    private val dao: SiftDao,
    private val smsProvider: SmsContentProviderDataSource,
    private val contactsResolver: ContactsResolver,
    private val classifier: SmsClassifier,
    private val smsSender: SmsSender,
    private val notificationHelper: NotificationHelper,
    private val preferencesDataSource: PreferencesDataSource
) {

    // ── Reactive Observations ─────────────────────────────────

    val preferences: Flow<AppPreferences> = preferencesDataSource.preferences

    fun observeInboxConversations(): Flow<List<Conversation>> =
        dao.observeInboxConversations().map { list -> list.map { it.toDomain() } }

    fun pagingInboxConversations(): Flow<PagingData<Conversation>> =
        Pager(
            config = PagingConfig(pageSize = 30, enablePlaceholders = false)
        ) {
            dao.pagingInboxConversations()
        }.flow.map { data -> data.map { it.toDomain() } }

    fun observeConversationsByCategory(category: SmsCategory): Flow<List<Conversation>> =
        dao.observeConversationsByCategory(category.id).map { list -> list.map { it.toDomain() } }

    fun observeArchivedConversations(): Flow<List<Conversation>> =
        dao.observeArchivedConversations().map { list -> list.map { it.toDomain() } }

    fun observeSpamConversations(): Flow<List<Conversation>> =
        dao.observeSpamConversations().map { list -> list.map { it.toDomain() } }

    fun observeTrashedConversations(): Flow<List<Conversation>> =
        dao.observeTrashedConversations().map { list -> list.map { it.toDomain() } }

    fun observeConversation(threadId: Long): Flow<Conversation?> =
        dao.observeConversation(threadId).map { it?.toDomain() }

    fun observeMessages(threadId: Long): Flow<List<SmsMessage>> =
        dao.observeMessagesForThread(threadId).map { list -> list.map { it.toDomain() } }

    fun observeStarredMessages(): Flow<List<SmsMessage>> =
        dao.observeStarredMessages().map { list -> list.map { it.toDomain() } }

    fun observeCategorySummaries(): Flow<List<CategorySummary>> =
        dao.observeCategorySummaries().map { rows ->
            val byCat = rows.associateBy { SmsCategory.fromId(it.category) }
            SmsCategory.entries.map { cat ->
                val row = byCat[cat]
                CategorySummary(
                    category = cat,
                    conversationCount = row?.conversationCount ?: 0,
                    unreadCount = row?.unreadCount ?: 0
                )
            }
        }

    fun observeTotalUnreadCount(): Flow<Int> = dao.observeTotalUnreadCount()

    fun observeBlockedSenders(): Flow<List<BlockedSender>> =
        dao.observeBlockedSenders().map { list ->
            list.map { BlockedSender(it.address, it.displayName, it.blockedAt, it.reason) }
        }

    fun observeSearchHistory(): Flow<List<String>> =
        dao.observeSearchHistory().map { list -> list.map { it.query } }

    // ── Synchronization with System SMS Provider ──────────────

    suspend fun syncMessages(incremental: Boolean = true): Int = withContext(Dispatchers.IO) {
        val since = if (incremental) {
            (dao.getMaxSyncedTimestamp() ?: 0L).let { if (it > 0L) it - 5_000L else 0L }
        } else {
            0L
        }

        val records = smsProvider.queryMessages(sinceTimestamp = since)
        if (records.isEmpty()) {
            preferencesDataSource.setLastSyncTimestamp(System.currentTimeMillis())
            return@withContext 0
        }

        val touchedThreads = LinkedHashSet<Long>()
        val newMessages = ArrayList<MessageEntity>(records.size)

        for (rec in records) {
            val contact = contactsResolver.resolve(rec.address)
            val normKey = SenderNormalizer.normalizeForKey(rec.address)
            val overrideCategory = dao.getCategoryOverride(normKey)
            val classification = classifier.classify(
                sender = rec.address,
                body = rec.body,
                isKnownContact = contact.isKnownContact
            )
            val category = overrideCategory ?: classification.category.id

            val direction = when (rec.type) {
                2, 3, 4, 5, 6 -> MessageDirection.OUTGOING
                else -> MessageDirection.INCOMING
            }
            val status = when (rec.type) {
                5 -> MessageStatus.FAILED
                4, 6 -> MessageStatus.SENDING
                2 -> if (rec.status == 0) MessageStatus.DELIVERED else MessageStatus.SENT
                else -> MessageStatus.RECEIVED
            }

            newMessages.add(
                MessageEntity(
                    systemId = rec.systemId,
                    threadId = rec.threadId,
                    address = rec.address,
                    body = rec.body,
                    timestamp = rec.timestamp,
                    direction = direction.name,
                    status = status.name,
                    isRead = rec.isRead || direction == MessageDirection.OUTGOING,
                    category = category,
                    otpCode = if (direction == MessageDirection.INCOMING) classification.otpCode else null,
                    subscriptionId = rec.subscriptionId
                )
            )
            touchedThreads.add(rec.threadId)
        }

        dao.insertMessages(newMessages)

        // Backfill subscriptionId for any previously synced messages stored with -1
        for (rec in records) {
            if (rec.subscriptionId >= 0) {
                dao.backfillMessageSubscriptionId(rec.systemId, rec.subscriptionId)
            }
        }

        // Rebuild metadata for every touched thread
        val conversationUpdates = ArrayList<ConversationEntity>(touchedThreads.size)
        for (threadId in touchedThreads) {
            val latest = dao.getLatestMessageForThread(threadId) ?: continue
            val existing = dao.getConversation(threadId)
            val contact = contactsResolver.resolve(latest.address)
            val blocked = dao.isSenderBlocked(latest.address)
            val normKey = SenderNormalizer.normalizeForKey(latest.address)
            val overrideCategory = dao.getCategoryOverride(normKey)
            val unread = dao.countUnreadInThread(threadId)
            val count = dao.countMessagesInThread(threadId)
            val hasStarred = dao.hasStarredInThread(threadId)
            val classification = classifier.classify(
                sender = latest.address,
                body = latest.body,
                isKnownContact = contact.isKnownContact
            )
            val finalCategory = when {
                existing?.isCategoryPinned == true -> existing.category
                overrideCategory != null -> overrideCategory
                else -> latest.category
            }

            conversationUpdates.add(
                ConversationEntity(
                    threadId = threadId,
                    address = latest.address,
                    displayName = contact.displayName,
                    contactPhotoUri = contact.photoUri,
                    isKnownContact = contact.isKnownContact,
                    snippet = latest.body,
                    lastTimestamp = latest.timestamp,
                    unreadCount = unread,
                    category = finalCategory,
                    isCategoryPinned = existing?.isCategoryPinned ?: (overrideCategory != null),
                    isArchived = existing?.isArchived ?: false,
                    isSpam = existing?.isSpam ?: classification.isLikelySpam,
                    isBlocked = blocked,
                    hasStarred = hasStarred,
                    lastDirection = latest.direction,
                    lastOtpCode = if (latest.direction == "INCOMING") latest.otpCode else null,
                    messageCount = count,
                    subscriptionId = latest.subscriptionId,
                    deletedAt = existing?.deletedAt
                )
            )
        }

        dao.upsertConversations(conversationUpdates)
        preferencesDataSource.setLastSyncTimestamp(System.currentTimeMillis())
        touchedThreads.size
    }

    // ── Incoming SMS Handling ─────────────────────────────────

    suspend fun handleIncomingSms(
        address: String,
        body: String,
        timestamp: Long,
        subscriptionId: Int
    ): Long = withContext(Dispatchers.IO) {
        val cleanAddress = address.trim().ifEmpty { "Unknown" }
        val systemId = smsProvider.insertIncomingSms(
            address = cleanAddress,
            body = body,
            timestamp = timestamp,
            subscriptionId = subscriptionId,
            isRead = false
        )
        val threadId = smsProvider.getOrCreateThreadId(cleanAddress)
        val contact = contactsResolver.resolve(cleanAddress)
        val normKey = SenderNormalizer.normalizeForKey(cleanAddress)
        val overrideCategory = dao.getCategoryOverride(normKey)
        val classification = classifier.classify(
            sender = cleanAddress,
            body = body,
            isKnownContact = contact.isKnownContact
        )
        val finalCategory = SmsCategory.fromId(overrideCategory ?: classification.category.id)
        val isBlocked = dao.isSenderBlocked(cleanAddress)

        dao.insertMessage(
            MessageEntity(
                systemId = systemId,
                threadId = threadId,
                address = cleanAddress,
                body = body,
                timestamp = timestamp,
                direction = MessageDirection.INCOMING.name,
                status = MessageStatus.RECEIVED.name,
                isRead = isBlocked,
                category = finalCategory.id,
                otpCode = classification.otpCode,
                subscriptionId = subscriptionId
            )
        )

        val existing = dao.getConversation(threadId)
        val unread = dao.countUnreadInThread(threadId)
        val count = dao.countMessagesInThread(threadId)
        val starred = dao.hasStarredInThread(threadId)

        dao.upsertConversation(
            ConversationEntity(
                threadId = threadId,
                address = cleanAddress,
                displayName = contact.displayName,
                contactPhotoUri = contact.photoUri,
                isKnownContact = contact.isKnownContact,
                snippet = body,
                lastTimestamp = timestamp,
                unreadCount = unread,
                category = if (existing?.isCategoryPinned == true) existing.category else finalCategory.id,
                isCategoryPinned = existing?.isCategoryPinned ?: (overrideCategory != null),
                isArchived = false, // Unarchive on new incoming message
                isSpam = existing?.isSpam ?: classification.isLikelySpam,
                isBlocked = isBlocked,
                hasStarred = starred,
                lastDirection = MessageDirection.INCOMING.name,
                lastOtpCode = classification.otpCode,
                messageCount = count,
                subscriptionId = subscriptionId
            )
        )

        if (!isBlocked && !classification.isLikelySpam) {
            val prefs = preferencesDataSource.preferences.first()
            notificationHelper.showIncomingMessageNotification(
                threadId = threadId,
                address = cleanAddress,
                displayName = contact.displayName,
                body = body,
                category = finalCategory,
                otpCode = classification.otpCode,
                privacy = prefs.notificationPrivacy,
                notificationsEnabled = prefs.notificationsEnabled,
                promoNotificationsEnabled = prefs.promoNotificationsEnabled
            )
        }

        threadId
    }

    // ── Outgoing SMS ──────────────────────────────────────────

    suspend fun sendMessage(
        address: String,
        body: String,
        subscriptionId: Int = -1
    ): Result<Long> = withContext(Dispatchers.IO) {
        val cleanAddress = address.trim()
        val cleanBody = body.trim()
        if (cleanAddress.isEmpty() || cleanBody.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Address and message cannot be empty"))
        }

        val now = System.currentTimeMillis()
        val threadId = smsProvider.getOrCreateThreadId(cleanAddress)
        val contact = contactsResolver.resolve(cleanAddress)
        val existing = dao.getConversation(threadId)
        val resolvedName = when {
            contact.isKnownContact -> contact.displayName
            existing?.isKnownContact == true -> existing.displayName
            else -> contact.displayName
        }
        val isKnown = contact.isKnownContact || (existing?.isKnownContact == true)
        val category = existing?.category ?: SmsCategory.PERSONAL.id

        val localId = dao.insertMessage(
            MessageEntity(
                systemId = null,
                threadId = threadId,
                address = cleanAddress,
                body = cleanBody,
                timestamp = now,
                direction = MessageDirection.OUTGOING.name,
                status = MessageStatus.SENDING.name,
                isRead = true,
                category = category,
                subscriptionId = subscriptionId
            )
        )

        dao.upsertConversation(
            ConversationEntity(
                threadId = threadId,
                address = cleanAddress,
                displayName = resolvedName,
                contactPhotoUri = contact.photoUri ?: existing?.contactPhotoUri,
                isKnownContact = isKnown,
                snippet = cleanBody,
                lastTimestamp = now,
                unreadCount = 0,
                category = category,
                isCategoryPinned = existing?.isCategoryPinned ?: false,
                isArchived = false,
                isSpam = false,
                isBlocked = false,
                hasStarred = dao.hasStarredInThread(threadId),
                lastDirection = MessageDirection.OUTGOING.name,
                lastOtpCode = null,
                messageCount = dao.countMessagesInThread(threadId),
                subscriptionId = subscriptionId,
                deletedAt = null
            )
        )

        val sendResult = smsSender.sendSms(
            localMessageId = localId,
            destinationAddress = cleanAddress,
            body = cleanBody,
            subscriptionId = subscriptionId
        )

        if (sendResult.dispatched) {
            val sysId = smsProvider.insertOutgoingSms(
                address = cleanAddress,
                body = cleanBody,
                timestamp = now,
                subscriptionId = subscriptionId,
                threadId = threadId
            )
            if (sysId != null) {
                dao.updateMessageSystemIdAndStatus(localId, sysId, MessageStatus.SENT.name)
            }
            Result.success(threadId)
        } else {
            dao.updateMessageStatus(localId, MessageStatus.FAILED.name)
            Result.failure(IllegalStateException(sendResult.error ?: "Failed to dispatch SMS"))
        }
    }

    suspend fun updateMessageStatus(localMessageId: Long, status: MessageStatus) {
        withContext(Dispatchers.IO) {
            dao.updateMessageStatus(localMessageId, status.name)
        }
    }

    // ── Organization Actions ──────────────────────────────────

    suspend fun markConversationsRead(threadIds: List<Long>) = withContext(Dispatchers.IO) {
        if (threadIds.isEmpty()) return@withContext
        dao.markMessagesReadInThreads(threadIds)
        dao.markConversationsRead(threadIds)
        threadIds.forEach { id ->
            smsProvider.markThreadRead(id, true)
            notificationHelper.cancelThreadNotification(id)
        }
    }

    suspend fun markConversationUnread(threadId: Long) = withContext(Dispatchers.IO) {
        dao.markLatestMessageUnread(threadId)
        dao.setConversationUnreadCount(threadId, 1)
        smsProvider.markThreadRead(threadId, false)
    }

    suspend fun setArchived(threadIds: List<Long>, archived: Boolean) = withContext(Dispatchers.IO) {
        if (threadIds.isEmpty()) return@withContext
        dao.setArchived(threadIds, archived)
    }

    suspend fun setSpam(threadIds: List<Long>, spam: Boolean) = withContext(Dispatchers.IO) {
        if (threadIds.isEmpty()) return@withContext
        dao.setSpam(threadIds, spam)
    }

    suspend fun changeConversationCategory(threadId: Long, category: SmsCategory) =
        withContext(Dispatchers.IO) {
            val conv = dao.getConversation(threadId) ?: return@withContext
            dao.setConversationCategory(threadId, category.id)
            dao.updateMessagesCategoryForThread(threadId, category.id)
            val normKey = SenderNormalizer.normalizeForKey(conv.address)
            dao.upsertCategoryOverride(
                CategoryOverrideEntity(
                    normalizedAddress = normKey,
                    category = category.id,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }

    suspend fun toggleStar(messageId: Long, starred: Boolean) = withContext(Dispatchers.IO) {
        val msg = dao.getMessageById(messageId) ?: return@withContext
        dao.setMessageStarred(messageId, starred)
        dao.refreshConversationMetadata(msg.threadId)
    }

    /** Moves individual messages to Trash for 30 days (does not delete from Telephony provider yet). */
    suspend fun deleteMessages(messageIds: List<Long>) = withContext(Dispatchers.IO) {
        if (messageIds.isEmpty()) return@withContext
        val msgs = dao.getMessagesByIds(messageIds)
        val affectedThreads = msgs.map { it.threadId }.toSet()
        val now = System.currentTimeMillis()
        dao.moveMessagesToTrash(messageIds, now)
        affectedThreads.forEach { tid ->
            val remaining = dao.countMessagesInThread(tid)
            if (remaining == 0) {
                dao.moveConversationsToTrash(listOf(tid), now)
            } else {
                dao.refreshConversationMetadata(tid)
            }
        }
    }

    /** Moves conversations to Trash (Recently Deleted) for 30 days before permanent deletion. */
    suspend fun deleteConversations(threadIds: List<Long>) = withContext(Dispatchers.IO) {
        if (threadIds.isEmpty()) return@withContext
        val now = System.currentTimeMillis()
        dao.moveConversationsToTrash(threadIds, now)
        dao.moveMessagesToTrashByThreads(threadIds, now)
        threadIds.forEach { notificationHelper.cancelThreadNotification(it) }
    }

    suspend fun restoreConversationsFromTrash(threadIds: List<Long>) = withContext(Dispatchers.IO) {
        if (threadIds.isEmpty()) return@withContext
        dao.restoreConversationsFromTrash(threadIds)
        dao.restoreMessagesByThreads(threadIds)
        threadIds.forEach { dao.refreshConversationMetadata(it) }
    }

    suspend fun permanentlyDeleteConversations(threadIds: List<Long>) = withContext(Dispatchers.IO) {
        if (threadIds.isEmpty()) return@withContext
        threadIds.forEach {
            smsProvider.deleteThread(it)
            notificationHelper.cancelThreadNotification(it)
        }
        dao.deleteMessagesByThreadIds(threadIds)
        dao.deleteConversationsByIds(threadIds)
    }

    suspend fun emptyTrash(): Int = withContext(Dispatchers.IO) {
        val threadIds = dao.getAllTrashedThreadIds()
        if (threadIds.isNotEmpty()) {
            permanentlyDeleteConversations(threadIds)
        }
        val msgIds = dao.getAllTrashedMessageIds()
        if (msgIds.isNotEmpty()) {
            permanentlyDeleteMessages(msgIds)
        }
        threadIds.size + msgIds.size
    }

    fun observeTrashedMessages(): Flow<List<SmsMessage>> =
        dao.observeTrashedMessages().map { list -> list.map { it.toDomain() } }

    suspend fun restoreMessagesFromTrash(messageIds: List<Long>) = withContext(Dispatchers.IO) {
        if (messageIds.isEmpty()) return@withContext
        val msgs = dao.getMessagesByIds(messageIds)
        val affectedThreads = msgs.map { it.threadId }.toSet()
        dao.restoreMessagesFromTrash(messageIds)
        if (affectedThreads.isNotEmpty()) {
            dao.restoreConversationsFromTrash(affectedThreads.toList())
            affectedThreads.forEach { dao.refreshConversationMetadata(it) }
        }
    }

    suspend fun permanentlyDeleteMessages(messageIds: List<Long>) = withContext(Dispatchers.IO) {
        if (messageIds.isEmpty()) return@withContext
        val msgs = dao.getMessagesByIds(messageIds)
        msgs.mapNotNull { it.systemId }.forEach { smsProvider.deleteMessage(it) }
        dao.deleteMessagesByIds(messageIds)
    }

    /** Permanently deletes conversations and messages that have been in Trash for >= 30 days. */
    suspend fun purgeExpiredTrash(retentionDays: Long = 30L): Int = withContext(Dispatchers.IO) {
        val cutoff = System.currentTimeMillis() - (retentionDays * 24L * 60L * 60L * 1000L)
        val expiredThreads = dao.getExpiredTrashedThreadIds(cutoff)
        if (expiredThreads.isNotEmpty()) {
            permanentlyDeleteConversations(expiredThreads)
        }
        val expiredMessages = dao.getExpiredTrashedMessageIds(cutoff)
        if (expiredMessages.isNotEmpty()) {
            val msgs = dao.getMessagesByIds(expiredMessages)
            msgs.mapNotNull { it.systemId }.forEach { smsProvider.deleteMessage(it) }
            dao.deleteMessagesByIds(expiredMessages)
        }
        expiredThreads.size + expiredMessages.size
    }

    suspend fun deleteAllInCategory(category: SmsCategory): Int = withContext(Dispatchers.IO) {
        val ids = dao.getThreadIdsByCategory(category.id)
        if (ids.isNotEmpty()) {
            deleteConversations(ids)
        }
        ids.size
    }

    suspend fun blockSender(address: String, displayName: String? = null, reason: String? = null) =
        withContext(Dispatchers.IO) {
            dao.insertBlockedSender(
                BlockedSenderEntity(
                    address = address,
                    displayName = displayName,
                    blockedAt = System.currentTimeMillis(),
                    reason = reason
                )
            )
            dao.setBlockedByAddress(address, true)
        }

    suspend fun unblockSender(address: String) = withContext(Dispatchers.IO) {
        dao.deleteBlockedSender(address)
        dao.setBlockedByAddress(address, false)
    }

    suspend fun getOrCreateThreadId(address: String): Long = withContext(Dispatchers.IO) {
        smsProvider.getOrCreateThreadId(address)
    }

    /**
     * Finds an existing non-trashed conversation matching [address] by exact or normalized phone key
     * (e.g. matches "+91 98765-43210" with "9876543210").
     */
    suspend fun findConversationByAddress(address: String): Conversation? = withContext(Dispatchers.IO) {
        val clean = address.trim()
        if (clean.isEmpty()) return@withContext null
        dao.getConversationByAddress(clean)?.takeIf { it.deletedAt == null }?.let { return@withContext it.toDomain() }
        val targetKey = SenderNormalizer.normalizeForKey(clean)
        if (targetKey.isEmpty()) return@withContext null
        val candidates = dao.searchConversations(targetKey)
        candidates.firstOrNull {
            it.deletedAt == null && SenderNormalizer.normalizeForKey(it.address) == targetKey
        }?.toDomain()
    }

    // ── Search ────────────────────────────────────────────────

    suspend fun search(query: String, minTimestamp: Long = 0L): SearchResults =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (clean.isEmpty()) return@withContext SearchResults(emptyList(), emptyList())
            val conversations = dao.searchConversations(clean).map { it.toDomain() }
            val messages = dao.searchMessages(clean, minTimestamp).map { it.toDomain() }
            SearchResults(conversations, messages)
        }

    suspend fun saveSearchQuery(query: String) = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isNotEmpty()) {
            dao.saveSearchQuery(SearchHistoryEntity(clean, System.currentTimeMillis()))
        }
    }

    suspend fun deleteSearchQuery(query: String) = withContext(Dispatchers.IO) {
        dao.deleteSearchQuery(query)
    }

    suspend fun clearSearchHistory() = withContext(Dispatchers.IO) {
        dao.clearSearchHistory()
    }

    // ── Travel scanning ───────────────────────────────────────

    fun observeAllActiveMessages(): Flow<List<SmsMessage>> =
        dao.observeAllActiveMessages().map { list -> list.map { it.toDomain() } }

    // ── Versioned Backup & Restore ────────────────────────────

    suspend fun exportBackupJson(appVersion: String): Pair<String, com.sift.sms.data.backup.BackupStats> =
        withContext(Dispatchers.IO) {
            val conversations = dao.getAllConversations()
            val messages = dao.getAllMessages()
            val blocked = dao.getAllBlockedSenders()
            val overrides = dao.getAllCategoryOverrides()
            val json = com.sift.sms.data.backup.BackupCodec.encode(
                com.sift.sms.data.backup.BackupPayload(
                    schemaVersion = com.sift.sms.data.backup.BackupCodec.CURRENT_SCHEMA_VERSION,
                    appVersion = appVersion,
                    exportedAt = System.currentTimeMillis(),
                    conversations = conversations,
                    messages = messages,
                    blockedSenders = blocked,
                    categoryOverrides = overrides
                )
            )
            json to com.sift.sms.data.backup.BackupStats(
                conversationsCount = conversations.size,
                messagesCount = messages.size,
                blockedCount = blocked.size
            )
        }

    suspend fun importBackupJson(json: String): com.sift.sms.data.backup.BackupStats =
        withContext(Dispatchers.IO) {
            val payload = com.sift.sms.data.backup.BackupCodec.decode(json)

            // Restore blocked senders and category overrides first
            payload.blockedSenders.forEach { dao.insertBlockedSender(it) }
            payload.categoryOverrides.forEach { dao.upsertCategoryOverride(it) }

            // Restore conversations (without wiping newer local ones)
            if (payload.conversations.isNotEmpty()) {
                dao.upsertConversations(payload.conversations)
            }

            // Deduplicate messages using both systemId and content signature
            val existingSignatures = dao.getAllMessages()
                .map { com.sift.sms.data.backup.BackupCodec.messageSignature(it) }
                .toHashSet()
            val toInsert = payload.messages.filter { msg ->
                existingSignatures.add(com.sift.sms.data.backup.BackupCodec.messageSignature(msg))
            }
            if (toInsert.isNotEmpty()) {
                dao.insertMessages(toInsert)
            }

            val touchedThreads = toInsert.map { it.threadId }.toSet()
            touchedThreads.forEach { dao.refreshConversationMetadata(it) }

            com.sift.sms.data.backup.BackupStats(
                conversationsCount = payload.conversations.size,
                messagesCount = toInsert.size,
                blockedCount = payload.blockedSenders.size
            )
        }

    /** Exports an AES-256-GCM encrypted backup file protected by [passphrase]. */
    suspend fun exportEncryptedBackup(
        appVersion: String,
        passphrase: String
    ): Pair<String, com.sift.sms.data.backup.BackupStats> = withContext(Dispatchers.IO) {
        val (plainJson, stats) = exportBackupJson(appVersion)
        val encrypted = com.sift.sms.data.backup.BackupCrypto.encrypt(plainJson, passphrase)
        encrypted to stats
    }

    /** Decrypts an AES-256-GCM encrypted backup envelope with [passphrase] and imports it. */
    suspend fun importEncryptedBackup(
        encryptedContent: String,
        passphrase: String
    ): com.sift.sms.data.backup.BackupStats = withContext(Dispatchers.IO) {
        val plainJson = com.sift.sms.data.backup.BackupCrypto.decrypt(encryptedContent, passphrase)
        importBackupJson(plainJson)
    }

    // ── Synthetic Demo Seed (Debug/Empty-Preview Helper) ──────

    suspend fun seedSampleMessagesIfEmpty(): Boolean = withContext(Dispatchers.IO) {
        if (dao.getAllThreadIds().isNotEmpty()) return@withContext false
        val now = System.currentTimeMillis()
        val m = 60_000L
        val h = 60 * m
        val d = 24 * h

        data class Seed(
            val threadId: Long,
            val address: String,
            val name: String,
            val known: Boolean,
            val body: String,
            val offset: Long,
            val unread: Boolean,
            val direction: MessageDirection = MessageDirection.INCOMING,
            val starred: Boolean = false
        )

        val seeds = listOf(
            Seed(1, "+919876543210", "Aarav Sharma", true, "Are we still meeting for coffee around 6 PM?", 8 * m, true),
            Seed(1, "+919876543210", "Aarav Sharma", true, "I'll be near Indiranagar by 5:45", 14 * m, false, MessageDirection.OUTGOING),
            Seed(2, "VM-HDFCBK", "VM-HDFCBK", false, "482913 is your OTP for online transaction of INR 2,450.00 at SWIGGY. Valid for 10 mins. Do not share OTP.", 22 * m, true),
            Seed(3, "AD-ICICIB", "AD-ICICIB", false, "Acct XX4821 debited for Rs.1,850.00 on 23-Dec-26; UPI: coffee@okicici. Avl Bal: Rs.42,190.50.", 2 * h, false, starred = true),
            Seed(4, "+919811223344", "Priya Nair", true, "Sent you the itinerary PDF on email. Let me know if the timings look good!", 5 * h, false),
            Seed(5, "AX-AMZNIN", "AX-AMZNIN", false, "Your Amazon order #408-1928374 has shipped and is expected to be delivered tomorrow by 8 PM.", 9 * h, false),
            Seed(6, "BP-MYNTRA-P", "BP-MYNTRA-P", false, "Weekend Flash Sale is LIVE! Flat 50% OFF + extra 15% off with code SAVE15. Shop now. T&C apply.", 1 * d + 2 * h, true),
            Seed(7, "JD-JIOINF", "JD-JIOINF", false, "Your Jio plan of Rs.299 is active. Remaining data balance: 1.42 GB for today.", 2 * d, false)
        )

        val touched = linkedSetOf<Long>()
        for (s in seeds) {
            val result = classifier.classify(s.address, s.body, s.known)
            dao.insertMessage(
                MessageEntity(
                    systemId = null,
                    threadId = s.threadId,
                    address = s.address,
                    body = s.body,
                    timestamp = now - s.offset,
                    direction = s.direction.name,
                    status = if (s.direction == MessageDirection.OUTGOING) MessageStatus.DELIVERED.name else MessageStatus.RECEIVED.name,
                    isRead = !s.unread,
                    isStarred = s.starred,
                    category = result.category.id,
                    otpCode = if (s.direction == MessageDirection.INCOMING) result.otpCode else null
                )
            )
            touched.add(s.threadId)
        }

        for (tid in touched) {
            val latest = dao.getLatestMessageForThread(tid) ?: continue
            val seed = seeds.first { it.threadId == tid }
            dao.upsertConversation(
                ConversationEntity(
                    threadId = tid,
                    address = seed.address,
                    displayName = seed.name,
                    isKnownContact = seed.known,
                    snippet = latest.body,
                    lastTimestamp = latest.timestamp,
                    unreadCount = dao.countUnreadInThread(tid),
                    category = latest.category,
                    hasStarred = dao.hasStarredInThread(tid),
                    lastDirection = latest.direction,
                    lastOtpCode = latest.otpCode,
                    messageCount = dao.countMessagesInThread(tid)
                )
            )
        }
        true
    }
}

private fun ConversationEntity.toDomain(): Conversation = Conversation(
    threadId = threadId,
    address = address,
    displayName = displayName,
    contactPhotoUri = contactPhotoUri,
    isKnownContact = isKnownContact,
    snippet = snippet,
    lastTimestamp = lastTimestamp,
    unreadCount = unreadCount,
    category = SmsCategory.fromId(category),
    isCategoryPinned = isCategoryPinned,
    isArchived = isArchived,
    isSpam = isSpam,
    isBlocked = isBlocked,
    hasStarred = hasStarred,
    lastDirection = runCatching { MessageDirection.valueOf(lastDirection) }.getOrDefault(MessageDirection.INCOMING),
    lastOtpCode = lastOtpCode,
    messageCount = messageCount,
    subscriptionId = subscriptionId,
    deletedAt = deletedAt
)

private fun MessageEntity.toDomain(): SmsMessage = SmsMessage(
    id = id,
    systemId = systemId,
    threadId = threadId,
    address = address,
    body = body,
    timestamp = timestamp,
    direction = runCatching { MessageDirection.valueOf(direction) }.getOrDefault(MessageDirection.INCOMING),
    status = runCatching { MessageStatus.valueOf(status) }.getOrDefault(MessageStatus.RECEIVED),
    isRead = isRead,
    isStarred = isStarred,
    category = SmsCategory.fromId(category),
    otpCode = otpCode,
    subscriptionId = subscriptionId,
    isMultipart = isMultipart,
    deletedAt = deletedAt
)
