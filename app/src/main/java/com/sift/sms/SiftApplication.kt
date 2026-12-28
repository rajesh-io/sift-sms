package com.sift.sms

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.sift.sms.data.local.PreferencesDataSource
import com.sift.sms.launcher.AppIconManager
import com.sift.sms.sms.notification.NotificationHelper
import com.sift.sms.worker.SmsSyncWorker
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class SiftApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var notificationHelper: NotificationHelper

    @Inject
    lateinit var preferencesDataSource: PreferencesDataSource

    @Inject
    lateinit var appIconManager: AppIconManager

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        notificationHelper.ensureChannelsCreated()
        SmsSyncWorker.schedulePeriodic(this)
        appScope.launch {
            val savedIcon = preferencesDataSource.preferences.first().appIcon
            appIconManager.reconcileWithSaved(savedIcon)
        }
    }
}
