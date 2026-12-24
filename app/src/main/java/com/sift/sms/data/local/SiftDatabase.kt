package com.sift.sms.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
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
    version = 1,
    exportSchema = true
)
abstract class SiftDatabase : RoomDatabase() {
    abstract fun siftDao(): SiftDao

    companion object {
        const val DATABASE_NAME = "sift_sms.db"
    }
}
