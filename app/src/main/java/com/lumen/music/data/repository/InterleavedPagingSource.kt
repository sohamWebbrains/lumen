package com.lumen.music.data.repository

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.lumen.music.data.network.OfflineException
import com.lumen.music.data.source.MusicSource
import com.lumen.music.domain.model.SourceId
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

data class InterleavedKey(
    val page: Int,
    val exhausted: Set<SourceId> = emptySet(),
)

class InterleavedPagingSource<T : Any>(
    private val sources: List<MusicSource>,
    private val isOnline: () -> Boolean,
    private val identity: (T) -> String,
    private val pageSize: Int = MusicSource.PAGE_SIZE,
    private val fetch: suspend MusicSource.(page: Int) -> List<T>,
) : PagingSource<InterleavedKey, T>() {
    override suspend fun load(params: LoadParams<InterleavedKey>): LoadResult<InterleavedKey, T> {
        val key = params.key ?: InterleavedKey(page = 0)
        val live = sources.filter { it.id !in key.exhausted }
        return when {
            !isOnline() -> LoadResult.Error(OfflineException())
            live.isEmpty() -> LoadResult.Page(emptyList(), prevKey = null, nextKey = null)
            else -> loadFrom(live, key)
        }
    }

    private suspend fun loadFrom(
        live: List<MusicSource>,
        key: InterleavedKey,
    ): LoadResult<InterleavedKey, T> {
        val outcomes =
            coroutineScope {
                live.map { source -> async { source.id to catching { source.fetch(key.page) } } }.awaitAll()
            }
        val successes = outcomes.filter { it.second.isSuccess }
        if (successes.isEmpty()) {
            return LoadResult.Error(outcomes.first().second.exceptionOrNull() ?: IllegalStateException("No source answered"))
        }
        val lists = successes.map { it.second.getOrThrow() }
        val items = interleave(lists).distinctBy(identity)
        val nowExhausted =
            outcomes
                .filter { (_, result) -> result.isFailure || result.getOrThrow().size < pageSize }
                .map { it.first }
        val exhausted = key.exhausted + nowExhausted
        val nextKey = if (sources.all { it.id in exhausted }) null else InterleavedKey(key.page + 1, exhausted)
        return LoadResult.Page(data = items, prevKey = null, nextKey = nextKey)
    }

    override fun getRefreshKey(state: PagingState<InterleavedKey, T>): InterleavedKey? = null

    companion object {
        fun <T> interleave(lists: List<List<T>>): List<T> {
            val longest = lists.maxOfOrNull { it.size } ?: 0
            val out = ArrayList<T>(lists.sumOf { it.size })
            for (index in 0 until longest) {
                lists.forEach { list -> list.getOrNull(index)?.let(out::add) }
            }
            return out
        }
    }
}
