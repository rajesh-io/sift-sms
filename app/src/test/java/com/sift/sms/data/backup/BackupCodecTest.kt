package com.sift.sms.data.backup

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.sift.sms.data.local.entity.BlockedSenderEntity
import com.sift.sms.data.local.entity.CategoryOverrideEntity
import com.sift.sms.data.local.entity.ConversationEntity
import com.sift.sms.data.local.entity.MessageEntity
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = android.app.Application::class)
class BackupCodecTest {

    @Test
    fun `round-trips full backup payload preserving all metadata`() {
        val original = BackupPayload(
            schemaVersion = BackupCodec.CURRENT_SCHEMA_VERSION,
            appVersion = "1.4.0",
            exportedAt = 1_766_672_228_000L,
            conversations = listOf(
                ConversationEntity(
                    threadId = 42L,
                    address = "+919876543210",
                    displayName = "Aarav Sharma",
                    isKnownContact = true,
                    snippet = "See you at 5 PM",
                    lastTimestamp = 1_766_600_000_000L,
                    unreadCount = 1,
                    category = "personal",
                    isArchived = false,
                    hasStarred = true,
                    subscriptionId = 2,
                    deletedAt = null
                )
            ),
            messages = listOf(
                MessageEntity(
                    systemId = 1001L,
                    threadId = 42L,
                    address = "+919876543210",
                    body = "See you at 5 PM",
                    timestamp = 1_766_600_000_000L,
                    direction = "INCOMING",
                    status = "RECEIVED",
                    isRead = false,
                    isStarred = true,
                    category = "personal",
                    subscriptionId = 2
                )
            ),
            blockedSenders = listOf(
                BlockedSenderEntity("SPAM-99", "SPAM-99", 1_766_500_000_000L, "promo")
            ),
            categoryOverrides = listOf(
                CategoryOverrideEntity("HDFCBK", "transactions", 1_766_400_000_000L)
            )
        )

        val json = BackupCodec.encode(original)
        val decoded = BackupCodec.decode(json)

        assertThat(decoded.schemaVersion).isEqualTo(1)
        assertThat(decoded.appVersion).isEqualTo("1.4.0")
        assertThat(decoded.conversations).hasSize(1)
        assertThat(decoded.conversations[0].displayName).isEqualTo("Aarav Sharma")
        assertThat(decoded.conversations[0].hasStarred).isTrue()
        assertThat(decoded.messages).hasSize(1)
        assertThat(decoded.messages[0].body).isEqualTo("See you at 5 PM")
        assertThat(decoded.messages[0].isStarred).isTrue()
        assertThat(decoded.messages[0].subscriptionId).isEqualTo(2)
        assertThat(decoded.blockedSenders).hasSize(1)
        assertThat(decoded.categoryOverrides).hasSize(1)
    }

    @Test
    fun `decodes future backup containing unknown extra fields and missing optional fields`() {
        val futureJson = """
            {
              "format": "sift-sms-backup",
              "schemaVersion": 9,
              "appVersion": "3.0.0",
              "exportedAt": 1900000000000,
              "futureTopLevelFlag": true,
              "conversations": [
                { "threadId": 7, "address": "VM-HDFCBK", "snippet": "Hi", "futureField": "ignored" }
              ],
              "messages": [
                { "threadId": 7, "address": "VM-HDFCBK", "body": "Hi", "timestamp": 12345, "newAiScore": 0.98 }
              ]
            }
        """.trimIndent()

        val decoded = BackupCodec.decode(futureJson)
        assertThat(decoded.schemaVersion).isEqualTo(9)
        assertThat(decoded.conversations).hasSize(1)
        assertThat(decoded.conversations[0].category).isEqualTo("other")
        assertThat(decoded.messages).hasSize(1)
        assertThat(decoded.messages[0].body).isEqualTo("Hi")
        assertThat(decoded.blockedSenders).isEmpty()
        assertThat(decoded.categoryOverrides).isEmpty()
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects unrecognized backup format`() {
        BackupCodec.decode("""{ "format": "not-sift", "messages": [] }""")
    }

    @Test
    fun `messageSignature deduplicates identical messages across different systemIds`() {
        val m1 = MessageEntity(systemId = 1L, threadId = 1L, address = "+919876543210", body = "Hello", timestamp = 5000L, direction = "INCOMING", status = "RECEIVED")
        val m2 = MessageEntity(systemId = 999L, threadId = 2L, address = "+919876543210", body = "Hello", timestamp = 5000L, direction = "INCOMING", status = "RECEIVED")
        assertThat(BackupCodec.messageSignature(m1)).isEqualTo(BackupCodec.messageSignature(m2))
    }
}
