package com.lumen.music.feature.profile

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumen.music.data.local.CoverFiles
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.data.repository.ArtistAvatars
import com.lumen.music.data.repository.HistoryRepository
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.domain.model.ArtistRef
import com.lumen.music.domain.model.ListeningSummary
import com.lumen.music.domain.model.LocalPlaylistSummary
import com.lumen.music.domain.model.PlayedTrack
import com.lumen.music.domain.model.StatsPeriod
import com.lumen.music.domain.usecase.ListeningStatsUseCase
import com.lumen.music.feature.home.RecentArtist
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ProfilePeriod(
    val period: StatsPeriod,
) {
    Year(StatsPeriod.ThisYear),
    Recent(StatsPeriod.Last30Days),
    All(StatsPeriod.AllTime),
    ;

    val next: ProfilePeriod get() = entries[(ordinal + 1) % entries.size]
}

data class ProfileStats(
    val period: ProfilePeriod = ProfilePeriod.Year,
    val summary: ListeningSummary = ListeningSummary(),
)

data class ProfileUiState(
    val loaded: Boolean = false,
    val name: String = "",
    val avatarUri: String? = null,
    val followingCount: Int = 0,
    val playlists: List<LocalPlaylistSummary> = emptyList(),
    val stats: ProfileStats = ProfileStats(),
    val reviewYear: Int? = null,
    val recentArtists: List<RecentArtist> = emptyList(),
)

data class ProfileDraft(
    val name: String,
    val avatarUri: String?,
    val savedAvatarUri: String?,
)

enum class ProfileEvent {
    Saved,
    PhotoFailed,
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ProfileViewModel
    @Inject
    constructor(
        private val preferences: UserPreferencesRepository,
        library: LibraryRepository,
        history: HistoryRepository,
        stats: ListeningStatsUseCase,
        private val avatars: ArtistAvatars,
        private val photos: CoverFiles,
    ) : ViewModel() {
        private val period = MutableStateFlow(ProfilePeriod.Year)
        private val mutableDraft = MutableStateFlow<ProfileDraft?>(null)
        val draft: StateFlow<ProfileDraft?> = mutableDraft.asStateFlow()
        private val eventChannel = Channel<ProfileEvent>(Channel.BUFFERED)
        val events: Flow<ProfileEvent> = eventChannel.receiveAsFlow()

        private val identity =
            combine(preferences.preferences, library.playlists, library.followedArtists) { prefs, playlists, following ->
                ProfileUiState(
                    loaded = true,
                    name = prefs.profileName,
                    avatarUri = prefs.profileAvatarUri,
                    followingCount = following.size,
                    playlists = playlists,
                )
            }

        private val periodStats =
            period.flatMapLatest { selected ->
                stats
                    .observe(
                        selected.period,
                    ).map { ProfileStats(selected, it.summary) }
            }

        private val recentArtists =
            history
                .recentlyPlayed(RECENT_SCAN)
                .map(::recentArtistsOf)
                .distinctUntilChanged()
                .transformLatest { artists ->
                    emit(artists.withAvatars())
                    if (avatars.load(artists.map { it.first.key })) emit(artists.withAvatars())
                }

        val state: StateFlow<ProfileUiState> =
            combine(identity, periodStats, stats.reviewYear(), recentArtists) { base, statistics, year, artists ->
                base.copy(stats = statistics, reviewYear = year, recentArtists = artists)
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), ProfileUiState())

        fun nextPeriod() = period.update { it.next }

        fun startEdit() {
            val current = state.value
            mutableDraft.value = ProfileDraft(current.name, current.avatarUri, current.avatarUri)
        }

        fun setName(value: String) = mutableDraft.update { it?.copy(name = value.take(NAME_LIMIT)) }

        fun setPhoto(source: Uri) {
            viewModelScope.launch {
                val imported = photos.import(source)
                if (imported == null) {
                    eventChannel.send(ProfileEvent.PhotoFailed)
                } else {
                    replacePhoto(imported)
                }
            }
        }

        fun removePhoto() {
            viewModelScope.launch { replacePhoto(null) }
        }

        fun save() {
            val edited = mutableDraft.value ?: return
            mutableDraft.value = null
            viewModelScope.launch {
                preferences.update { it.copy(profileName = edited.name.trim(), profileAvatarUri = edited.avatarUri) }
                edited.savedAvatarUri?.takeIf { it != edited.avatarUri }?.let { photos.delete(it) }
                eventChannel.send(ProfileEvent.Saved)
            }
        }

        fun discard() {
            val edited = mutableDraft.value ?: return
            mutableDraft.value = null
            viewModelScope.launch { edited.unsavedPhoto()?.let { photos.delete(it) } }
        }

        private suspend fun replacePhoto(uri: String?) {
            val before = mutableDraft.value
            if (before == null) {
                uri?.let { photos.delete(it) }
                return
            }
            mutableDraft.value = before.copy(avatarUri = uri)
            before.unsavedPhoto()?.let { photos.delete(it) }
        }

        private fun ProfileDraft.unsavedPhoto(): String? = avatarUri?.takeIf { it != savedAvatarUri }

        private fun recentArtistsOf(played: List<PlayedTrack>): List<Pair<ArtistRef, String?>> =
            played
                .map { it.track }
                .filter { it.artist.name.isNotBlank() }
                .distinctBy { it.artist.key }
                .take(RECENT_ARTISTS)
                .map { it.artist to it.artwork.thumbnail }

        private fun List<Pair<ArtistRef, String?>>.withAvatars(): List<RecentArtist> =
            map { (artist, fallback) -> RecentArtist(artist.key, artist.name, avatars.cached(artist.key) ?: fallback) }

        companion object {
            const val RECENT_ARTISTS = 4
            const val NAME_LIMIT = 40
            private const val RECENT_SCAN = 50
            private const val STOP_MS = 5_000L
        }
    }
