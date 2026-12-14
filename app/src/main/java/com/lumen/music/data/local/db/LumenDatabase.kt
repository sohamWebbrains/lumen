package com.lumen.music.data.local.db

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        TrackEntity::class,
        LikedTrackEntity::class,
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        FollowedArtistEntity::class,
        PlayEventEntity::class,
        SearchHistoryEntity::class,
        HiddenTrackEntity::class,
        DownloadMetaEntity::class,
        NotificationEntity::class,
        MixCacheEntity::class,
        SavedCollectionEntity::class,
        ScrobbleQueueEntity::class,
        TrackAliasEntity::class,
        LyricsOverrideEntity::class,
        ChartCacheEntity::class,
        ImportJobEntity::class,
    ],
    version = LumenDatabase.VERSION,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
    ],
)
@Suppress("TooManyFunctions")
abstract class LumenDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao

    abstract fun likeDao(): LikeDao

    abstract fun playlistDao(): PlaylistDao

    abstract fun followDao(): FollowDao

    abstract fun playEventDao(): PlayEventDao

    abstract fun searchHistoryDao(): SearchHistoryDao

    abstract fun hiddenTrackDao(): HiddenTrackDao

    abstract fun downloadMetaDao(): DownloadMetaDao

    abstract fun notificationDao(): NotificationDao

    abstract fun mixCacheDao(): MixCacheDao

    abstract fun savedCollectionDao(): SavedCollectionDao

    abstract fun libraryDao(): LibraryDao

    abstract fun scrobbleDao(): ScrobbleDao

    abstract fun trackAliasDao(): TrackAliasDao

    abstract fun lyricsOverrideDao(): LyricsOverrideDao

    abstract fun chartCacheDao(): ChartCacheDao

    abstract fun importJobDao(): ImportJobDao

    companion object {
        const val VERSION = 5
        const val NAME = "lumen.db"
    }
}
