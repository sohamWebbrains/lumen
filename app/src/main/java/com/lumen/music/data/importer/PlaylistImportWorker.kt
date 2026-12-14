package com.lumen.music.data.importer

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.lumen.music.R
import com.lumen.music.domain.model.ImportProgress
import com.lumen.music.domain.model.ImportState
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class PlaylistImportWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val importer: PlaylistImporter,
    ) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            val id = inputData.getString(KEY_ID) ?: return Result.failure()
            runCatching { setForeground(foregroundInfo(null)) }
            val result = importer.run(id) { progress -> runCatching { setForeground(foregroundInfo(progress)) } }
            return if (result.state == ImportState.Done) Result.success() else Result.failure()
        }

        override suspend fun getForegroundInfo(): ForegroundInfo = foregroundInfo(null)

        private fun foregroundInfo(progress: ImportProgress?): ForegroundInfo {
            ensureChannel(applicationContext)
            val title = progress?.title ?: applicationContext.getString(R.string.import_notification_title)
            val builder =
                NotificationCompat
                    .Builder(applicationContext, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_stat_lumen)
                    .setContentTitle(title)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setSilent(true)
            if (progress != null && progress.total > 0) {
                builder
                    .setContentText(
                        applicationContext.resources.getQuantityString(
                            R.plurals.import_progress,
                            progress.total,
                            progress.processed,
                            progress.total,
                        ),
                    ).setProgress(progress.total, progress.processed, false)
            } else {
                builder.setProgress(0, 0, true)
            }
            val notification = builder.build()
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ForegroundInfo(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
            } else {
                ForegroundInfo(NOTIFICATION_ID, notification)
            }
        }

        companion object {
            const val KEY_ID = "import_id"
            private const val CHANNEL_ID = "imports"
            private const val NOTIFICATION_ID = 4107

            fun enqueue(
                context: Context,
                id: String,
            ) {
                val request =
                    OneTimeWorkRequestBuilder<PlaylistImportWorker>()
                        .setInputData(workDataOf(KEY_ID to id))
                        .build()
                WorkManager.getInstance(context).enqueueUniqueWork("import_$id", ExistingWorkPolicy.KEEP, request)
            }

            private fun ensureChannel(context: Context) {
                val manager = context.getSystemService(NotificationManager::class.java) ?: return
                if (manager.getNotificationChannel(CHANNEL_ID) != null) return
                manager.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, context.getString(R.string.import_channel_name), NotificationManager.IMPORTANCE_LOW),
                )
            }
        }
    }
