package com.lumen.music.feature.importer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumen.music.data.account.AccountLinker
import com.lumen.music.data.importer.ImportReadiness
import com.lumen.music.data.importer.ImportRepository
import com.lumen.music.data.repository.catching
import com.lumen.music.domain.model.ExternalPlaylistSummary
import com.lumen.music.domain.model.ImportProgress
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ImportUiState(
    val link: String = "",
    val readiness: ImportReadiness = ImportReadiness.Unsupported,
    val starting: Boolean = false,
    val failedToStart: Boolean = false,
    val progress: ImportProgress? = null,
    val spotifyPlaylists: List<ExternalPlaylistSummary> = emptyList(),
) {
    val canImport: Boolean get() = readiness == ImportReadiness.Ready && !starting && progress == null
}

@HiltViewModel
class ImportViewModel
    @Inject
    constructor(
        private val imports: ImportRepository,
        private val accounts: AccountLinker,
    ) : ViewModel() {
        private val mutableState = MutableStateFlow(ImportUiState())
        val state: StateFlow<ImportUiState> = mutableState.asStateFlow()
        private var watcher: Job? = null

        init {
            viewModelScope.launch {
                accounts.status.collect { status ->
                    refreshReadiness()
                    loadSpotifyPlaylists(status.spotifyConnected)
                }
            }
        }

        fun reset() {
            watcher?.cancel()
            val playlists = mutableState.value.spotifyPlaylists
            mutableState.value = ImportUiState(spotifyPlaylists = playlists)
            loadSpotifyPlaylists(accounts.status.value.spotifyConnected)
        }

        fun pick(playlist: ExternalPlaylistSummary) {
            setLink(playlist.url)
            start()
        }

        fun setLink(link: String) {
            mutableState.update { it.copy(link = link, failedToStart = false, readiness = imports.readiness(link)) }
        }

        fun spotifyAuthUrl(): String? = runCatching { accounts.spotifyAuthUrl() }.getOrNull()

        fun start() {
            val current = mutableState.value
            if (!current.canImport) return
            mutableState.update { it.copy(starting = true, failedToStart = false) }
            viewModelScope.launch {
                catching { imports.start(current.link.trim()) }
                    .onSuccess(::watch)
                    .onFailure { mutableState.update { it.copy(starting = false, failedToStart = true) } }
            }
        }

        private fun watch(id: String) {
            watcher?.cancel()
            watcher =
                viewModelScope.launch {
                    imports.observe(id).collect { progress -> mutableState.update { it.copy(starting = false, progress = progress) } }
                }
        }

        private fun loadSpotifyPlaylists(connected: Boolean) {
            if (!connected) {
                mutableState.update { it.copy(spotifyPlaylists = emptyList()) }
                return
            }
            viewModelScope.launch {
                catching { imports.spotifyPlaylists() }.onSuccess { list -> mutableState.update { it.copy(spotifyPlaylists = list) } }
            }
        }

        private fun refreshReadiness() {
            mutableState.update { it.copy(readiness = imports.readiness(it.link)) }
        }
    }
