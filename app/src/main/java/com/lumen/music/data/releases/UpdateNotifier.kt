package com.lumen.music.data.releases

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.lumen.music.R
import com.lumen.music.domain.model.MusicUpdate
import com.lumen.music.navigation.LaunchRequests
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class UpdateNotifier
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        fun post(updates: List<MusicUpdate>) {
            if (updates.isEmpty() || !canPost()) return
            ensureChannel()
            val resources = context.resources
            val first = updates.first()
            val lines = updates.map { "${it.title} · ${it.description(resources)}" }
            val builder =
                NotificationCompat
                    .Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_stat_lumen)
                    .setAutoCancel(true)
                    .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
                    .setContentIntent(openWhatsNew())
            if (updates.size == 1) {
                builder.setContentTitle(first.title).setContentText(first.description(resources)).setSubText(first.eyebrow(resources))
            } else {
                val style = NotificationCompat.InboxStyle()
                lines.take(MAX_LINES).forEach(style::addLine)
                builder
                    .setContentTitle(resources.getQuantityString(R.plurals.updates_notification_title, updates.size, updates.size))
                    .setContentText(lines.first())
                    .setStyle(style)
            }
            context.getSystemService(NotificationManager::class.java)?.notify(NOTIFICATION_ID, builder.build())
        }

        fun clear() {
            context.getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
        }

        private fun canPost(): Boolean {
            val granted =
                Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            return granted && NotificationManagerCompat.from(context).areNotificationsEnabled()
        }

        private fun openWhatsNew(): PendingIntent =
            PendingIntent.getActivity(
                context,
                NOTIFICATION_ID,
                LaunchRequests.whatsNewIntent(context),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        private fun ensureChannel() {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, context.getString(R.string.updates_channel_name), NotificationManager.IMPORTANCE_DEFAULT),
            )
        }

        companion object {
            const val CHANNEL_ID = "new_releases"
            const val NOTIFICATION_ID = 4108
            private const val MAX_LINES = 5
        }
    }
