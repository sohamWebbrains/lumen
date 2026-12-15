package com.lumen.music.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.lumen.music.data.local.db.SearchHistoryDao
import com.lumen.music.data.local.db.SearchHistoryEntity
import com.lumen.music.data.network.ConnectivityObserver
import com.lumen.music.data.source.MusicSource
import com.lumen.music.data.source.MusicSourceRegistry
import com.lumen.music.domain.model.Album
import com.lumen.music.domain.model.Artist
import com.lumen.music.domain.model.Playlist
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.search.SearchRanking
import com.lumen.music.domain.search.TopSearchResults
import com.lumen.music.domain.text.TextNormalizer
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock

enum class SearchTab {
    Top,
    Songs,
    Artists,
    Albums,
    Playlists,
}

data class LiveSuggestions(
    val history: List<String> = emptyList(),
    val remote: List<String> = emptyList(),
) {
    val isEmpty: Boolean get() = history.isEmpty() && remote.isEmpty()
}

@Suppress("TooManyFunctions")
class SearchRepository(
    private val registry: MusicSourceRegistry,
    private val historyDao: SearchHistoryDao,
    private val connectivity: ConnectivityObserver,
    private val clock: Clock,
    private val scope: () -> SourceId? = { null },
) {
    private fun searchSources(): List<MusicSource> {
        val active = registry.active()
        val only = scope() ?: return active
        return active.filter { it.id == only }.ifEmpty { active }
    }

    fun songs(query: String): Flow<PagingData<Track>> = pager(query, { it.key.value }) { page -> search(query, page) }

    fun artists(query: String): Flow<PagingData<Artist>> = pager(query, { it.key }) { page -> searchArtists(query, page) }

    fun albums(query: String): Flow<PagingData<Album>> = pager(query, { it.key }) { page -> searchAlbums(query, page) }

    fun playlists(query: String): Flow<PagingData<Playlist>> = pager(query, { it.key }) { page -> searchPlaylists(query, page) }

    fun <T : Any> pagingSource(
        identity: (T) -> String,
        fetch: suspend MusicSource.(page: Int) -> List<T>,
    ): InterleavedPagingSource<T> =
        InterleavedPagingSource(
            sources = searchSources(),
            isOnline = { connectivity.isOnline.value },
            identity = identity,
            fetch = fetch,
        )

    suspend fun top(query: String): TopSearchResults = topAsItArrives(query).last()

    fun topAsItArrives(query: String): Flow<TopSearchResults> =
        channelFlow {
            val trimmed = query.trim()
            val sources = searchSources()
            when {
                trimmed.isEmpty() -> send(TopSearchResults(trimmed))
                !connectivity.isOnline.value -> send(TopSearchResults(trimmed, offline = true))
                sources.isEmpty() -> send(ranked(trimmed, emptyList(), sourceCount = 0))
                else -> sendFirstAndFinal(trimmed, sources)
            }
        }

    private suspend fun ProducerScope<TopSearchResults>.sendFirstAndFinal(
        query: String,
        sources: List<MusicSource>,
    ) {
        val answers = arrayOfNulls<Pair<SourceId, SourcePages>>(sources.size)
        val lock = Mutex()
        var sentFirst = false
        sources.forEachIndexed { index, source ->
            launch {
                val answer = source.id to source.firstPages(query)
                lock.withLock {
                    answers[index] = answer
                    val arrived = answers.filterNotNull()
                    val complete = arrived.size == sources.size
                    if (complete || !sentFirst) {
                        val results = ranked(query, arrived, sources.size)
                        if (complete || !results.isEmpty) {
                            sentFirst = true
                            send(results)
                        }
                    }
                }
            }
        }
    }

    private fun ranked(
        trimmed: String,
        outcomes: List<Pair<SourceId, SourcePages>>,
        sourceCount: Int,
    ): TopSearchResults {
        val answered = outcomes.filter { (_, pages) -> !pages.allFailed }.map { it.second }
        val failed = outcomes.filter { (_, pages) -> pages.anyFailed }.map { it.first }.toSet()
        val ranked =
            SearchRanking.results(
                query = trimmed,
                tracks = CatalogRepository.dedupTracks(InterleavedPagingSource.interleave(answered.map { it.tracks })),
                artists = InterleavedPagingSource.interleave(answered.map { it.artists }).distinctBy { TextNormalizer.normalize(it.name) },
                albums = InterleavedPagingSource.interleave(answered.map { it.albums }).distinctBy { it.key },
                playlists = InterleavedPagingSource.interleave(answered.map { it.playlists }).distinctBy { it.key },
            )
        return ranked.copy(failedSources = failed, allFailed = answered.isEmpty() && sourceCount > 0)
    }

    suspend fun suggestions(
        query: String,
        history: List<String>,
    ): LiveSuggestions {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return LiveSuggestions()
        val needle = TextNormalizer.normalize(trimmed)
        val past =
            history
                .filter { TextNormalizer.normalize(it).let { past -> past != needle && past.contains(needle) } }
                .take(HISTORY_SUGGESTIONS)
        if (!connectivity.isOnline.value) return LiveSuggestions(past)
        val lists =
            coroutineScope {
                searchSources()
                    .map { source ->
                        async { catching { source.searchSuggestions(trimmed) }.getOrDefault(emptyList()) }
                    }.awaitAll()
            }
        val seen = (past + trimmed).map(TextNormalizer::normalize).toMutableSet()
        val remote =
            InterleavedPagingSource
                .interleave(lists)
                .filter { it.isNotBlank() && seen.add(TextNormalizer.normalize(it)) }
                .take(REMOTE_SUGGESTIONS)
        return LiveSuggestions(past, remote)
    }

    fun recentQueries(limit: Int = HISTORY_LIMIT): Flow<List<String>> =
        historyDao.observeRecent(limit).map { rows -> rows.map { it.query } }

    suspend fun saveQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        historyDao.upsert(SearchHistoryEntity(trimmed, clock.millis()))
        historyDao.trim(HISTORY_KEEP)
    }

    suspend fun removeQuery(query: String) = historyDao.delete(query)

    suspend fun clearHistory() = historyDao.clear()

    private fun <T : Any> pager(
        query: String,
        identity: (T) -> String,
        fetch: suspend MusicSource.(page: Int) -> List<T>,
    ): Flow<PagingData<T>> {
        val trimmed = query.trim()
        return Pager(
            config = PagingConfig(pageSize = MusicSource.PAGE_SIZE, enablePlaceholders = false, initialLoadSize = MusicSource.PAGE_SIZE),
            pagingSourceFactory = {
                if (trimmed.isEmpty()) EmptyPagingSource() else pagingSource(identity, fetch)
            },
        ).flow
    }

    companion object {
        const val HISTORY_SUGGESTIONS = 3
        const val REMOTE_SUGGESTIONS = 6
        const val HISTORY_LIMIT = 8
        const val MIN_QUERY = 2
        const val HISTORY_KEEP = 50
    }
}

private class EmptyPagingSource<T : Any> : androidx.paging.PagingSource<InterleavedKey, T>() {
    override suspend fun load(params: LoadParams<InterleavedKey>): LoadResult<InterleavedKey, T> =
        LoadResult.Page(emptyList(), prevKey = null, nextKey = null)

    override fun getRefreshKey(state: androidx.paging.PagingState<InterleavedKey, T>): InterleavedKey? = null
}

private suspend fun MusicSource.firstPages(query: String): SourcePages =
    coroutineScope {
        val tracks = async { catching { search(query, 0) } }
        val artists = async { catching { searchArtists(query, 0) } }
        val albums = async { catching { searchAlbums(query, 0) } }
        val playlists = async { catching { searchPlaylists(query, 0) } }
        SourcePages(tracks.await(), artists.await(), albums.await(), playlists.await())
    }

private class SourcePages(
    trackResult: Result<List<Track>>,
    artistResult: Result<List<Artist>>,
    albumResult: Result<List<Album>>,
    playlistResult: Result<List<Playlist>>,
) {
    private val results = listOf(trackResult, artistResult, albumResult, playlistResult)
    val tracks: List<Track> = trackResult.getOrDefault(emptyList())
    val artists: List<Artist> = artistResult.getOrDefault(emptyList())
    val albums: List<Album> = albumResult.getOrDefault(emptyList())
    val playlists: List<Playlist> = playlistResult.getOrDefault(emptyList())
    val allFailed: Boolean get() = results.all { it.isFailure }
    val anyFailed: Boolean get() = results.any { it.isFailure }
}
