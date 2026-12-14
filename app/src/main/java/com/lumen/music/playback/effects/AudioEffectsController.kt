package com.lumen.music.playback.effects

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import com.lumen.music.domain.audio.AudioEffectSettings

interface AudioEffectRack {
    fun update(settings: AudioEffectSettings)

    fun release()
}

fun interface AudioEffectRackFactory {
    fun create(sessionId: Int): AudioEffectRack
}

@OptIn(UnstableApi::class)
class AudioEffectsController(
    private val factory: AudioEffectRackFactory,
) {
    private var sessionId = C.AUDIO_SESSION_ID_UNSET
    private var settings = AudioEffectSettings()
    private var rack: AudioEffectRack? = null

    fun onSession(id: Int) {
        if (id == sessionId) return
        sessionId = id
        releaseRack()
        refresh()
    }

    fun onSettings(next: AudioEffectSettings) {
        settings = next
        refresh()
    }

    fun release() {
        releaseRack()
        sessionId = C.AUDIO_SESSION_ID_UNSET
    }

    private fun refresh() {
        if (!settings.active || sessionId == C.AUDIO_SESSION_ID_UNSET) {
            releaseRack()
            return
        }
        val applied =
            runCatching {
                val current = rack ?: factory.create(sessionId).also { rack = it }
                current.update(settings)
            }
        if (applied.isFailure) releaseRack()
    }

    private fun releaseRack() {
        val current = rack ?: return
        rack = null
        runCatching { current.release() }
    }
}
