package com.lumen.music.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ScrobbleDao {
    @Insert
    suspend fun insert(entity: ScrobbleQueueEntity): Long

    @Query("SELECT * FROM scrobble_queue ORDER BY startedAt ASC LIMIT :limit")
    suspend fun pending(limit: Int): List<ScrobbleQueueEntity>

    @Query("DELETE FROM scrobble_queue WHERE id IN (:ids)")
    suspend fun delete(ids: List<Long>)

    @Query("SELECT COUNT(*) FROM scrobble_queue")
    fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM scrobble_queue")
    suspend fun count(): Int
}

@Dao
interface TrackAliasDao {
    @Query("SELECT * FROM track_aliases WHERE originalKey = :originalKey")
    suspend fun get(originalKey: String): TrackAliasEntity?

    @Query("SELECT * FROM track_aliases WHERE originalKey = :originalKey")
    fun observe(originalKey: String): Flow<TrackAliasEntity?>

    @Upsert
    suspend fun upsert(entity: TrackAliasEntity)

    @Query("DELETE FROM track_aliases WHERE originalKey = :originalKey")
    suspend fun delete(originalKey: String)
}

@Dao
interface LyricsOverrideDao {
    @Query("SELECT * FROM lyrics_overrides WHERE trackKey = :trackKey")
    suspend fun get(trackKey: String): LyricsOverrideEntity?

    @Query("SELECT * FROM lyrics_overrides WHERE trackKey = :trackKey")
    fun observe(trackKey: String): Flow<LyricsOverrideEntity?>

    @Upsert
    suspend fun upsert(entity: LyricsOverrideEntity)
}

@Dao
interface ChartCacheDao {
    @Query("SELECT * FROM chart_cache WHERE source = :source AND region = :region AND date = :date ORDER BY position")
    suspend fun charts(
        source: String,
        region: String,
        date: String,
    ): List<ChartCacheEntity>

    @Query("SELECT * FROM chart_cache WHERE source = :source AND region = :region ORDER BY position")
    suspend fun latest(
        source: String,
        region: String,
    ): List<ChartCacheEntity>

    @Query("DELETE FROM chart_cache WHERE source = :source AND region = :region")
    suspend fun clear(
        source: String,
        region: String,
    )

    @Upsert
    suspend fun upsert(rows: List<ChartCacheEntity>)

    @Transaction
    suspend fun replace(
        source: String,
        region: String,
        rows: List<ChartCacheEntity>,
    ) {
        clear(source, region)
        upsert(rows)
    }
}

@Dao
interface ImportJobDao {
    @Upsert
    suspend fun upsert(entity: ImportJobEntity)

    @Query("SELECT * FROM import_jobs WHERE id = :id")
    suspend fun get(id: String): ImportJobEntity?

    @Query("SELECT * FROM import_jobs WHERE id = :id")
    fun observe(id: String): Flow<ImportJobEntity?>

    @Query("UPDATE import_jobs SET processed = :processed, matched = :matched, total = :total WHERE id = :id")
    suspend fun progress(
        id: String,
        processed: Int,
        matched: Int,
        total: Int,
    )
}
