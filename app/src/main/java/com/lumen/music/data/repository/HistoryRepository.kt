package com.lumen.music.data.repository

import com.lumen.music.data.local.db.PlayEventDao
import com.lumen.music.data.local.db.PlayEventEntity
import com.lumen.music.data.local.db.TrackDao
import com.lumen.music.data.local.db.toDomain
import com.lumen.music.data.local.db.toEntity
import com.lumen.music.domain.model.ArtistPlayStat
import com.lumen.music.domain.model.GenrePlayStat
import com.lumen.music.domain.model.PlayedTrack
import com.lumen.music.domain.model.RecentContext
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.model.TrackPlayStat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Instant

data class PlayContext(
    val type: String,
    val key: String,
)

class HistoryRepository(
    private val trackDao: TrackDao,
    private val playEventDao: PlayEventDao,
    private val clock: Clock,
) {
    suspend fun recordPlay(
        track: Track,
        startedAt: Long,
        listenedMs: Long,
        completed: Boolean,
        context: PlayContext? = null,
    ): Long {
        trackDao.upsert(listOf(track.toEntity(clock.millis())))
        return playEventDao.insert(
            PlayEventEntity(
                trackKey = track.key.value,
                startedAt = startedAt,
                listenedMs = listenedMs.coerceAtLeast(0),
                completed = completed,
                contextType = context?.type,
                contextKey = context?.key,
            ),
        )
    }

    fun recentlyPlayed(limit: Int = DEFAULT_LIMIT): Flow<List<PlayedTrack>> =
        playEventDao.observeRecentTracks(limit).map { rows -> rows.map { PlayedTrack(it.track.toDomain(), it.lastPlayedAt) } }

    fun recentContexts(limit: Int = RECENT_CONTEXT_LIMIT): Flow<List<RecentContext>> =
        playEventDao.observeRecentContexts(limit).map { rows -> rows.map { RecentContext(it.contextType, it.contextKey, it.lastPlayedAt) } }

    suspend fun topTracks(
        since: Instant,
        limit: Int = DEFAULT_LIMIT,
    ): List<TrackPlayStat> =
        playEventDao.topTracks(since.toEpochMilli(), limit).map {
            TrackPlayStat(it.track.toDomain(), it.plays, it.listenedMs)
        }

    suspend fun topArtists(
        since: Instant,
        limit: Int = DEFAULT_LIMIT,
    ): List<ArtistPlayStat> =
        playEventDao.topArtists(since.toEpochMilli(), limit).map { ArtistPlayStat(it.artistKey, it.artistName, it.plays, it.listenedMs) }

    suspend fun topGenres(
        since: Instant,
        limit: Int = DEFAULT_LIMIT,
    ): List<GenrePlayStat> = playEventDao.topGenres(since.toEpochMilli(), limit).map { GenrePlayStat(it.genre, it.plays) }

    suspend fun throwback(
        playedBefore: Instant,
        notPlayedSince: Instant,
        limit: Int = DEFAULT_LIMIT,
    ): List<Track> =
        playEventDao.throwbackTracks(playedBefore.toEpochMilli(), notPlayedSince.toEpochMilli(), limit).map { it.track.toDomain() }

    fun totalListenedMs(since: Instant): Flow<Long> = playEventDao.observeTotalListenedMs(since.toEpochMilli())

    suspend fun clear() = playEventDao.clear()

    companion object {
        const val DEFAULT_LIMIT = 30
        const val RECENT_CONTEXT_LIMIT = 6
    }
}
