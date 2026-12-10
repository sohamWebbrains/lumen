package com.lumen.music.playback

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy

@OptIn(UnstableApi::class)
class PlayerFactory(
    private val context: Context,
    private val dataSourceFactory: DataSource.Factory,
) {
    fun create(): ExoPlayer =
        ExoPlayer
            .Builder(context)
            .setMediaSourceFactory(mediaSourceFactory(dataSourceFactory))
            .setAudioAttributes(MusicAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

    companion object {
        val MusicAttributes: AudioAttributes =
            AudioAttributes
                .Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build()

        fun mediaSourceFactory(dataSourceFactory: DataSource.Factory): MediaSource.Factory =
            DefaultMediaSourceFactory(dataSourceFactory).setLoadErrorHandlingPolicy(StaleUrlLoadErrorPolicy())
    }
}

@OptIn(UnstableApi::class)
class StaleUrlLoadErrorPolicy : DefaultLoadErrorHandlingPolicy() {
    override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo): Long {
        val error = loadErrorInfo.exception
        return if (error is HttpDataSource.InvalidResponseCodeException && error.responseCode in CLIENT_ERRORS) {
            C.TIME_UNSET
        } else {
            super.getRetryDelayMsFor(loadErrorInfo)
        }
    }

    private companion object {
        val CLIENT_ERRORS = 400..499
    }
}
