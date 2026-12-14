package com.lumen.music.playback

import com.lumen.music.domain.model.TrackKey
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.CopyOnWriteArrayList

object Wav {
    fun silence(
        millis: Int,
        sampleRate: Int = 8_000,
        channels: Int = 1,
    ): ByteArray {
        val samples = sampleRate * millis / 1000
        val dataSize = samples * 2 * channels
        val header =
            ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
                put("RIFF".toByteArray())
                putInt(36 + dataSize)
                put("WAVE".toByteArray())
                put("fmt ".toByteArray())
                putInt(16)
                putShort(1)
                putShort(channels.toShort())
                putInt(sampleRate)
                putInt(sampleRate * 2 * channels)
                putShort((2 * channels).toShort())
                putShort(16)
                put("data".toByteArray())
                putInt(dataSize)
            }
        return ByteArrayOutputStream()
            .apply {
                write(header.array())
                write(ByteArray(dataSize))
            }.toByteArray()
    }
}

class RecordingResolver(
    private val urlFor: (TrackKey) -> String,
) : StreamResolver {
    val calls: MutableList<Pair<TrackKey, Boolean>> = CopyOnWriteArrayList()
    val requests: MutableList<StreamRequest> = CopyOnWriteArrayList()

    override suspend fun resolve(
        request: StreamRequest,
        forceRefresh: Boolean,
    ): String {
        calls += request.key to forceRefresh
        requests += request
        return urlFor(request.key)
    }
}
