package com.lumen.music.playback

import android.content.Context
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList
import com.lumen.music.R

@OptIn(UnstableApi::class)
class LumenNotificationProvider(
    context: Context,
) : DefaultMediaNotificationProvider(context) {
    init {
        setSmallIcon(R.drawable.ic_stat_lumen)
    }

    override fun addNotificationActions(
        mediaSession: MediaSession,
        mediaButtons: ImmutableList<CommandButton>,
        builder: NotificationCompat.Builder,
        actionFactory: MediaNotification.ActionFactory,
    ): IntArray {
        builder.setColor(ACCENT).setColorized(false)
        return super.addNotificationActions(mediaSession, mediaButtons, builder, actionFactory)
    }

    companion object {
        const val ACCENT = 0xFF8B7CFF.toInt()
    }
}
