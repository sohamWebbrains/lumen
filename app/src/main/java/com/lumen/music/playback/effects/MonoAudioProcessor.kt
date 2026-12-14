package com.lumen.music.playback.effects

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer

@OptIn(UnstableApi::class)
class MonoAudioProcessor : BaseAudioProcessor() {
    @Volatile
    var enabled: Boolean = false

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        val mixable = inputAudioFormat.channelCount == STEREO && inputAudioFormat.encoding in Encodings
        return if (mixable) inputAudioFormat else AudioProcessor.AudioFormat.NOT_SET
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (!inputBuffer.hasRemaining()) return
        val output = replaceOutputBuffer(inputBuffer.remaining())
        when {
            !enabled -> output.put(inputBuffer)
            inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT -> mixFloats(inputBuffer, output)
            else -> mixShorts(inputBuffer, output)
        }
        output.flip()
    }

    private fun mixShorts(
        input: ByteBuffer,
        output: ByteBuffer,
    ) {
        while (input.remaining() >= Short.SIZE_BYTES * STEREO) {
            val mixed = ((input.short.toInt() + input.short.toInt()) / STEREO).toShort()
            output.putShort(mixed).putShort(mixed)
        }
    }

    private fun mixFloats(
        input: ByteBuffer,
        output: ByteBuffer,
    ) {
        while (input.remaining() >= Float.SIZE_BYTES * STEREO) {
            val mixed = (input.float + input.float) / STEREO
            output.putFloat(mixed).putFloat(mixed)
        }
    }

    private companion object {
        const val STEREO = 2
        val Encodings = setOf(C.ENCODING_PCM_16BIT, C.ENCODING_PCM_FLOAT)
    }
}
