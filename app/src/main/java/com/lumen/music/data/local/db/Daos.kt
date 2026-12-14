package com.lumen.music.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao {
    @Upsert
    suspend fun upsert(tracks: List<TrackEntity>)

    @Query("SELECT * FROM tracks WHERE trackKey = :key")
    suspend fun get(key: String): TrackEntity?

    @Query("SELECT * FROM tracks WHERE trackKey IN (:keys)")
    suspend fun getMany(keys: List<String>): List<TrackEntity>

    @Query("SELECT * FROM tracks WHERE trackKey = :key")
    fun observe(key: String): Flow<TrackEntity?>

    @Query("SELECT * FROM tracks WHERE artistKey = :artistKey ORDER BY updatedAt DESC LIMIT :limit")
    suspend fun byArtist(
        artistKey: String,
        limit: Int,
    ): List<TrackEntity>
}

@Dao
interface LikeDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun like(entity: LikedTrackEntity)

    @Query("DELETE FROM liked_tracks WHERE trackKey = :key")
    suspend fun unlike(key: String)

    @Query("SELECT t.* FROM tracks t INNER JOIN liked_tracks l ON l.trackKey = t.trackKey ORDER BY l.likedAt DESC")
    fun observeLikedTracks(): Flow<List<TrackEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM liked_tracks WHERE trackKey = :key)")
    fun observeIsLiked(key: String): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM liked_tracks WHERE trackKey = :key)")
    suspend fun isLiked(key: String): Boolean

    @Query("SELECT trackKey FROM liked_tracks")
    fun observeLikedKeys(): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM liked_tracks")
    fun observeCount(): Flow<Int>
}

@Dao
interface PlaylistDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(playlist: PlaylistEntity)

    @Update
    suspend fun update(playlist: PlaylistEntity)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT * FROM playlists WHERE id = :id")
    suspend fun get(id: String): PlaylistEntity?

    @Query("SELECT * FROM playlists WHERE id = :id")
    fun observe(id: String): Flow<PlaylistEntity?>

    @Query(
        """
        SELECT p.*,
            (SELECT COUNT(*) FROM playlist_tracks pt WHERE pt.playlistId = p.id) AS trackCount,
            (SELECT t.artMedium FROM playlist_tracks pt INNER JOIN tracks t ON t.trackKey = pt.trackKey
                WHERE pt.playlistId = p.id ORDER BY pt.position LIMIT 1) AS firstTrackArt
        FROM playlists p
        ORDER BY p.pinned DESC, p.updatedAt DESC
        """,
    )
    fun observeSummaries(): Flow<List<PlaylistSummaryRow>>

    @Query(
        """
        SELECT t.* FROM playlist_tracks pt INNER JOIN tracks t ON t.trackKey = pt.trackKey
        WHERE pt.playlistId = :playlistId ORDER BY pt.position
        """,
    )
    fun observeTracks(playlistId: String): Flow<List<TrackEntity>>

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position")
    suspend fun entries(playlistId: String): List<PlaylistTrackEntity>

    @Insert
    suspend fun insertEntries(entries: List<PlaylistTrackEntity>)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun clearEntries(playlistId: String)

    @Query("UPDATE playlists SET updatedAt = :updatedAt WHERE id = :id")
    suspend fun touch(
        id: String,
        updatedAt: Long,
    )

    @Transaction
    suspend fun saveEdits(
        playlist: PlaylistEntity,
        trackKeys: List<String>,
    ) {
        val addedAt = entries(playlist.id).associate { it.trackKey to it.addedAt }
        update(playlist)
        clearEntries(playlist.id)
        insertEntries(
            trackKeys.distinct().mapIndexed { index, key ->
                PlaylistTrackEntity(playlist.id, key, index, addedAt[key] ?: playlist.updatedAt)
            },
        )
    }

    @Query("SELECT playlistId FROM playlist_tracks WHERE trackKey = :trackKey")
    fun observePlaylistsContaining(trackKey: String): Flow<List<String>>

    @Transaction
    suspend fun replaceEntries(
        playlistId: String,
        trackKeys: List<String>,
        addedAt: List<Long>,
        updatedAt: Long,
    ) {
        clearEntries(playlistId)
        insertEntries(trackKeys.mapIndexed { index, key -> PlaylistTrackEntity(playlistId, key, index, addedAt[index]) })
        touch(playlistId, updatedAt)
    }

    @Transaction
    suspend fun appendTracks(
        playlistId: String,
        trackKeys: List<String>,
        now: Long,
    ): Int {
        val existing = entries(playlistId)
        val present = existing.map { it.trackKey }.toSet()
        val toAdd = trackKeys.distinct().filterNot { it in present }
        if (toAdd.isEmpty()) return 0
        val start = (existing.maxOfOrNull { it.position } ?: -1) + 1
        insertEntries(toAdd.mapIndexed { index, key -> PlaylistTrackEntity(playlistId, key, start + index, now) })
        touch(playlistId, now)
        return toAdd.size
    }

    @Transaction
    suspend fun move(
        playlistId: String,
        from: Int,
        to: Int,
        now: Long,
    ) {
        val items = entries(playlistId).toMutableList()
        if (from !in items.indices || to !in items.indices || from == to) return
        items.add(to, items.removeAt(from))
        replaceEntries(playlistId, items.map { it.trackKey }, items.map { it.addedAt }, now)
    }

    @Transaction
    suspend fun removeAt(
        playlistId: String,
        position: Int,
        now: Long,
    ) {
        val items = entries(playlistId).toMutableList()
        if (position !in items.indices) return
        items.removeAt(position)
        replaceEntries(playlistId, items.map { it.trackKey }, items.map { it.addedAt }, now)
    }
}

@Dao
interface FollowDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun follow(entity: FollowedArtistEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun followAll(entities: List<FollowedArtistEntity>)

    @Query("DELETE FROM followed_artists WHERE artistKey = :artistKey")
    suspend fun unfollow(artistKey: String)

    @Query("SELECT * FROM followed_artists ORDER BY followedAt DESC")
    fun observeAll(): Flow<List<FollowedArtistEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM followed_artists WHERE artistKey = :artistKey)")
    fun observeIsFollowing(artistKey: String): Flow<Boolean>

    @Query("SELECT * FROM followed_artists ORDER BY followedAt DESC")
    suspend fun all(): List<FollowedArtistEntity>
}

@Dao
interface PlayEventDao {
    @Insert
    suspend fun insert(event: PlayEventEntity): Long

    @Query(
        """
        SELECT t.*, e.lastPlayedAt AS lastPlayedAt FROM tracks t
        INNER JOIN (SELECT trackKey, MAX(startedAt) AS lastPlayedAt FROM play_events GROUP BY trackKey) e
            ON e.trackKey = t.trackKey
        ORDER BY e.lastPlayedAt DESC LIMIT :limit
        """,
    )
    fun observeRecentTracks(limit: Int): Flow<List<PlayedTrackRow>>

    @Query(
        """
        SELECT contextType, contextKey, MAX(startedAt) AS lastPlayedAt FROM play_events
        WHERE contextType IS NOT NULL AND contextKey IS NOT NULL
        GROUP BY contextType, contextKey ORDER BY lastPlayedAt DESC LIMIT :limit
        """,
    )
    fun observeRecentContexts(limit: Int): Flow<List<RecentContextRow>>

    @Query(
        """
        SELECT t.*, COUNT(*) AS plays, COALESCE(SUM(e.listenedMs), 0) AS listenedMs FROM play_events e
        INNER JOIN tracks t ON t.trackKey = e.trackKey
        WHERE e.startedAt >= :since
        GROUP BY e.trackKey ORDER BY plays DESC, listenedMs DESC LIMIT :limit
        """,
    )
    suspend fun topTracks(
        since: Long,
        limit: Int,
    ): List<TrackPlayStatRow>

    @Query(
        """
        SELECT t.artistKey AS artistKey, t.artistName AS artistName, COUNT(*) AS plays,
            COALESCE(SUM(e.listenedMs), 0) AS listenedMs
        FROM play_events e INNER JOIN tracks t ON t.trackKey = e.trackKey
        WHERE e.startedAt >= :since
        GROUP BY t.artistKey ORDER BY plays DESC, listenedMs DESC LIMIT :limit
        """,
    )
    suspend fun topArtists(
        since: Long,
        limit: Int,
    ): List<ArtistPlayStatRow>

    @Query(
        """
        SELECT t.genre AS genre, COUNT(*) AS plays FROM play_events e INNER JOIN tracks t ON t.trackKey = e.trackKey
        WHERE e.startedAt >= :since AND t.genre IS NOT NULL AND t.genre != ''
        GROUP BY LOWER(t.genre) ORDER BY plays DESC LIMIT :limit
        """,
    )
    suspend fun topGenres(
        since: Long,
        limit: Int,
    ): List<GenrePlayStatRow>

    @Query(
        """
        SELECT t.*, e.lastPlayedAt AS lastPlayedAt FROM tracks t
        INNER JOIN (SELECT trackKey, MAX(startedAt) AS lastPlayedAt, MIN(startedAt) AS firstPlayedAt
            FROM play_events GROUP BY trackKey) e ON e.trackKey = t.trackKey
        WHERE e.firstPlayedAt < :playedBefore AND e.lastPlayedAt < :notPlayedSince
        ORDER BY e.lastPlayedAt DESC LIMIT :limit
        """,
    )
    suspend fun throwbackTracks(
        playedBefore: Long,
        notPlayedSince: Long,
        limit: Int,
    ): List<PlayedTrackRow>

    @Query("SELECT COALESCE(SUM(listenedMs), 0) FROM play_events WHERE startedAt >= :from AND startedAt < :until")
    fun observeListenedMs(
        from: Long,
        until: Long,
    ): Flow<Long>

    @Query("SELECT MIN(startedAt) FROM play_events")
    fun observeFirstPlayedAt(): Flow<Long?>

    @Query(
        """
        SELECT e.trackKey, t.title, t.artistKey, t.artistName, t.genre, e.startedAt, e.listenedMs
        FROM play_events e INNER JOIN tracks t ON t.trackKey = e.trackKey
        WHERE e.startedAt >= :from AND e.startedAt < :until ORDER BY e.startedAt
        """,
    )
    fun observePlays(
        from: Long,
        until: Long,
    ): Flow<List<StatPlayRow>>

    @Query("SELECT COUNT(*) FROM play_events WHERE startedAt >= :since")
    suspend fun countSince(since: Long): Int

    @Query("DELETE FROM play_events")
    suspend fun clear()
}

@Dao
interface SearchHistoryDao {
    @Upsert
    suspend fun upsert(entity: SearchHistoryEntity)

    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<SearchHistoryEntity>>

    @Query("DELETE FROM search_history WHERE `query` = :query")
    suspend fun delete(query: String)

    @Query("DELETE FROM search_history")
    suspend fun clear()

    @Query("DELETE FROM search_history WHERE `query` NOT IN (SELECT `query` FROM search_history ORDER BY searchedAt DESC LIMIT :keep)")
    suspend fun trim(keep: Int)
}

@Dao
interface HiddenTrackDao {
    @Upsert
    suspend fun hide(entity: HiddenTrackEntity)

    @Query("DELETE FROM hidden_tracks WHERE trackKey = :key")
    suspend fun unhide(key: String)

    @Query("SELECT trackKey FROM hidden_tracks")
    fun observeKeys(): Flow<List<String>>

    @Query("SELECT trackKey FROM hidden_tracks")
    suspend fun keys(): List<String>
}

@Dao
interface NotificationDao {
    @Insert
    suspend fun insert(entity: NotificationEntity): Long

    @Query("SELECT * FROM notifications ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE read = 0")
    fun observeUnreadCount(): Flow<Int>

    @Query("UPDATE notifications SET read = 1 WHERE id = :id")
    suspend fun markRead(id: Long)

    @Query("UPDATE notifications SET read = 1")
    suspend fun markAllRead()
}

@Dao
interface MixCacheDao {
    @Upsert
    suspend fun upsert(entities: List<MixCacheEntity>)

    @Query("SELECT * FROM mix_cache WHERE mixId = :mixId AND date = :date")
    suspend fun get(
        mixId: String,
        date: String,
    ): MixCacheEntity?

    @Query("SELECT * FROM mix_cache WHERE date = :date")
    suspend fun forDate(date: String): List<MixCacheEntity>

    @Query("DELETE FROM mix_cache WHERE date < :date")
    suspend fun deleteBefore(date: String)
}

@Dao
interface SavedCollectionDao {
    @Upsert
    suspend fun upsert(entity: SavedCollectionEntity)

    @Query("DELETE FROM saved_collections WHERE `key` = :key")
    suspend fun delete(key: String)

    @Query("SELECT EXISTS(SELECT 1 FROM saved_collections WHERE `key` = :key)")
    fun observeIsSaved(key: String): Flow<Boolean>

    @Query("SELECT * FROM saved_collections ORDER BY savedAt DESC")
    fun observeAll(): Flow<List<SavedCollectionEntity>>
}
