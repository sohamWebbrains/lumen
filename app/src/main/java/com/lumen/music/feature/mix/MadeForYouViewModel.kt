package com.lumen.music.feature.mix

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumen.music.data.repository.catching
import com.lumen.music.domain.model.Mix
import com.lumen.music.domain.usecase.BuildMixesUseCase
import com.lumen.music.feature.home.SectionState
import com.lumen.music.playback.PlaybackContext
import com.lumen.music.playback.PlayerController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MadeForYouUiState(
    val mixes: SectionState<Mix> = SectionState.Loading,
    val refreshing: Boolean = false,
)

@HiltViewModel
class MadeForYouViewModel
    @Inject
    constructor(
        private val buildMixes: BuildMixesUseCase,
        private val player: PlayerController,
    ) : ViewModel() {
        private val mutableState = MutableStateFlow(MadeForYouUiState())
        val state: StateFlow<MadeForYouUiState> = mutableState.asStateFlow()

        init {
            viewModelScope.launch { load(forceRefresh = false) }
        }

        fun refresh() {
            if (mutableState.value.refreshing) return
            mutableState.update { it.copy(refreshing = true) }
            viewModelScope.launch {
                load(forceRefresh = true)
                mutableState.update { it.copy(refreshing = false) }
            }
        }

        fun play(mix: Mix) {
            player.play(mix.tracks, 0, PlaybackContext(PlaybackContext.TYPE_MIX, mix.id, mix.englishTitle))
        }

        private suspend fun load(forceRefresh: Boolean) {
            catching { buildMixes(forceRefresh) }
                .onSuccess { mixes -> mutableState.update { it.copy(mixes = SectionState.Ready(mixes)) } }
                .onFailure {
                    mutableState.update { state ->
                        if (state.mixes.items.isEmpty()) state.copy(mixes = SectionState.Failed) else state
                    }
                }
        }
    }
