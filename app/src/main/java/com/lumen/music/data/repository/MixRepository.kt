package com.lumen.music.data.repository

import com.lumen.music.data.local.db.MixCacheDao
import com.lumen.music.data.local.db.MixCacheEntity
import com.lumen.music.data.local.db.TrackDao
import com.lumen.music.data.local.db.toDomain
import com.lumen.music.data.local.db.toEntity
import com.lumen.music.data.network.LumenJson
import com.lumen.music.domain.model.Track
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import java.time.Clock
import java.time.LocalDate

class MixRepository(
    private val mixCacheDao: MixCacheDao,
    private val trackDao: TrackDao,
    private val clock: Clock,
) {
    private val keysSerializer = ListSerializer(String.serializer())

    fun today(): LocalDate = LocalDate.now(clock)

    suspend fun cached(
        mixId: String,
        date: LocalDate = today(),
    ): List<Track>? {
        val entity = mixCacheDao.get(mixId, date.toString()) ?: return null
        val keys = LumenJson.decodeFromString(keysSerializer, entity.trackKeysJson)
        val byKey = trackDao.getMany(keys).associateBy { it.key }
        return keys.mapNotNull { byKey[it]?.toDomain() }
    }

    suspend fun cachedMixIds(date: LocalDate = today()): List<String> = mixCacheDao.forDate(date.toString()).map { it.mixId }

    suspend fun cachedGenres(date: LocalDate = today()): Map<String, List<String>> =
        mixCacheDao.forDate(date.toString()).associate { entity ->
            entity.mixId to entity.genreIds.split(GENRE_SEPARATOR).filter { it.isNotBlank() }
        }

    suspend fun save(
        mixes: Map<String, List<Track>>,
        date: LocalDate = today(),
        genres: Map<String, List<String>> = emptyMap(),
    ) {
        val now = clock.millis()
        trackDao.upsert(
            mixes.values
                .flatten()
                .distinctBy { it.key }
                .map { it.toEntity(now) },
        )
        mixCacheDao.upsert(
            mixes.map { (mixId, tracks) ->
                MixCacheEntity(
                    mixId = mixId,
                    date = date.toString(),
                    trackKeysJson = LumenJson.encodeToString(keysSerializer, tracks.map { it.key.value }),
                    createdAt = now,
                    genreIds = genres[mixId].orEmpty().joinToString(GENRE_SEPARATOR),
                )
            },
        )
        mixCacheDao.deleteBefore(date.toString())
    }

    private companion object {
        const val GENRE_SEPARATOR = ","
    }
}
