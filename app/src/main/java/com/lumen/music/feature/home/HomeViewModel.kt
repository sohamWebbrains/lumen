package com.lumen.music.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumen.music.data.local.db.NotificationDao
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.data.network.ConnectivityObserver
import com.lumen.music.data.repository.CatalogRepository
import com.lumen.music.data.repository.ChartsRepository
import com.lumen.music.data.repository.GenreCatalog
import com.lumen.music.data.repository.HistoryRepository
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.data.repository.catching
import com.lumen.music.domain.model.ContentKey
import com.lumen.music.domain.model.HomeShelf
import com.lumen.music.domain.model.Mix
import com.lumen.music.domain.model.PlayedTrack
import com.lumen.music.domain.model.RecentContext
import com.lumen.music.domain.model.ShelfItem
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.usecase.BuildMixesUseCase
import com.lumen.music.navigation.ContentTarget
import com.lumen.music.playback.PlaybackContext
import com.lumen.music.playback.PlayerController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalTime
import javax.inject.Inject

@Suppress("TooManyFunctions", "LongParameterList")
@HiltViewModel
class HomeViewModel
    @Inject
    constructor(
        private val buildMixes: BuildMixesUseCase,
        private val catalog: CatalogRepository,
        private val charts: ChartsRepository,
        private val history: HistoryRepository,
        private val library: LibraryRepository,
        private val preferences: UserPreferencesRepository,
        private val genres: GenreCatalog,
        notifications: NotificationDao,
        private val connectivity: ConnectivityObserver,
        private val player: PlayerController,
        private val clock: Clock,
    ) : ViewModel() {
        private val mutableState =
            MutableStateFlow(HomeUiState(greeting = greetingNow(), offline = !connectivity.isOnline.value))
        val state: StateFlow<HomeUiState> = mutableState.asStateFlow()

        private val mixes = MutableStateFlow<List<Mix>?>(null)
        private val resolvedShortcuts = HashMap<String, Shortcut>()
        private val artistAvatars = HashMap<String, String?>()

        init {
            viewModelScope.launch {
                preferences.preferences.collect { prefs ->
                    mutableState.update { it.copy(profileName = prefs.profileName, avatarUri = prefs.profileAvatarUri) }
                }
            }
            viewModelScope.launch {
                notifications.observeUnreadCount().collect { count -> mutableState.update { it.copy(hasUnread = count > 0) } }
            }
            viewModelScope.launch {
                connectivity.isOnline.collect { online ->
                    val wasOffline = mutableState.value.offline
                    mutableState.update { it.copy(offline = !online) }
                    if (online && wasOffline) reloadMissing()
                }
            }
            viewModelScope.launch {
                combine(history.recentContexts(SHORTCUT_SCAN), mixes) { contexts, mixList -> contexts to mixList }
                    .collectLatest { (contexts, mixList) -> resolveShortcuts(contexts, mixList) }
            }
            viewModelScope.launch {
                history.recentlyPlayed(RECENT_SCAN).collectLatest(::resolveArtists)
            }
            viewModelScope.launch { loadMixes(forceRefresh = false) }
            viewModelScope.launch { loadTrending() }
            viewModelScope.launch { loadFresh() }
            viewModelScope.launch { loadCharts(forceRefresh = false) }
            viewModelScope.launch { loadShelves() }
        }

        fun setFilter(filter: HomeFilter) {
            mutableState.update { it.copy(filter = filter) }
        }

        fun refresh() {
            if (mutableState.value.refreshing) return
            mutableState.update { it.copy(refreshing = true, greeting = greetingNow()) }
            viewModelScope.launch {
                listOf(
                    launch { loadMixes(forceRefresh = true) },
                    launch { loadTrending() },
                    launch { loadFresh() },
                    launch { loadCharts(forceRefresh = true) },
                    launch { loadShelves() },
                ).joinAll()
                mutableState.update { it.copy(refreshing = false) }
            }
        }

        fun retry(section: HomeSection) {
            viewModelScope.launch {
                when (section) {
                    HomeSection.MadeForYou, HomeSection.NewForYou, HomeSection.Shortcuts -> {
                        mutableState.update { it.copy(mixes = SectionState.Loading) }
                        loadMixes(forceRefresh = false)
                    }

                    HomeSection.Trending -> {
                        mutableState.update { it.copy(trending = SectionState.Loading) }
                        loadTrending()
                    }

                    HomeSection.FreshReleases -> {
                        mutableState.update { it.copy(fresh = SectionState.Loading) }
                        loadFresh()
                    }

                    HomeSection.TopCharts -> {
                        mutableState.update { it.copy(charts = SectionState.Loading) }
                        loadCharts(forceRefresh = true)
                    }

                    HomeSection.RecentlyPlayed -> {
                        Unit
                    }
                }
            }
        }

        fun playTrending(index: Int) {
            player.play(mutableState.value.trending.items, index, PlaybackContext(PlaybackContext.TYPE_TRENDING, TRENDING_KEY, null))
        }

        fun playFresh(index: Int) {
            player.play(mutableState.value.fresh.items, index, PlaybackContext(PlaybackContext.TYPE_NEW_RELEASES, RELEASES_KEY, null))
        }

        fun playNewForYou(index: Int) {
            mutableState.value.newForYouMix?.let { playMix(it, index) }
        }

        fun playMix(
            mix: Mix,
            index: Int = 0,
        ) {
            player.play(mix.tracks, index, PlaybackContext(PlaybackContext.TYPE_MIX, mix.id, mix.englishTitle))
        }

        private suspend fun loadMixes(forceRefresh: Boolean) {
            catching { buildMixes(forceRefresh) }
                .onSuccess { built ->
                    mixes.value = built
                    mutableState.update { it.copy(mixes = SectionState.Ready(built)) }
                }.onFailure {
                    if (mixes.value == null) mixes.value = emptyList()
                    mutableState.update { state ->
                        state.copy(mixes = if (state.mixes.items.isEmpty()) SectionState.Failed else state.mixes)
                    }
                }
        }

        private suspend fun loadTrending() {
            val result = catalog.trending()
            mutableState.update { it.copy(trending = result.toSection(it.trending, TRENDING_LIMIT)) }
        }

        fun playShelf(
            shelf: HomeShelf,
            index: Int,
        ) {
            val tracks = shelf.tracks
            val track = (shelf.items.getOrNull(index) as? ShelfItem.TrackItem)?.track ?: return
            player.play(
                tracks,
                tracks.indexOf(track).coerceAtLeast(0),
                PlaybackContext(PlaybackContext.TYPE_TRENDING, shelf.id, shelf.title),
            )
        }

        private suspend fun loadCharts(forceRefresh: Boolean) {
            val result = catching { charts.charts(forceRefresh) }
            mutableState.update { state ->
                val list = result.getOrNull()
                state.copy(
                    charts =
                        when {
                            !list.isNullOrEmpty() -> SectionState.Ready(list)
                            state.charts.items.isNotEmpty() -> state.charts
                            result.isFailure && !state.offline -> SectionState.Failed
                            else -> SectionState.Ready(emptyList())
                        },
                )
            }
        }

        private suspend fun loadShelves() {
            val result = catalog.homeShelves()
            if (result.items.isEmpty()) return
            val shelves =
                result.items
                    .filter { it.items.size >= MIN_SHELF_ITEMS }
                    .distinctBy { it.title.lowercase() }
                    .take(MAX_SHELVES)
            mutableState.update { it.copy(sourceShelves = shelves) }
        }

        private suspend fun loadFresh() {
            val chosen = genres.byIds(preferences.current().selectedGenres)
            val result = catalog.newReleases(chosen)
            mutableState.update { it.copy(fresh = result.toSection(it.fresh, FRESH_LIMIT)) }
        }

        private fun reloadMissing() {
            val current = mutableState.value
            if (current.trending.items.isEmpty()) viewModelScope.launch { loadTrending() }
            if (current.fresh.items.isEmpty()) viewModelScope.launch { loadFresh() }
            if (current.mixes.items.isEmpty()) viewModelScope.launch { loadMixes(forceRefresh = false) }
            if (current.charts.items.isEmpty()) viewModelScope.launch { loadCharts(forceRefresh = false) }
            if (current.sourceShelves.isEmpty()) viewModelScope.launch { loadShelves() }
        }

        private suspend fun resolveShortcuts(
            contexts: List<RecentContext>,
            mixList: List<Mix>?,
        ) {
            val recent =
                coroutineScope {
                    contexts.map { context -> async { resolve(context, mixList) } }.awaitAll()
                }.filterNotNull().distinctBy { it.id }.take(SHORTCUT_COUNT)
            if (recent.size < SHORTCUT_COUNT && mixList == null) {
                if (recent.isNotEmpty()) mutableState.update { it.copy(shortcuts = SectionState.Ready(recent)) }
                return
            }
            val fill = mixList.orEmpty().map(::mixShortcut).filter { mix -> recent.none { it.id == mix.id } }
            mutableState.update { it.copy(shortcuts = SectionState.Ready((recent + fill).take(SHORTCUT_COUNT))) }
        }

        private suspend fun resolve(
            context: RecentContext,
            mixList: List<Mix>?,
        ): Shortcut? =
            when (context.type) {
                PlaybackContext.TYPE_MIX -> mixList?.firstOrNull { it.id == context.key }?.let(::mixShortcut)
                PlaybackContext.TYPE_LIKED -> Shortcut(LIKED_ID, "", ShortcutKind.Liked, ContentTarget.Liked)
                else -> cachedShortcut(context)
            }

        private suspend fun cachedShortcut(context: RecentContext): Shortcut? {
            val cacheKey = "${context.type}|${context.key}"
            return resolvedShortcuts[cacheKey]
                ?: catching { fetchShortcut(context) }.getOrNull()?.also { resolvedShortcuts[cacheKey] = it }
        }

        private suspend fun fetchShortcut(context: RecentContext): Shortcut? =
            when (context.type) {
                PlaybackContext.TYPE_PLAYLIST -> {
                    val playlist =
                        if (ContentKey.sourceOf(context.key) == SourceId.LOCAL) {
                            library.playlist(ContentKey.rawIdOf(context.key)).first()
                        } else {
                            catalog.playlist(context.key)
                        }
                    playlist?.let { Shortcut(it.key, it.title, ShortcutKind.Artwork, ContentTarget.Playlist(it.key), it.artwork.thumbnail) }
                }

                PlaybackContext.TYPE_ALBUM -> {
                    catalog
                        .album(
                            context.key,
                        )?.let { Shortcut(it.key, it.title, ShortcutKind.Artwork, ContentTarget.Album(it.key), it.artwork.thumbnail) }
                }

                PlaybackContext.TYPE_ARTIST -> {
                    catalog
                        .artist(
                            context.key,
                        )?.let { Shortcut(it.key, it.name, ShortcutKind.Artwork, ContentTarget.Artist(it.key), it.avatar.thumbnail) }
                }

                else -> {
                    null
                }
            }

        private fun mixShortcut(mix: Mix): Shortcut =
            Shortcut(mix.playlistKey, mix.englishTitle, ShortcutKind.Mix, ContentTarget.Playlist(mix.playlistKey), mix = mix)

        private suspend fun resolveArtists(played: List<PlayedTrack>) {
            val tracks: List<Track> =
                played
                    .map { it.track }
                    .filter { it.artist.name.isNotBlank() }
                    .distinctBy { it.artist.key }
                    .take(RECENT_ARTISTS)
            publishArtists(tracks)
            if (!connectivity.isOnline.value) return
            val missing = tracks.filter { it.artist.key !in artistAvatars }
            if (missing.isEmpty()) return
            coroutineScope {
                missing
                    .map { track ->
                        async { track.artist.key to catching { catalog.artist(track.artist.key) }.getOrNull()?.avatar?.thumbnail }
                    }.awaitAll()
            }.forEach { (key, avatar) -> artistAvatars[key] = avatar }
            publishArtists(tracks)
        }

        private fun publishArtists(tracks: List<Track>) {
            val artists = tracks.map { RecentArtist(it.artist.key, it.artist.name, artistAvatars[it.artist.key] ?: it.artwork.thumbnail) }
            mutableState.update { it.copy(recentArtists = SectionState.Ready(artists)) }
        }

        private fun greetingNow(): Greeting = Greeting.at(LocalTime.now(clock))

        companion object {
            const val SHORTCUT_COUNT = 6
            const val TRENDING_LIMIT = 20
            const val FRESH_LIMIT = 12
            const val RECENT_ARTISTS = 10
            const val MAX_SHELVES = 8
            private const val MIN_SHELF_ITEMS = 3
            private const val SHORTCUT_SCAN = 12
            private const val RECENT_SCAN = 50
            private const val LIKED_ID = "liked"
            private const val TRENDING_KEY = "trending"
            private const val RELEASES_KEY = "new-releases"
        }
    }
