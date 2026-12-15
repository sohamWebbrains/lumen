package com.lumen.music.playback

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.LoadControl
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy

@OptIn(UnstableApi::class)
class PlayerFactory(
    private val context: Context,
    private val dataSourceFactory: DataSource.Factory,
) {
    fun create(vararg audioProcessors: AudioProcessor): ExoPlayer =
        ExoPlayer
            .Builder(context, ProcessingRenderersFactory(context, audioProcessors.toList()))
            .setMediaSourceFactory(mediaSourceFactory(dataSourceFactory))
            .setLoadControl(quickStart())
            .setAudioAttributes(MusicAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

    companion object {
        private const val BUFFER_MS = 50_000
        private const val START_AFTER_MS = 500
        private const val RESUME_AFTER_MS = 1_500

        private fun quickStart(): LoadControl =
            DefaultLoadControl
                .Builder()
                .setBufferDurationsMs(BUFFER_MS, BUFFER_MS, START_AFTER_MS, RESUME_AFTER_MS)
                .build()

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
private class ProcessingRenderersFactory(
    context: Context,
    private val audioProcessors: List<AudioProcessor>,
) : DefaultRenderersFactory(context) {
    override fun buildAudioSink(
        context: Context,
        enableFloatOutput: Boolean,
        enableAudioOutputPlaybackParams: Boolean,
    ): AudioSink =
        DefaultAudioSink
            .Builder(context)
            .setEnableFloatOutput(enableFloatOutput)
            .setEnableAudioOutputPlaybackParameters(enableAudioOutputPlaybackParams)
            .setAudioProcessors(audioProcessors.toTypedArray())
            .build()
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
