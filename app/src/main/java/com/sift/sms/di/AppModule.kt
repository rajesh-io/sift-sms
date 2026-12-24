package com.sift.sms.di

import android.content.Context
import androidx.room.Room
import com.sift.sms.data.local.SiftDatabase
import com.sift.sms.data.local.dao.SiftDao
import com.sift.sms.domain.classifier.RuleBasedSmsClassifier
import com.sift.sms.domain.classifier.SmsClassifier
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): SiftDatabase =
        Room.databaseBuilder(
            context,
            SiftDatabase::class.java,
            SiftDatabase.DATABASE_NAME
        )
            .addMigrations(SiftDatabase.MIGRATION_1_2)
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideSiftDao(database: SiftDatabase): SiftDao = database.siftDao()

    @Provides
    @Singleton
    fun provideSmsClassifier(): SmsClassifier = RuleBasedSmsClassifier()
}
