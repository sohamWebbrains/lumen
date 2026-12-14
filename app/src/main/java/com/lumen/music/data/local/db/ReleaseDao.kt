package com.lumen.music.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert

@Dao
interface ReleaseDao {
    @Query("SELECT ownerKey FROM release_watches")
    suspend fun owners(): List<String>

    @Query("SELECT itemKey FROM known_releases WHERE ownerKey = :ownerKey")
    suspend fun knownItems(ownerKey: String): List<String>

    @Query("DELETE FROM release_watches WHERE ownerKey = :ownerKey")
    suspend fun forget(ownerKey: String)

    @Upsert
    suspend fun upsert(watch: ReleaseWatchEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertKnown(items: List<KnownReleaseEntity>)

    @Insert
    suspend fun insertUpdates(updates: List<NotificationEntity>)

    @Transaction
    suspend fun record(
        watch: ReleaseWatchEntity,
        itemKeys: List<String>,
        updates: List<NotificationEntity>,
    ) {
        upsert(watch)
        insertKnown(itemKeys.map { KnownReleaseEntity(watch.ownerKey, it) })
        insertUpdates(updates)
    }

    @Query("DELETE FROM notifications WHERE id NOT IN (SELECT id FROM notifications ORDER BY createdAt DESC, id DESC LIMIT :keep)")
    suspend fun trimUpdates(keep: Int)
}
