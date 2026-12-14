package com.lumen.music.data.releases

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

@HiltWorker
class NewReleasesWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val checker: NewReleasesChecker,
        private val preferences: UserPreferencesRepository,
        private val notifier: UpdateNotifier,
    ) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            val result = checker.check()
            if (result.added.isNotEmpty() && preferences.current().notifyNewReleases) notifier.post(result.added)
            return if (result.nothingReached && runAttemptCount < MAX_RETRIES) Result.retry() else Result.success()
        }

        companion object {
            const val NAME = "new_releases"
            const val MAX_RETRIES = 3
            private const val INTERVAL_HOURS = 12L

            fun schedule(context: Context) {
                val request =
                    PeriodicWorkRequestBuilder<NewReleasesWorker>(INTERVAL_HOURS, TimeUnit.HOURS)
                        .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                        .build()
                WorkManager.getInstance(context).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, request)
            }
        }
    }
