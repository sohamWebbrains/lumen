package com.lumen.music.data.account.lastfm

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.lumen.music.data.local.db.ScrobbleDao
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.io.IOException
import java.util.concurrent.TimeUnit

@HiltWorker
class ScrobbleFlushWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val dao: ScrobbleDao,
        private val client: LastFmClient,
    ) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result = flush(dao, client)

        companion object {
            const val NAME = "scrobble_flush"
            private const val BACKOFF_S = 60L

            @Suppress("ReturnCount")
            suspend fun flush(
                dao: ScrobbleDao,
                client: LastFmClient,
            ): Result {
                while (true) {
                    val batch = dao.pending(LastFmClient.MAX_BATCH)
                    if (batch.isEmpty()) return Result.success()
                    val outcome =
                        runCatching {
                            client.scrobble(
                                batch.map { Scrobble(it.artist, it.title, it.album, it.durationMs, it.startedAt / MS_PER_SECOND) },
                            )
                        }
                    val error = outcome.exceptionOrNull()
                    when {
                        error == null -> dao.delete(batch.map { it.id })
                        error is LastFmException && error.sessionInvalid -> return Result.failure()
                        error is LastFmException && !error.retryable -> dao.delete(batch.map { it.id })
                        error is IOException -> return Result.retry()
                        else -> return Result.retry()
                    }
                }
            }

            fun schedule(context: Context) {
                val request =
                    OneTimeWorkRequestBuilder<ScrobbleFlushWorker>()
                        .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_S, TimeUnit.SECONDS)
                        .build()
                WorkManager.getInstance(context).enqueueUniqueWork(NAME, ExistingWorkPolicy.KEEP, request)
            }

            private const val MS_PER_SECOND = 1000L
        }
    }
