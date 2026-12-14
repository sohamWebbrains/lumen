package com.lumen.music.playback.effects

import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.os.Build
import androidx.annotation.RequiresApi
import com.lumen.music.domain.audio.AudioEffectSettings
import com.lumen.music.domain.audio.EqMath

fun isNormalizeSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P

object DeviceEffectRacks : AudioEffectRackFactory {
    override fun create(sessionId: Int): AudioEffectRack =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) DynamicsRack(sessionId) else LegacyEqualizerRack(sessionId)
}

@RequiresApi(Build.VERSION_CODES.P)
class DynamicsRack(
    sessionId: Int,
) : AudioEffectRack {
    internal val effect = DynamicsProcessing(PRIORITY, sessionId, config())

    override fun update(settings: AudioEffectSettings) {
        settings.gains.forEachIndexed { band, gain ->
            effect.setPreEqBandAllChannelsTo(band, DynamicsProcessing.EqBand(true, EqMath.BandCutoffs[band], gain))
        }
        effect.setMbcBandAllChannelsTo(0, compressor(settings.normalize))
        if (!effect.enabled) effect.enabled = true
    }

    override fun release() = effect.release()

    private companion object {
        const val PRIORITY = 0
        const val CHANNELS = 2
        const val COMPRESSOR_BANDS = 1
        const val FULL_RANGE_HZ = 20_000f
        const val COMPRESSOR_ATTACK_MS = 20f
        const val COMPRESSOR_RELEASE_MS = 250f
        const val COMPRESSOR_RATIO = 3f
        const val COMPRESSOR_THRESHOLD_DB = -24f
        const val COMPRESSOR_KNEE_DB = 8f
        const val COMPRESSOR_MAKEUP_DB = 8f
        const val GATE_THRESHOLD_DB = -90f
        const val UNITY_RATIO = 1f
        const val LIMITER_ATTACK_MS = 1f
        const val LIMITER_RELEASE_MS = 60f
        const val LIMITER_RATIO = 10f
        const val LIMITER_THRESHOLD_DB = -1f

        fun config(): DynamicsProcessing.Config =
            DynamicsProcessing.Config
                .Builder(
                    DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                    CHANNELS,
                    true,
                    EqMath.BandFrequencies.size,
                    true,
                    COMPRESSOR_BANDS,
                    false,
                    0,
                    true,
                ).setPreEqAllChannelsTo(
                    DynamicsProcessing.Eq(true, true, EqMath.BandFrequencies.size).apply {
                        EqMath.BandCutoffs.forEachIndexed { band, cutoff ->
                            setBand(band, DynamicsProcessing.EqBand(true, cutoff, 0f))
                        }
                    },
                ).setMbcAllChannelsTo(
                    DynamicsProcessing.Mbc(true, true, COMPRESSOR_BANDS).apply { setBand(0, compressor(enabled = false)) },
                ).setLimiterAllChannelsTo(
                    DynamicsProcessing.Limiter(
                        true,
                        true,
                        0,
                        LIMITER_ATTACK_MS,
                        LIMITER_RELEASE_MS,
                        LIMITER_RATIO,
                        LIMITER_THRESHOLD_DB,
                        0f,
                    ),
                ).build()

        fun compressor(enabled: Boolean): DynamicsProcessing.MbcBand =
            DynamicsProcessing.MbcBand(
                true,
                FULL_RANGE_HZ,
                COMPRESSOR_ATTACK_MS,
                COMPRESSOR_RELEASE_MS,
                if (enabled) COMPRESSOR_RATIO else UNITY_RATIO,
                COMPRESSOR_THRESHOLD_DB,
                COMPRESSOR_KNEE_DB,
                GATE_THRESHOLD_DB,
                UNITY_RATIO,
                0f,
                if (enabled) COMPRESSOR_MAKEUP_DB else 0f,
            )
    }
}

class LegacyEqualizerRack(
    sessionId: Int,
) : AudioEffectRack {
    internal val effect = Equalizer(0, sessionId)
    private val centers = (0 until effect.numberOfBands).map { effect.getCenterFreq(it.toShort()) / MILLIHERTZ }
    private val range = effect.bandLevelRange.let { it.first().toInt()..it.last().toInt() }

    override fun update(settings: AudioEffectSettings) {
        EqMath.deviceLevels(settings.gains, centers, range).forEachIndexed { band, level ->
            effect.setBandLevel(band.toShort(), level.toShort())
        }
        if (!effect.enabled) effect.enabled = true
    }

    override fun release() = effect.release()

    private companion object {
        const val MILLIHERTZ = 1_000f
    }
}
