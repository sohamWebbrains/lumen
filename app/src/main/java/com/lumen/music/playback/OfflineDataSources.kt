package com.lumen.music.playback

import android.net.Uri
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.TransferListener
import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.domain.model.TrackKey
import kotlinx.coroutines.runBlocking
import java.io.IOException
import java.io.InterruptedIOException

class StreamChangedException(
    key: TrackKey,
) : IOException("The stream for $key no longer matches the part already downloaded")

@OptIn(UnstableApi::class)
class OfflineFirstDataSource(
    private val downloaded: DataSource,
    private val streaming: DataSource,
    private val isDownloaded: (String) -> Boolean,
    private val quality: () -> AudioQuality,
) : DataSource {
    private class Choice(
        val key: TrackKey,
        val source: DataSource,
        val uri: Uri,
    )

    private var choice: Choice? = null
    private var active: DataSource? = null

    override fun addTransferListener(transferListener: TransferListener) {
        downloaded.addTransferListener(transferListener)
        streaming.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        val key = LumenUri.parse(dataSpec.uri.toString())
        if (key == null) {
            active = streaming
            return streaming.open(dataSpec)
        }
        val chosen = choice?.takeIf { it.key == key } ?: choose(key, dataSpec.uri).also { choice = it }
        active = chosen.source
        return chosen.source.open(dataSpec.buildUpon().setUri(chosen.uri).build())
    }

    private fun choose(
        key: TrackKey,
        uri: Uri,
    ): Choice =
        if (isDownloaded(key.value)) {
            Choice(key, downloaded, LumenUri.forTrack(key).toUri())
        } else {
            Choice(key, streaming, LumenUri.withQuality(uri.toString(), quality()).toUri())
        }

    override fun read(
        buffer: ByteArray,
        offset: Int,
        length: Int,
    ): Int = checkNotNull(active).read(buffer, offset, length)

    override fun getUri(): Uri? = active?.uri

    override fun getResponseHeaders(): Map<String, List<String>> = active?.responseHeaders.orEmpty()

    override fun close() {
        active?.close()
        active = null
    }
}

@OptIn(UnstableApi::class)
class RefreshingDataSource(
    private val upstream: DataSource,
    private val resolver: StreamResolver,
    private val knownLength: (String) -> Long?,
) : DataSource {
    override fun addTransferListener(transferListener: TransferListener) {
        upstream.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        val request = LumenUri.request(dataSpec.uri.toString()) ?: return upstream.open(dataSpec)
        val length =
            try {
                openResolved(dataSpec, request, forceRefresh = false)
            } catch (stale: HttpDataSource.InvalidResponseCodeException) {
                if (stale.responseCode !in CLIENT_ERRORS) throw stale
                upstream.close()
                openRefreshed(dataSpec, request)
            }
        val total = ChunkedDataSource.totalLength(upstream.responseHeaders)
        val known = knownLength(request.key.value)
        if (total != null && known != null && total != known) {
            upstream.close()
            throw StreamChangedException(request.key)
        }
        return length
    }

    private fun openRefreshed(
        spec: DataSpec,
        request: StreamRequest,
    ): Long =
        try {
            openResolved(spec, request, forceRefresh = true)
        } catch (outOfRange: HttpDataSource.InvalidResponseCodeException) {
            if (outOfRange.responseCode != RANGE_NOT_SATISFIABLE) throw outOfRange
            throw StreamChangedException(request.key)
        }

    private fun openResolved(
        spec: DataSpec,
        request: StreamRequest,
        forceRefresh: Boolean,
    ): Long {
        val resolved =
            spec
                .buildUpon()
                .setUri(resolve(request, forceRefresh))
                .setKey(request.key.value)
                .build()
        return upstream.open(resolved)
    }

    @Suppress("TooGenericExceptionCaught", "ThrowsCount")
    private fun resolve(
        request: StreamRequest,
        forceRefresh: Boolean,
    ): String =
        try {
            runBlocking { resolver.resolve(request, forceRefresh) }
        } catch (interrupted: InterruptedException) {
            throw InterruptedIOException().initCause(interrupted)
        } catch (error: IOException) {
            throw error
        } catch (error: Exception) {
            throw IOException("Couldn't resolve ${request.key}", error)
        }

    override fun read(
        buffer: ByteArray,
        offset: Int,
        length: Int,
    ): Int = upstream.read(buffer, offset, length)

    override fun getUri(): Uri? = upstream.uri

    override fun getResponseHeaders(): Map<String, List<String>> = upstream.responseHeaders

    override fun close() = upstream.close()

    private companion object {
        val CLIENT_ERRORS = 400..499
        const val RANGE_NOT_SATISFIABLE = 416
    }
}
