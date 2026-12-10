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
import com.lumen.music.domain.model.Track
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock

enum class SearchTab {
    Songs,
    Artists,
    Albums,
    Playlists,
}

class SearchRepository(
    private val registry: MusicSourceRegistry,
    private val historyDao: SearchHistoryDao,
    private val connectivity: ConnectivityObserver,
    private val clock: Clock,
) {
    fun songs(query: String): Flow<PagingData<Track>> = pager(query, { it.key.value }) { page -> search(query, page) }

    fun artists(query: String): Flow<PagingData<Artist>> = pager(query, { it.key }) { page -> searchArtists(query, page) }

    fun albums(query: String): Flow<PagingData<Album>> = pager(query, { it.key }) { page -> searchAlbums(query, page) }

    fun playlists(query: String): Flow<PagingData<Playlist>> = pager(query, { it.key }) { page -> searchPlaylists(query, page) }

    fun <T : Any> pagingSource(
        identity: (T) -> String,
        fetch: suspend MusicSource.(page: Int) -> List<T>,
    ): InterleavedPagingSource<T> =
        InterleavedPagingSource(
            sources = registry.active(),
            isOnline = { connectivity.isOnline.value },
            identity = identity,
            fetch = fetch,
        )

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
        const val HISTORY_LIMIT = 10
        const val HISTORY_KEEP = 50
    }
}

private class EmptyPagingSource<T : Any> : androidx.paging.PagingSource<InterleavedKey, T>() {
    override suspend fun load(params: LoadParams<InterleavedKey>): LoadResult<InterleavedKey, T> =
        LoadResult.Page(emptyList(), prevKey = null, nextKey = null)

    override fun getRefreshKey(state: androidx.paging.PagingState<InterleavedKey, T>): InterleavedKey? = null
}
