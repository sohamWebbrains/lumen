package com.lumen.music.data.local.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "tracks", indices = [Index("artistKey"), Index("genre")])
data class TrackEntity(
    @PrimaryKey @ColumnInfo(name = "trackKey") val key: String,
    val source: String,
    val rawId: String,
    val title: String,
    val artistKey: String,
    val artistName: String,
    val albumKey: String?,
    val albumTitle: String?,
    val durationMs: Long,
    val artSmall: String?,
    val artMedium: String?,
    val artLarge: String?,
    val artMirrors: String,
    val genre: String?,
    val playCount: Long?,
    val licenseName: String?,
    val licenseUrl: String?,
    val shareUrl: String?,
    val releaseDate: String?,
    val updatedAt: Long,
)

@Entity(tableName = "liked_tracks", indices = [Index("likedAt")])
data class LikedTrackEntity(
    @PrimaryKey val trackKey: String,
    val likedAt: Long,
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String?,
    val coverUri: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val pinned: Boolean,
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "position"],
    indices = [Index("trackKey"), Index("playlistId")],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class PlaylistTrackEntity(
    val playlistId: String,
    val trackKey: String,
    val position: Int,
    val addedAt: Long,
)

@Entity(tableName = "followed_artists")
data class FollowedArtistEntity(
    @PrimaryKey val artistKey: String,
    val name: String,
    val avatarUrl: String?,
    val followedAt: Long,
    @ColumnInfo(defaultValue = "0") val pinned: Boolean = false,
)

@Entity(tableName = "play_events", indices = [Index("trackKey"), Index("startedAt")])
data class PlayEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackKey: String,
    val startedAt: Long,
    val listenedMs: Long,
    val completed: Boolean,
    val contextType: String?,
    val contextKey: String?,
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val searchedAt: Long,
)

@Entity(tableName = "hidden_tracks")
data class HiddenTrackEntity(
    @PrimaryKey val trackKey: String,
    val hiddenAt: Long,
)

@Entity(tableName = "download_meta")
data class DownloadMetaEntity(
    @PrimaryKey val trackKey: String,
    val requestedAt: Long,
    val quality: String,
    @ColumnInfo(defaultValue = "0") val pinned: Boolean = false,
)

@Entity(tableName = "download_collections", indices = [Index("requestedAt")])
data class DownloadCollectionEntity(
    @PrimaryKey val key: String,
    val kind: String,
    val title: String,
    val subtitle: String?,
    val artworkUrl: String?,
    val source: String,
    val requestedAt: Long,
)

@Entity(
    tableName = "download_collection_tracks",
    primaryKeys = ["collectionKey", "trackKey"],
    indices = [Index("trackKey")],
    foreignKeys = [
        ForeignKey(
            entity = DownloadCollectionEntity::class,
            parentColumns = ["key"],
            childColumns = ["collectionKey"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class DownloadCollectionTrackEntity(
    val collectionKey: String,
    val trackKey: String,
    val position: Int,
)

@Entity(tableName = "notifications", indices = [Index("createdAt")])
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val title: String,
    val body: String,
    val artKey: String?,
    val targetRoute: String?,
    val createdAt: Long,
    val read: Boolean,
    @ColumnInfo(defaultValue = "0") val itemCount: Int = 0,
)

@Entity(tableName = "release_watches")
data class ReleaseWatchEntity(
    @PrimaryKey val ownerKey: String,
    val checkedAt: Long,
)

@Entity(
    tableName = "known_releases",
    primaryKeys = ["ownerKey", "itemKey"],
    foreignKeys = [
        ForeignKey(
            entity = ReleaseWatchEntity::class,
            parentColumns = ["ownerKey"],
            childColumns = ["ownerKey"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class KnownReleaseEntity(
    val ownerKey: String,
    val itemKey: String,
)

@Entity(tableName = "mix_cache", primaryKeys = ["mixId", "date"])
data class MixCacheEntity(
    val mixId: String,
    val date: String,
    val trackKeysJson: String,
    val createdAt: Long,
    @ColumnInfo(defaultValue = "") val genreIds: String = "",
)

@Entity(tableName = "saved_collections", indices = [Index("savedAt")])
data class SavedCollectionEntity(
    @PrimaryKey val key: String,
    val kind: String,
    val title: String,
    val subtitle: String?,
    val artworkUrl: String?,
    val source: String,
    val savedAt: Long,
    @ColumnInfo(defaultValue = "0") val pinned: Boolean = false,
)
