package com.disha.app.data.sync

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
import com.disha.app.DishaApplication
import java.util.concurrent.TimeUnit

/**
 * WorkManager background worker that silently synchronizes approved Cloudflare Edge
 * content packs, user profiles, attempts, bookmarks, and SM-2 flashcard states with
 * Supabase whenever internet is available, without blocking the UI thread.
 */
class ContentSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val app = applicationContext as? DishaApplication ?: return Result.success()
            app.repository.runBackgroundSync()
            Result.success()
        } catch (_: Throwable) {
            Result.retry()
        }
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "disha_periodic_content_sync"
        private const val IMMEDIATE_WORK_NAME = "disha_launch_content_sync"

        private fun connectedConstraints(): Constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        fun schedulePeriodicSync(context: Context) {
            val request = PeriodicWorkRequestBuilder<ContentSyncWorker>(6, TimeUnit.HOURS)
                .setConstraints(connectedConstraints())
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }

        fun enqueueImmediateSync(context: Context) {
            val request = OneTimeWorkRequestBuilder<ContentSyncWorker>()
                .setConstraints(connectedConstraints())
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.KEEP,
                request,
            )
        }
    }
}
