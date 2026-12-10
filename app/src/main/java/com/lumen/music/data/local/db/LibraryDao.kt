package com.lumen.music.data.local.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface LibraryDao {
    @Query(
        """
        SELECT * FROM (
            SELECT 'playlist' AS kind, 'local:' || p.id AS itemKey, p.title AS title, NULL AS creator,
                COALESCE(p.coverUri, (SELECT t.artMedium FROM playlist_tracks pt INNER JOIN tracks t ON t.trackKey = pt.trackKey
                    WHERE pt.playlistId = p.id ORDER BY pt.position LIMIT 1)) AS artwork,
                (SELECT COUNT(*) FROM playlist_tracks pt WHERE pt.playlistId = p.id) AS trackCount,
                p.pinned AS pinned, 1 AS local, p.createdAt AS addedAt,
                (SELECT MAX(e.startedAt) FROM play_events e WHERE e.contextKey = 'local:' || p.id) AS lastPlayedAt
            FROM playlists p
            UNION ALL
            SELECT CASE s.kind WHEN 'Album' THEN 'album' ELSE 'playlist' END AS kind, s.`key` AS itemKey, s.title AS title,
                s.subtitle AS creator, s.artworkUrl AS artwork, NULL AS trackCount, s.pinned AS pinned, 0 AS local,
                s.savedAt AS addedAt,
                (SELECT MAX(e.startedAt) FROM play_events e WHERE e.contextKey = s.`key`) AS lastPlayedAt
            FROM saved_collections s
            UNION ALL
            SELECT 'artist' AS kind, f.artistKey AS itemKey, f.name AS title, NULL AS creator, f.avatarUrl AS artwork,
                NULL AS trackCount, f.pinned AS pinned, 0 AS local, f.followedAt AS addedAt,
                (SELECT MAX(e.startedAt) FROM play_events e WHERE e.contextKey = f.artistKey) AS lastPlayedAt
            FROM followed_artists f
        )
        WHERE :kind IS NULL OR kind = :kind
        ORDER BY pinned DESC,
            CASE WHEN :sort = 'recents' THEN MAX(addedAt, COALESCE(lastPlayedAt, 0)) END DESC,
            CASE WHEN :sort = 'added' THEN addedAt END DESC,
            CASE WHEN :sort = 'alpha' THEN title END COLLATE NOCASE ASC,
            CASE WHEN :sort = 'creator' THEN COALESCE(creator, title) END COLLATE NOCASE ASC,
            title COLLATE NOCASE ASC
        """,
    )
    fun observeItems(
        kind: String?,
        sort: String,
    ): Flow<List<LibraryItemRow>>

    @Query("UPDATE playlists SET pinned = :pinned WHERE id = :id")
    suspend fun setPlaylistPinned(
        id: String,
        pinned: Boolean,
    )

    @Query("UPDATE saved_collections SET pinned = :pinned WHERE `key` = :key")
    suspend fun setSavedPinned(
        key: String,
        pinned: Boolean,
    )

    @Query("UPDATE followed_artists SET pinned = :pinned WHERE artistKey = :key")
    suspend fun setArtistPinned(
        key: String,
        pinned: Boolean,
    )

    @Query("SELECT coverUri FROM playlists WHERE id = :id")
    suspend fun playlistCover(id: String): String?

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: String)

    @Query("DELETE FROM saved_collections WHERE `key` = :key")
    suspend fun deleteSaved(key: String)

    @Query("DELETE FROM followed_artists WHERE artistKey = :key")
    suspend fun deleteArtist(key: String)

    @Query(
        """
        SELECT t.*, e.playedAt AS playedAt, e.contextType AS contextType, e.contextKey AS contextKey FROM tracks t
        INNER JOIN (SELECT trackKey, contextType, contextKey, MAX(startedAt) AS playedAt FROM play_events
            GROUP BY trackKey, contextType, contextKey) e ON e.trackKey = t.trackKey
        ORDER BY e.playedAt DESC LIMIT :limit
        """,
    )
    fun observeHistory(limit: Int): Flow<List<HistoryRow>>

    @Transaction
    suspend fun deletePlaylistReturningCover(id: String): String? {
        val cover = playlistCover(id)
        deletePlaylist(id)
        return cover
    }
}
