package com.lumen.music.datainspector

import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumen.music.data.network.ConnectivityObserver
import com.lumen.music.data.repository.HistoryRepository
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.data.source.MusicSource
import com.lumen.music.data.source.MusicSourceRegistry
import com.lumen.music.data.source.SourceHealth
import com.lumen.music.data.source.audius.AudiusHostProvider
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.playback.PlaybackContext
import com.lumen.music.playback.PlaybackEvent
import com.lumen.music.playback.PlayerController
import com.lumen.music.playback.PlayerUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SourceSection(
    val source: SourceId,
    val tracks: List<Track>,
    val error: String? = null,
)

data class SourceProbe(
    val source: SourceId,
    val ok: Boolean,
    val millis: Long,
    val results: Int,
    val enabled: Boolean,
    val message: String?,
)

data class DataInspectorState(
    val loading: Boolean = true,
    val online: Boolean = false,
    val fixtureMode: Boolean = false,
    val audiusHost: String? = null,
    val sections: List<SourceSection> = emptyList(),
    val likedCount: Int = 0,
    val playlistCount: Int = 0,
    val recentCount: Int = 0,
    val followCount: Int = 0,
    val lastPlaybackEvent: String? = null,
    val probing: Boolean = false,
    val probes: List<SourceProbe> = emptyList(),
) {
    val backToBackTracks: List<Track>
        get() =
            listOfNotNull(
                sections.firstOrNull { it.source == SourceId.AUDIUS }?.tracks?.firstOrNull(),
                sections.firstOrNull { it.source == SourceId.JAMENDO }?.tracks?.firstOrNull(),
            )
}

@HiltViewModel
class DataInspectorViewModel
    @Inject
    constructor(
        private val registry: MusicSourceRegistry,
        private val hostProvider: AudiusHostProvider,
        private val connectivity: ConnectivityObserver,
        private val health: SourceHealth,
        library: LibraryRepository,
        history: HistoryRepository,
        private val player: PlayerController,
    ) : ViewModel() {
        private val mutableState = MutableStateFlow(DataInspectorState())
        val state: StateFlow<DataInspectorState> = mutableState.asStateFlow()
        val playerState: StateFlow<PlayerUiState> = player.state

        init {
            viewModelScope.launch {
                player.events.collect { event ->
                    val message =
                        when (event) {
                            is PlaybackEvent.TrackFailed -> "${event.message}: ${event.title}" + if (event.skipped) " (skipped)" else ""
                            is PlaybackEvent.PlayedInstead -> "${event.message}: ${event.title}"
                        }
                    Log.w(TAG, message)
                    mutableState.update { it.copy(lastPlaybackEvent = message) }
                }
            }
            viewModelScope.launch {
                combine(
                    library.likedCount,
                    library.playlists,
                    history.recentlyPlayed(RECENT_LIMIT),
                    library.followedArtists,
                    connectivity.isOnline,
                ) { liked, playlists, recent, follows, online ->
                    mutableState.update {
                        it.copy(
                            likedCount = liked,
                            playlistCount = playlists.size,
                            recentCount = recent.size,
                            followCount = follows.size,
                            online = online,
                        )
                    }
                }.collect {}
            }
            refresh()
        }

        fun refresh() {
            viewModelScope.launch {
                mutableState.update { it.copy(loading = true, fixtureMode = registry.fixtureActive) }
                val host = runCatching { hostProvider.currentHost() }.getOrNull()
                val sections =
                    registry
                        .active()
                        .map { source -> async { loadSection(source) } }
                        .awaitAll()
                sections.forEach { section ->
                    Log.i(TAG, "${section.source.displayName}: ${section.tracks.size} trending tracks, error=${section.error}")
                    section.tracks.forEachIndexed { index, track ->
                        Log.i(TAG, "  ${index + 1}. ${track.title} - ${track.artist.name} [${track.key}]")
                    }
                }
                Log.i(TAG, "Audius host: $host, online=${connectivity.isOnline.value}, fixture=${registry.fixtureActive}")
                mutableState.update { it.copy(loading = false, audiusHost = host, sections = sections) }
            }
        }

        fun probeSources() {
            viewModelScope.launch {
                mutableState.update { it.copy(probing = true) }
                val probes = registry.all().map { source -> async { probe(source) } }.awaitAll()
                probes.forEach {
                    Log.i(
                        TAG,
                        "Probe ${it.source.displayName}: ok=${it.ok} ${it.millis}ms results=${it.results} ${it.message.orEmpty()}",
                    )
                }
                mutableState.update { it.copy(probing = false, probes = probes) }
            }
        }

        @Suppress("TooGenericExceptionCaught")
        private suspend fun probe(source: MusicSource): SourceProbe {
            val started = SystemClock.elapsedRealtime()
            val enabled = registry.isEnabled(source.id)
            return try {
                val results = source.search(PROBE_QUERY, 0).size
                health.reportSuccess(source.id)
                SourceProbe(source.id, true, SystemClock.elapsedRealtime() - started, results, enabled, null)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                val failure = health.reportFailure(source.id, error)
                val message = listOfNotNull(failure?.name, error.message ?: error::class.java.simpleName).joinToString(": ")
                SourceProbe(source.id, false, SystemClock.elapsedRealtime() - started, 0, enabled, message)
            }
        }

        fun playBackToBack() {
            val tracks = mutableState.value.backToBackTracks
            Log.i(TAG, "Back-to-back: ${tracks.joinToString { "${it.title} [${it.key}]" }}")
            player.play(tracks, 0, PlaybackContext(PlaybackContext.TYPE_DEBUG, "debug:back-to-back", "Lumen Data"))
        }

        fun togglePlayPause() {
            player.togglePlayPause()
        }

        fun skipNext() {
            player.skipNext()
        }

        @Suppress("TooGenericExceptionCaught")
        private suspend fun loadSection(source: MusicSource): SourceSection =
            try {
                SourceSection(source.id, source.trending(0).take(TRACKS_PER_SOURCE))
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                SourceSection(source.id, emptyList(), error.message ?: error::class.java.simpleName)
            }

        private companion object {
            const val TAG = "LumenData"
            const val TRACKS_PER_SOURCE = 10
            const val RECENT_LIMIT = 50
            const val PROBE_QUERY = "love"
        }
    }
