package com.lumen.music.data.repository

import com.lumen.music.data.local.db.PlayEventDao
import com.lumen.music.data.local.db.TrackDao
import com.lumen.music.data.local.db.toDomain
import com.lumen.music.domain.model.StatPlay
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.stats.StatsWindow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PlayStatsRepository(
    private val trackDao: TrackDao,
    private val playEventDao: PlayEventDao,
) {
    fun listenedMs(window: StatsWindow): Flow<Long> = playEventDao.observeListenedMs(window.from, window.until)

    fun firstPlayedAt(): Flow<Long?> = playEventDao.observeFirstPlayedAt()

    fun plays(window: StatsWindow): Flow<List<StatPlay>> =
        playEventDao.observePlays(window.from, window.until).map { rows ->
            rows.map { StatPlay(it.trackKey, it.title, it.artistKey, it.artistName, it.genre, it.startedAt, it.listenedMs) }
        }

    suspend fun tracks(keys: List<String>): Map<String, Track> =
        if (keys.isEmpty()) emptyMap() else trackDao.getMany(keys).associate { it.key to it.toDomain() }
}
