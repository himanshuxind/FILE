package com.gushu.nativeapp.data

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/** Network-constrained durable retry/catch-up worker. */
class GushuxSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        NativeChatRepository(applicationContext).syncAllConversations()
        Result.success()
    } catch (_: Throwable) {
        Result.retry()
    }

    companion object {
        private const val PERIODIC_NAME = "gushux-periodic-sync"
        private const val OUTBOX_NAME = "gushux-outbox-retry"
        private val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        fun schedule(context: Context) {
            val periodic = PeriodicWorkRequestBuilder<GushuxSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_NAME, ExistingPeriodicWorkPolicy.KEEP, periodic)
        }

        fun enqueueImmediate(context: Context) {
            val request = OneTimeWorkRequestBuilder<GushuxSyncWorker>().setConstraints(constraints)
                .setBackoffCriteria(androidx.work.BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS).build()
            WorkManager.getInstance(context).enqueueUniqueWork(OUTBOX_NAME, ExistingWorkPolicy.KEEP, request)
        }
    }
}
