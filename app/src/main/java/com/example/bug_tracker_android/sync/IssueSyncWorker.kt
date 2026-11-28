package com.example.bug_tracker_android.sync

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
import androidx.work.workDataOf
import com.example.bug_tracker_android.BugTrackerApplication
import com.example.bug_tracker_android.data.isRetryable
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException

class IssueSyncWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result = syncMutex.withLock {
        val repository = (applicationContext as BugTrackerApplication).repository
        val retryResult = if (inputData.getBoolean(MANUAL_SYNC, false)) {
            Result.failure()
        } else {
            Result.retry()
        }
        try {
            repository.synchronize()
            Result.success()
        } catch (error: HttpException) {
            if (error.isRetryable()) retryResult else Result.failure()
        } catch (_: IOException) {
            retryResult
        }
    }

    companion object {
        private const val MANUAL_SYNC = "manual-sync"
        private const val MANUAL_WORK_NAME = "issue-sync-now"
        private val syncMutex = Mutex()
        private val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        fun enqueue(context: Context) {
            val request = OneTimeWorkRequestBuilder<IssueSyncWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                "issue-sync", ExistingWorkPolicy.APPEND_OR_REPLACE, request,
            )
        }

        fun enqueueManual(context: Context) {
            val request = OneTimeWorkRequestBuilder<IssueSyncWorker>()
                .setConstraints(constraints)
                .setInputData(workDataOf(MANUAL_SYNC to true))
                .build()
            // A user-triggered sync can run while the automatic chain is in backoff.
            WorkManager.getInstance(context).enqueueUniqueWork(
                MANUAL_WORK_NAME, ExistingWorkPolicy.KEEP, request,
            )
        }

        fun observeManualWork(context: Context) =
            WorkManager.getInstance(context).getWorkInfosForUniqueWorkFlow(MANUAL_WORK_NAME)

        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<IssueSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "periodic-issue-sync", ExistingPeriodicWorkPolicy.KEEP, request,
            )
        }
    }
}
