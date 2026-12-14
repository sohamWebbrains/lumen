package com.lumen.music.data.source.youtube

import com.lumen.music.domain.model.AudioQuality

data class YouTubeAudioFormat(
    val url: String,
    val itag: Int,
    val bitrate: Int,
    val codec: AudioCodec,
)

enum class AudioCodec {
    Opus,
    Aac,
    Other,
}

fun interface YouTubeExtractor {
    suspend fun audioFormats(videoId: String): List<YouTubeAudioFormat>
}

class YouTubeStreamResolver(
    private val extractor: YouTubeExtractor,
) {
    suspend fun streamUrl(
        videoId: String,
        quality: AudioQuality,
    ): String? = choose(extractor.audioFormats(videoId), quality)?.url

    companion object {
        const val MIN_NORMAL_BITRATE = 64_000

        fun choose(
            formats: List<YouTubeAudioFormat>,
            quality: AudioQuality,
        ): YouTubeAudioFormat? {
            val playable = formats.filter { it.codec != AudioCodec.Other && it.url.isNotBlank() }.ifEmpty { formats }
            if (playable.isEmpty()) return null
            return when (quality) {
                AudioQuality.Low, AudioQuality.Normal -> {
                    playable.filter { it.bitrate > MIN_NORMAL_BITRATE }.minByOrNull { it.bitrate }
                        ?: playable.maxByOrNull { it.bitrate }
                }

                AudioQuality.High, AudioQuality.VeryHigh -> {
                    playable.maxWithOrNull(
                        compareBy<YouTubeAudioFormat> { it.bitrate }.thenBy {
                            if (it.codec ==
                                AudioCodec.Opus
                            ) {
                                1
                            } else {
                                0
                            }
                        },
                    )
                }
            }
        }
    }
}
