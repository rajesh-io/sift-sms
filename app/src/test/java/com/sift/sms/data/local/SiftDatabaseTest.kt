package com.sift.sms.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.sift.sms.data.local.dao.SiftDao
import com.sift.sms.data.local.entity.BlockedSenderEntity
import com.sift.sms.data.local.entity.CategoryOverrideEntity
import com.sift.sms.data.local.entity.ConversationEntity
import com.sift.sms.data.local.entity.MessageEntity
import com.sift.sms.data.local.entity.SearchHistoryEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = android.app.Application::class)
class SiftDatabaseTest {

    private lateinit var db: SiftDatabase
    private lateinit var dao: SiftDao

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, SiftDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.siftDao()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun `prevents duplicate messages with same systemId`() = runTest {
        val m1 = MessageEntity(
            systemId = 101L,
            threadId = 1L,
            address = "VM-HDFCBK",
            body = "OTP is 123456",
            timestamp = 1000L,
            direction = "INCOMING",
            status = "RECEIVED",
            isRead = false,
            category = "otp",
            otpCode = "123456"
        )
        val firstId = dao.insertMessage(m1)
        val dupId = dao.insertMessage(m1.copy(body = "Duplicate"))

        assertThat(firstId).isGreaterThan(0L)
        assertThat(dupId).isEqualTo(-1L)
        assertThat(dao.countMessagesInThread(1L)).isEqualTo(1)
    }

    @Test
    fun `archives and restores conversations without deleting messages`() = runTest {
        dao.upsertConversation(
            ConversationEntity(
                threadId = 1L,
                address = "+919876543210",
                displayName = "Aarav",
                snippet = "Hey there",
                lastTimestamp = 5000L,
                unreadCount = 0,
                category = "personal"
            )
        )
        dao.setArchived(listOf(1L), true)
        assertThat(dao.observeInboxConversations().first()).isEmpty()
        assertThat(dao.observeArchivedConversations().first()).hasSize(1)

        dao.setArchived(listOf(1L), false)
        assertThat(dao.observeInboxConversations().first()).hasSize(1)
        assertThat(dao.observeArchivedConversations().first()).isEmpty()
    }

    @Test
    fun `category summary aggregates counts and unread conversations`() = runTest {
        dao.upsertConversations(
            listOf(
                ConversationEntity(1, "VM-HDFCBK", "VM-HDFCBK", snippet = "OTP 1234", lastTimestamp = 10, unreadCount = 1, category = "otp"),
                ConversationEntity(2, "AD-ICICIB", "AD-ICICIB", snippet = "Debited", lastTimestamp = 20, unreadCount = 2, category = "transactions"),
                ConversationEntity(3, "BP-SALE-P", "BP-SALE-P", snippet = "50% off", lastTimestamp = 30, unreadCount = 0, category = "promotions")
            )
        )

        val summaries = dao.observeCategorySummaries().first().associateBy { it.category }
        assertThat(summaries["otp"]?.conversationCount).isEqualTo(1)
        assertThat(summaries["otp"]?.unreadCount).isEqualTo(1)
        assertThat(summaries["transactions"]?.unreadCount).isEqualTo(1)
        assertThat(summaries["promotions"]?.unreadCount).isEqualTo(0)
        assertThat(dao.observeTotalUnreadCount().first()).isEqualTo(3)
    }

    @Test
    fun `starring refreshes conversation hasStarred metadata`() = runTest {
        dao.upsertConversation(
            ConversationEntity(1, "+919876543210", "Aarav", snippet = "Save this", lastTimestamp = 100L, category = "personal")
        )
        val msgId = dao.insertMessage(
            MessageEntity(threadId = 1, address = "+919876543210", body = "Save this", timestamp = 100L, direction = "INCOMING", status = "RECEIVED", category = "personal")
        )
        dao.setMessageStarred(msgId, true)
        dao.refreshConversationMetadata(1L)

        assertThat(dao.getConversation(1L)?.hasStarred).isTrue()
        assertThat(dao.observeStarredMessages().first()).hasSize(1)
    }

    @Test
    fun `search finds matching messages and history persists`() = runTest {
        dao.insertMessage(
            MessageEntity(threadId = 2, address = "AD-ICICIB", body = "UPI payment of Rs 500", timestamp = 2000L, direction = "INCOMING", status = "RECEIVED", category = "transactions")
        )
        dao.saveSearchQuery(SearchHistoryEntity("UPI", 3000L))

        val matches = dao.searchMessages("upi", minTimestamp = 1000L)
        assertThat(matches).hasSize(1)
        assertThat(dao.observeSearchHistory().first().map { it.query }).containsExactly("UPI")

        dao.clearSearchHistory()
        assertThat(dao.observeSearchHistory().first()).isEmpty()
    }

    @Test
    fun `blocked sender and category override persist`() = runTest {
        dao.upsertConversation(
            ConversationEntity(5, "SPAM-1", "SPAM-1", snippet = "Buy now", lastTimestamp = 10L, category = "promotions")
        )
        dao.insertBlockedSender(BlockedSenderEntity("SPAM-1", "SPAM-1", 500L))
        dao.setBlockedByAddress("SPAM-1", true)
        dao.upsertCategoryOverride(CategoryOverrideEntity("HDFCBK", "transactions", 600L))

        assertThat(dao.isSenderBlocked("SPAM-1")).isTrue()
        assertThat(dao.observeInboxConversations().first()).isEmpty()
        assertThat(dao.observeSpamConversations().first()).hasSize(1)
        assertThat(dao.getCategoryOverride("HDFCBK")).isEqualTo("transactions")
    }

    @Test
    fun `trash soft-deletes restores and detects expired threads`() = runTest {
        val now = 100L * 24L * 60L * 60L * 1000L
        val thirtyOneDaysAgo = now - (31L * 24L * 60L * 60L * 1000L)
        dao.upsertConversation(
            ConversationEntity(9, "+919876543210", "Aarav", snippet = "Old chat", lastTimestamp = 1000L, category = "personal")
        )
        dao.moveConversationsToTrash(listOf(9L), thirtyOneDaysAgo)
        assertThat(dao.observeInboxConversations().first()).isEmpty()
        assertThat(dao.observeTrashedConversations().first()).hasSize(1)

        val cutoff = now - (30L * 24L * 60L * 60L * 1000L)
        assertThat(dao.getExpiredTrashedThreadIds(cutoff)).containsExactly(9L)

        dao.restoreConversationsFromTrash(listOf(9L))
        assertThat(dao.observeTrashedConversations().first()).isEmpty()
        assertThat(dao.observeInboxConversations().first()).hasSize(1)
    }

    @Test
    fun `individually deleted messages appear in trash and restore`() = runTest {
        dao.upsertConversation(
            ConversationEntity(10, "+919876543210", "Priya", snippet = "Msg 2", lastTimestamp = 2000L, category = "personal")
        )
        val m1 = dao.insertMessage(
            MessageEntity(threadId = 10, address = "+919876543210", body = "Msg 1", timestamp = 1000L, direction = "INCOMING", status = "RECEIVED", category = "personal")
        )
        dao.insertMessage(
            MessageEntity(threadId = 10, address = "+919876543210", body = "Msg 2", timestamp = 2000L, direction = "INCOMING", status = "RECEIVED", category = "personal")
        )
        dao.moveMessagesToTrash(listOf(m1), 5000L)

        assertThat(dao.observeMessagesForThread(10).first()).hasSize(1)
        assertThat(dao.observeTrashedMessages().first().map { it.id }).containsExactly(m1)

        dao.restoreMessagesFromTrash(listOf(m1))
        assertThat(dao.observeTrashedMessages().first()).isEmpty()
        assertThat(dao.observeMessagesForThread(10).first()).hasSize(2)
    }
}
