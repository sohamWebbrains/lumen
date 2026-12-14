package com.lumen.music.playback

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener

@OptIn(UnstableApi::class)
class ChunkedDataSource(
    private val upstream: DataSource,
    private val chunkBytes: Long = DEFAULT_CHUNK_BYTES,
    private val shouldChunk: (Uri) -> Boolean = ::isGoogleVideo,
) : DataSource {
    private var spec: DataSpec? = null
    private var chunked = false
    private var nextPosition = 0L
    private var endPosition = C.LENGTH_UNSET.toLong()
    private var chunkRemaining = 0L
    private var chunkRequested = 0L

    override fun addTransferListener(transferListener: TransferListener) {
        upstream.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        spec = dataSpec
        chunked = shouldChunk(dataSpec.uri)
        if (!chunked) return upstream.open(dataSpec)
        nextPosition = dataSpec.position
        endPosition = if (dataSpec.length == C.LENGTH_UNSET.toLong()) C.LENGTH_UNSET.toLong() else dataSpec.position + dataSpec.length
        openChunk(dataSpec)
        val total = totalLength(upstream.responseHeaders)
        if (endPosition == C.LENGTH_UNSET.toLong() && total != null) endPosition = total
        return if (endPosition == C.LENGTH_UNSET.toLong()) C.LENGTH_UNSET.toLong() else endPosition - dataSpec.position
    }

    @Suppress("ReturnCount")
    override fun read(
        buffer: ByteArray,
        offset: Int,
        length: Int,
    ): Int {
        if (!chunked) return upstream.read(buffer, offset, length)
        if (length == 0) return 0
        while (true) {
            val read = upstream.read(buffer, offset, length)
            if (read != C.RESULT_END_OF_INPUT) {
                nextPosition += read
                chunkRemaining -= read
                return read
            }
            if (!hasMore()) return C.RESULT_END_OF_INPUT
            upstream.close()
            openChunk(spec ?: return C.RESULT_END_OF_INPUT)
        }
    }

    override fun getUri(): Uri? = upstream.uri

    override fun getResponseHeaders(): Map<String, List<String>> = upstream.responseHeaders

    override fun close() {
        spec = null
        upstream.close()
    }

    private fun hasMore(): Boolean {
        if (endPosition != C.LENGTH_UNSET.toLong()) return nextPosition < endPosition
        return chunkRemaining <= 0 && chunkRequested == chunkBytes
    }

    private fun openChunk(base: DataSpec) {
        val left = if (endPosition == C.LENGTH_UNSET.toLong()) chunkBytes else minOf(chunkBytes, endPosition - nextPosition)
        chunkRequested = left
        chunkRemaining = left
        upstream.open(base.subrange(nextPosition - base.position, left))
    }

    companion object {
        const val DEFAULT_CHUNK_BYTES = 10L * 1024 * 1024
        private val contentRange = Regex("""bytes\s+\d+-\d+/(\d+)""")

        fun isGoogleVideo(uri: Uri): Boolean = uri.host?.endsWith("googlevideo.com") == true

        fun totalLength(headers: Map<String, List<String>>): Long? {
            val value =
                headers.entries
                    .firstOrNull { it.key.equals("Content-Range", ignoreCase = true) }
                    ?.value
                    ?.firstOrNull() ?: return null
            return contentRange
                .find(value)
                ?.groupValues
                ?.get(1)
                ?.toLongOrNull()
        }
    }

    class Factory(
        private val upstream: DataSource.Factory,
        private val chunkBytes: Long = DEFAULT_CHUNK_BYTES,
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource = ChunkedDataSource(upstream.createDataSource(), chunkBytes)
    }
}
