package com.lumen.music.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumen.music.data.local.prefs.PreferenceEditor
import com.lumen.music.data.local.prefs.UserPreferences
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.playback.effects.isNormalizeSupported
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class PlaybackSettingsState(
    val crossfade: Boolean = false,
    val crossfadeSeconds: Int = UserPreferences().crossfadeSeconds,
    val gapless: Boolean = true,
    val normalize: Boolean = false,
    val normalizeSupported: Boolean = true,
    val autoplay: Boolean = true,
    val lyrics: Boolean = true,
    val mono: Boolean = false,
)

@HiltViewModel
class PlaybackSettingsViewModel
    @Inject
    constructor(
        preferences: UserPreferencesRepository,
    ) : ViewModel() {
        private val editor = PreferenceEditor(preferences, viewModelScope)

        val state: StateFlow<PlaybackSettingsState> =
            editor.preferences
                .map { prefs ->
                    PlaybackSettingsState(
                        crossfade = prefs.crossfadeEnabled,
                        crossfadeSeconds = prefs.crossfadeSeconds,
                        gapless = prefs.gapless,
                        normalize = prefs.normalizeVolume,
                        normalizeSupported = isNormalizeSupported(),
                        autoplay = prefs.autoplaySimilar,
                        lyrics = prefs.showLyrics,
                        mono = prefs.monoAudio,
                    )
                }.stateIn(
                    viewModelScope,
                    SharingStarted.WhileSubscribed(STOP_MS),
                    PlaybackSettingsState(normalizeSupported = isNormalizeSupported()),
                )

        fun setCrossfade(enabled: Boolean) = editor.edit { it.copy(crossfadeEnabled = enabled) }

        fun setCrossfadeSeconds(seconds: Int) = editor.edit { it.copy(crossfadeSeconds = seconds) }

        fun setGapless(enabled: Boolean) = editor.edit { it.copy(gapless = enabled) }

        fun setNormalize(enabled: Boolean) = editor.edit { it.copy(normalizeVolume = enabled) }

        fun setAutoplay(enabled: Boolean) = editor.edit { it.copy(autoplaySimilar = enabled) }

        fun setLyrics(enabled: Boolean) = editor.edit { it.copy(showLyrics = enabled) }

        fun setMono(enabled: Boolean) = editor.edit { it.copy(monoAudio = enabled) }

        private companion object {
            const val STOP_MS = 5_000L
        }
    }
