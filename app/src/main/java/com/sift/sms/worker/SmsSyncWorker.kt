package com.sift.sms.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.sift.sms.data.repository.SmsRepository
import com.sift.sms.sms.SmsRoleHelper
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

@HiltWorker
class SmsSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: SmsRepository,
    private val roleHelper: SmsRoleHelper
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return runCatching {
            repository.purgeExpiredTrash()
            if (roleHelper.hasReadSmsPermission()) {
                val incremental = inputData.getBoolean(KEY_INCREMENTAL, true)
                repository.syncMessages(incremental = incremental)
            }
            Result.success()
        }.getOrElse { Result.retry() }
    }

    companion object {
        const val KEY_INCREMENTAL = "key_incremental"
        private const val PERIODIC_SYNC_NAME = "sift_periodic_sms_sync"

        fun enqueueOneTime(context: Context, incremental: Boolean = true) {
            val request = OneTimeWorkRequestBuilder<SmsSyncWorker>()
                .setInputData(androidx.work.workDataOf(KEY_INCREMENTAL to incremental))
                .build()
            WorkManager.getInstance(context).enqueue(request)
        }

        fun schedulePeriodic(context: Context) {
            val constraints = androidx.work.Constraints.Builder()
                .setRequiresBatteryNotLow(true)
                .build()
            val request = PeriodicWorkRequestBuilder<SmsSyncWorker>(6, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_SYNC_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
