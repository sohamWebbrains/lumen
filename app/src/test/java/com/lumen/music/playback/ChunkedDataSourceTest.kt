package com.lumen.music.playback

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChunkedDataSourceTest {
    private val data = ByteArray(25) { it.toByte() }

    private fun readAll(source: DataSource): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(7)
        while (true) {
            val read = source.read(buffer, 0, buffer.size)
            if (read == C.RESULT_END_OF_INPUT) break
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    @Test
    fun given_googleVideoUrl_when_reading_then_requestsBoundedRanges() {
        val upstream = RangeSource(data)
        val source = ChunkedDataSource(upstream, chunkBytes = 10)

        val length = source.open(DataSpec(Uri.parse("https://rr1---sn.googlevideo.com/videoplayback?id=1")))
        val bytes = readAll(source)
        source.close()

        assertThat(length).isEqualTo(25)
        assertThat(bytes).isEqualTo(data)
        assertThat(upstream.opened.map { it.position to it.length }).containsExactly(0L to 10L, 10L to 10L, 20L to 5L).inOrder()
    }

    @Test
    fun given_seekPosition_when_reading_then_chunksStartThere() {
        val upstream = RangeSource(data)
        val source = ChunkedDataSource(upstream, chunkBytes = 10)

        source.open(
            DataSpec
                .Builder()
                .setUri("https://rr1.googlevideo.com/x")
                .setPosition(12)
                .build(),
        )
        val bytes = readAll(source)

        assertThat(bytes).isEqualTo(data.copyOfRange(12, 25))
        assertThat(upstream.opened.map { it.position to it.length }).containsExactly(12L to 10L, 22L to 3L).inOrder()
    }

    @Test
    fun given_otherHost_when_reading_then_passesThroughUnchunked() {
        val upstream = RangeSource(data)
        val source = ChunkedDataSource(upstream, chunkBytes = 10)

        source.open(DataSpec(Uri.parse("https://aac.saavncdn.com/a.mp4")))
        assertThat(readAll(source)).isEqualTo(data)
        assertThat(upstream.opened.single().length).isEqualTo(C.LENGTH_UNSET.toLong())
    }

    @Test
    fun given_contentRange_when_parsed_then_returnsTotal() {
        assertThat(ChunkedDataSource.totalLength(mapOf("content-range" to listOf("bytes 0-9/25")))).isEqualTo(25)
        assertThat(ChunkedDataSource.totalLength(emptyMap())).isNull()
    }

    private class RangeSource(
        private val data: ByteArray,
    ) : DataSource {
        val opened = mutableListOf<DataSpec>()
        private var position = 0
        private var end = 0
        private var headers: Map<String, List<String>> = emptyMap()
        private var uri: Uri? = null

        override fun addTransferListener(transferListener: TransferListener) = Unit

        override fun open(dataSpec: DataSpec): Long {
            opened += dataSpec
            uri = dataSpec.uri
            position = dataSpec.position.toInt()
            end = if (dataSpec.length == C.LENGTH_UNSET.toLong()) data.size else minOf(data.size, position + dataSpec.length.toInt())
            headers = mapOf("Content-Range" to listOf("bytes $position-${end - 1}/${data.size}"))
            return (end - position).toLong()
        }

        override fun read(
            buffer: ByteArray,
            offset: Int,
            length: Int,
        ): Int {
            if (position >= end) return C.RESULT_END_OF_INPUT
            val count = minOf(length, end - position)
            System.arraycopy(data, position, buffer, offset, count)
            position += count
            return count
        }

        override fun getUri(): Uri? = uri

        override fun getResponseHeaders(): Map<String, List<String>> = headers

        override fun close() = Unit
    }
}
