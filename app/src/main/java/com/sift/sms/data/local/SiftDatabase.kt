package com.sift.sms.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.sift.sms.data.local.dao.SiftDao
import com.sift.sms.data.local.entity.BlockedSenderEntity
import com.sift.sms.data.local.entity.CategoryOverrideEntity
import com.sift.sms.data.local.entity.ConversationEntity
import com.sift.sms.data.local.entity.MessageEntity
import com.sift.sms.data.local.entity.SearchHistoryEntity

@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class,
        BlockedSenderEntity::class,
        CategoryOverrideEntity::class,
        SearchHistoryEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class SiftDatabase : RoomDatabase() {
    abstract fun siftDao(): SiftDao

    companion object {
        const val DATABASE_NAME = "sift_sms.db"

        /** Adds soft-delete support (`deletedAt`) for 30-day Trash retention without data loss. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE conversations ADD COLUMN deletedAt INTEGER")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_conversations_deletedAt ON conversations(deletedAt)")
                db.execSQL("ALTER TABLE messages ADD COLUMN deletedAt INTEGER")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_messages_deletedAt ON messages(deletedAt)")
            }
        }
    }
}
