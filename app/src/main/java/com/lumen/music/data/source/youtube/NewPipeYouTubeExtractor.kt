package com.lumen.music.data.source.youtube

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo

class NewPipeYouTubeExtractor(
    private val client: OkHttpClient,
) : YouTubeExtractor {
    override suspend fun audioFormats(videoId: String): List<YouTubeAudioFormat> {
        ensureInitialized(client)
        return runInterruptible(Dispatchers.IO) {
            val info = StreamInfo.getInfo(ServiceList.YouTube, WATCH_URL + videoId)
            info.audioStreams
                .filter { it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP && it.isUrl }
                .map { stream ->
                    YouTubeAudioFormat(
                        url = stream.content,
                        itag = stream.itag,
                        bitrate = stream.bitrate.takeIf { it > 0 } ?: (stream.averageBitrate * KBPS),
                        codec =
                            when (stream.format) {
                                MediaFormat.WEBMA_OPUS, MediaFormat.OPUS, MediaFormat.WEBMA -> AudioCodec.Opus
                                MediaFormat.M4A -> AudioCodec.Aac
                                else -> AudioCodec.Other
                            },
                    )
                }
        }
    }

    private companion object {
        const val WATCH_URL = "https://www.youtube.com/watch?v="
        const val KBPS = 1000
        private val lock = Any()

        @Volatile
        private var initialized = false

        fun ensureInitialized(client: OkHttpClient) {
            if (initialized) return
            synchronized(lock) {
                if (initialized) return
                NewPipe.init(OkHttpNewPipeDownloader(client), Localization("en", "US"), ContentCountry("US"))
                initialized = true
            }
        }
    }
}

class OkHttpNewPipeDownloader(
    private val client: OkHttpClient,
) : Downloader() {
    override fun execute(request: Request): Response {
        val body = request.dataToSend()?.toRequestBody()
        val builder =
            okhttp3.Request
                .Builder()
                .url(request.url())
                .method(request.httpMethod(), if (request.httpMethod() == "GET" || request.httpMethod() == "HEAD") null else body)
                .header("User-Agent", USER_AGENT)
        request.headers().forEach { (name, values) ->
            builder.removeHeader(name)
            values.forEach { builder.addHeader(name, it) }
        }
        client.newCall(builder.build()).execute().use { response ->
            if (response.code == TOO_MANY_REQUESTS) {
                throw ReCaptchaException("YouTube asked for a captcha", request.url())
            }
            return Response(
                response.code,
                response.message,
                response.headers.toMultimap(),
                response.body.string(),
                response.request.url.toString(),
            )
        }
    }

    private companion object {
        const val TOO_MANY_REQUESTS = 429
        const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:128.0) Gecko/20100101 Firefox/128.0"
    }
}
