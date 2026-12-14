package com.lumen.music.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadDao {
    @Upsert
    suspend fun upsertMeta(entities: List<DownloadMetaEntity>)

    @Query("SELECT * FROM download_meta")
    suspend fun allMeta(): List<DownloadMetaEntity>

    @Query("SELECT * FROM download_meta WHERE trackKey = :key")
    suspend fun meta(key: String): DownloadMetaEntity?

    @Query("UPDATE download_meta SET pinned = 0 WHERE trackKey = :key")
    suspend fun unpin(key: String)

    @Query("DELETE FROM download_meta WHERE trackKey = :key")
    suspend fun deleteMeta(key: String)

    @Query("SELECT pinned FROM download_meta WHERE trackKey = :key")
    fun observePinned(key: String): Flow<Boolean?>

    @Query(
        """
        SELECT t.* FROM tracks t INNER JOIN download_meta d ON d.trackKey = t.trackKey
        WHERE d.pinned = 1 ORDER BY d.requestedAt DESC, t.title COLLATE NOCASE
        """,
    )
    fun observePinnedTracks(): Flow<List<TrackEntity>>

    @Query(
        """
        SELECT trackKey FROM download_meta
        WHERE pinned = 0 AND trackKey NOT IN (SELECT trackKey FROM download_collection_tracks)
        """,
    )
    suspend fun orphans(): List<String>

    @Query("SELECT * FROM download_collections ORDER BY requestedAt DESC")
    fun observeCollections(): Flow<List<DownloadCollectionEntity>>

    @Query("SELECT * FROM download_collections WHERE `key` = :key")
    suspend fun collection(key: String): DownloadCollectionEntity?

    @Query("SELECT * FROM download_collection_tracks ORDER BY collectionKey, position")
    fun observeMembers(): Flow<List<DownloadCollectionTrackEntity>>

    @Query("SELECT trackKey FROM download_collection_tracks WHERE collectionKey = :key ORDER BY position")
    fun observeMemberKeys(key: String): Flow<List<String>>

    @Query("SELECT trackKey FROM download_collection_tracks WHERE collectionKey = :key ORDER BY position")
    suspend fun memberKeys(key: String): List<String>

    @Query(
        """
        SELECT t.* FROM download_collection_tracks m INNER JOIN tracks t ON t.trackKey = m.trackKey
        WHERE m.collectionKey = :key ORDER BY m.position
        """,
    )
    suspend fun collectionTracks(key: String): List<TrackEntity>

    @Upsert
    suspend fun upsertCollection(entity: DownloadCollectionEntity)

    @Query("DELETE FROM download_collection_tracks WHERE collectionKey = :key")
    suspend fun clearMembers(key: String)

    @Insert
    suspend fun insertMembers(members: List<DownloadCollectionTrackEntity>)

    @Query("DELETE FROM download_collections WHERE `key` = :key")
    suspend fun deleteCollection(key: String)

    @Transaction
    suspend fun saveCollection(
        entity: DownloadCollectionEntity,
        trackKeys: List<String>,
    ) {
        upsertCollection(entity)
        clearMembers(entity.key)
        insertMembers(trackKeys.mapIndexed { index, key -> DownloadCollectionTrackEntity(entity.key, key, index) })
    }

    @Transaction
    suspend fun takeOrphans(): List<String> = orphans().onEach { deleteMeta(it) }
}
