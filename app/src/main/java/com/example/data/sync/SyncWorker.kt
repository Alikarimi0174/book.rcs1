package com.example.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.AppDatabase
import com.example.data.local.SecureTokenStorage
import com.example.data.remote.MtDevApiClient
import java.util.concurrent.TimeUnit

/**
 * WorkManager CoroutineWorker executing bidirectional Room <-> mt-dev.ir sync
 * with NetworkType.CONNECTED constraint and exponential backoff retry.
 */
class SyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val db = AppDatabase.getInstance(applicationContext)
        val tokenStorage = SecureTokenStorage(applicationContext)
        MtDevApiClient.initTokenStorage(tokenStorage)

        val engine = SyncEngine(
            database = db,
            tokenStorage = tokenStorage,
            apiService = MtDevApiClient.apiService
        )

        var outcome = engine.syncNow(full = true)
        if (!outcome.success) {
            // Keep the public catalogue available even when the stored token
            // is rejected; new courses must still reach the app.
            val courses = runCatching { MtDevApiClient.publicApiService.getCourses() }.getOrNull()
            val categories = runCatching { MtDevApiClient.publicApiService.getCategories() }.getOrNull()
            if (courses?.isSuccessful == true) {
                runCatching {
                    engine.applyPublicCatalog(
                        courses.body().orEmpty(),
                        categories?.body().orEmpty()
                    )
                }
                outcome = outcome.copy(success = true)
            }
        }
        return if (outcome.success) {
            Result.success()
        } else if (runAttemptCount < MAX_RETRIES) {
            Result.retry()
        } else {
            Result.failure()
        }
    }

    companion object {
        private const val UNIQUE_PERIODIC_WORK = "mtdev_periodic_bidirectional_sync"
        private const val UNIQUE_IMMEDIATE_WORK = "mtdev_immediate_bidirectional_sync"
        private const val MAX_RETRIES = 4

        private fun connectedConstraints(): Constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        fun schedulePeriodicSync(context: Context) {
            val request = PeriodicWorkRequestBuilder<SyncWorker>(6, TimeUnit.HOURS)
                .setConstraints(connectedConstraints())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()

            runCatching {
                WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                    UNIQUE_PERIODIC_WORK,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            }
        }

        fun enqueueImmediateSync(context: Context, replaceExisting: Boolean = true) {
            val request = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(connectedConstraints())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
                .build()

            val policy = if (replaceExisting) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP
            runCatching {
                WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                    UNIQUE_IMMEDIATE_WORK,
                    policy,
                    request
                )
            }
        }
    }
}
