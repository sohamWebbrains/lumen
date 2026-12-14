package com.lumen.music.feature.equalizer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumen.music.data.local.prefs.PreferenceEditor
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.domain.audio.EqMath
import com.lumen.music.domain.audio.EqPreset
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class EqualizerState(
    val enabled: Boolean = false,
    val preset: EqPreset = EqPreset.Flat,
    val bands: List<Float> = EqMath.FlatBands,
    val bassDb: Float = 0f,
    val trebleDb: Float = 0f,
)

@HiltViewModel
class EqualizerViewModel
    @Inject
    constructor(
        preferences: UserPreferencesRepository,
    ) : ViewModel() {
        private val editor = PreferenceEditor(preferences, viewModelScope)

        val state: StateFlow<EqualizerState> =
            editor.preferences
                .map { EqualizerState(it.eqEnabled, it.eqPreset, it.eqBands, it.bassDb, it.trebleDb) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), EqualizerState())

        fun setEnabled(enabled: Boolean) = editor.edit { it.copy(eqEnabled = enabled) }

        fun selectPreset(preset: EqPreset) {
            val bands = EqMath.bandsOf(preset) ?: return
            editor.edit { it.copy(eqEnabled = true, eqPreset = preset, eqBands = bands) }
        }

        fun setBand(
            index: Int,
            gainDb: Float,
        ) = editor.edit { it.copy(eqEnabled = true, eqPreset = EqPreset.Custom, eqBands = EqMath.withBand(it.eqBands, index, gainDb)) }

        fun setBass(gainDb: Float) = editor.edit { it.copy(eqEnabled = true, bassDb = gainDb) }

        fun setTreble(gainDb: Float) = editor.edit { it.copy(eqEnabled = true, trebleDb = gainDb) }

        private companion object {
            const val STOP_MS = 5_000L
        }
    }
