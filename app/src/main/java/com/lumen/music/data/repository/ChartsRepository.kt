package com.lumen.music.data.repository

import com.lumen.music.data.local.db.ChartCacheDao
import com.lumen.music.data.local.db.ChartCacheEntity
import com.lumen.music.domain.model.Artwork
import com.lumen.music.domain.model.ContentKey
import com.lumen.music.domain.model.Playlist
import com.lumen.music.domain.model.SourceId
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.time.Clock
import java.time.LocalDate

class ChartsRepository(
    private val catalog: CatalogRepository,
    private val dao: ChartCacheDao,
    private val clock: Clock,
    private val region: () -> String,
) {
    suspend fun charts(forceRefresh: Boolean = false): List<Playlist> {
        val sources = catalog.enabledSources().filter { it in ChartSources }
        val today = LocalDate.now(clock).toString()
        val place = region()
        val perSource =
            coroutineScope {
                sources.map { source -> async { chartsFor(source, place, today, forceRefresh) } }.awaitAll()
            }
        return interleave(perSource).take(LIMIT)
    }

    private suspend fun chartsFor(
        source: SourceId,
        region: String,
        today: String,
        forceRefresh: Boolean,
    ): List<Playlist> {
        if (!forceRefresh) {
            val cached = dao.charts(source.name, region, today)
            if (cached.isNotEmpty()) return cached.map(::toPlaylist)
        }
        val fetched = catching { catalog.charts(source, region) }.getOrNull()
        if (fetched.isNullOrEmpty()) return dao.latest(source.name, region).map(::toPlaylist)
        val rows =
            fetched.mapIndexed { index, playlist ->
                ChartCacheEntity(
                    chartId = playlist.key,
                    source = source.name,
                    region = region,
                    date = today,
                    position = index,
                    title = playlist.title,
                    artworkUrl = playlist.artwork.best,
                    trackKeysJson = "[]",
                )
            }
        dao.replace(source.name, region, rows)
        return fetched
    }

    private fun toPlaylist(row: ChartCacheEntity): Playlist =
        Playlist(
            key = row.chartId,
            source = ContentKey.sourceOf(row.chartId) ?: SourceId.fromName(row.source) ?: SourceId.LOCAL,
            title = row.title,
            owner = null,
            artwork = row.artworkUrl?.let { Artwork(it, it, it) } ?: Artwork.None,
            description = null,
            tracks = emptyList(),
            trackCount = 0,
        )

    companion object {
        val ChartSources = listOf(SourceId.YTMUSIC, SourceId.SAAVN)
        private const val LIMIT = 16

        fun <T> interleave(lists: List<List<T>>): List<T> {
            val out = ArrayList<T>()
            val longest = lists.maxOfOrNull { it.size } ?: 0
            for (index in 0 until longest) lists.forEach { list -> list.getOrNull(index)?.let(out::add) }
            return out
        }
    }
}
