package com.lumen.music.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.data.repository.GenreCatalog
import com.lumen.music.domain.model.Genre
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OnboardingGenresUiState(
    val genres: List<Genre>,
    val selected: Set<String> = emptySet(),
    val saving: Boolean = false,
) {
    val selectedCount: Int get() = selected.size

    val canContinue: Boolean get() = selected.isNotEmpty() && !saving
}

sealed interface OnboardingEvent {
    data object Next : OnboardingEvent

    data object Finished : OnboardingEvent
}

@HiltViewModel
class OnboardingGenresViewModel
    @Inject
    constructor(
        private val preferences: UserPreferencesRepository,
        genreCatalog: GenreCatalog,
    ) : ViewModel() {
        private val mutableState = MutableStateFlow(OnboardingGenresUiState(genres = genreCatalog.all))
        private val eventChannel = Channel<OnboardingEvent>(Channel.BUFFERED)
        private var touched = false

        val state: StateFlow<OnboardingGenresUiState> = mutableState.asStateFlow()
        val events: Flow<OnboardingEvent> = eventChannel.receiveAsFlow()

        init {
            viewModelScope.launch {
                val known = genreCatalog.all.map { it.id }.toSet()
                val saved =
                    preferences
                        .current()
                        .selectedGenres
                        .filter { it in known }
                        .toSet()
                if (!touched && saved.isNotEmpty()) mutableState.update { it.copy(selected = saved) }
            }
        }

        fun toggle(genreId: String) {
            touched = true
            mutableState.update { current ->
                val next = if (genreId in current.selected) current.selected - genreId else current.selected + genreId
                current.copy(selected = next)
            }
        }

        fun onContinue() {
            val current = mutableState.value
            if (!current.canContinue) return
            mutableState.update { it.copy(saving = true) }
            viewModelScope.launch {
                preferences.update { it.copy(selectedGenres = current.selected) }
                mutableState.update { it.copy(saving = false) }
                eventChannel.send(OnboardingEvent.Next)
            }
        }
    }
