package com.lumen.music.playback.effects

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class MonoAudioProcessorTest {
    private val processor = MonoAudioProcessor()

    private fun configure(
        channels: Int,
        encoding: Int,
    ) {
        processor.configure(AudioFormat(48_000, channels, encoding))
        processor.flush(androidx.media3.common.audio.AudioProcessor.StreamMetadata.DEFAULT)
    }

    private fun shorts(vararg samples: Short): ByteBuffer =
        ByteBuffer.allocateDirect(samples.size * 2).order(ByteOrder.nativeOrder()).apply {
            samples.forEach(::putShort)
            flip()
        }

    private fun process(vararg samples: Short): List<Short> {
        processor.queueInput(shorts(*samples))
        val output = processor.output
        return buildList { while (output.hasRemaining()) add(output.short) }
    }

    @Test
    fun given_monoOn_when_stereoPlayed_then_bothChannelsCarryTheAverage() {
        configure(2, C.ENCODING_PCM_16BIT)
        processor.enabled = true

        assertThat(process(1_000, 3_000, Short.MAX_VALUE, Short.MAX_VALUE, -400, 0))
            .containsExactly(2_000.toShort(), 2_000.toShort(), Short.MAX_VALUE, Short.MAX_VALUE, (-200).toShort(), (-200).toShort())
            .inOrder()
    }

    @Test
    fun given_playing_when_monoToggled_then_takesEffectOnTheNextBuffer() {
        configure(2, C.ENCODING_PCM_16BIT)

        assertThat(process(10, 30)).containsExactly(10.toShort(), 30.toShort()).inOrder()
        processor.enabled = true
        assertThat(process(10, 30)).containsExactly(20.toShort(), 20.toShort()).inOrder()
        processor.enabled = false
        assertThat(process(10, 30)).containsExactly(10.toShort(), 30.toShort()).inOrder()
    }

    @Test
    fun given_floatAudio_when_monoOn_then_averaged() {
        configure(2, C.ENCODING_PCM_FLOAT)
        processor.enabled = true
        val input =
            ByteBuffer.allocateDirect(8).order(ByteOrder.nativeOrder()).apply {
                putFloat(0.5f)
                putFloat(-0.25f)
                flip()
            }

        processor.queueInput(input)

        val output = processor.output
        assertThat(output.float).isEqualTo(0.125f)
        assertThat(output.float).isEqualTo(0.125f)
    }

    @Test
    fun given_singleChannelAudio_when_configured_then_processorStaysOutOfTheWay() {
        configure(1, C.ENCODING_PCM_16BIT)

        assertThat(processor.isActive).isFalse()
    }
}
