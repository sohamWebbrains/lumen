package com.lumen.music.data.local.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "scrobble_queue", indices = [Index("startedAt")])
data class ScrobbleQueueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackKey: String,
    val artist: String,
    val title: String,
    val album: String?,
    val durationMs: Long,
    val startedAt: Long,
    val nowPlayingSent: Boolean,
)

@Entity(tableName = "track_aliases", indices = [Index("replacementKey")])
data class TrackAliasEntity(
    @PrimaryKey val originalKey: String,
    val replacementKey: String,
    val score: Double,
    val createdAt: Long,
)

@Entity(tableName = "lyrics_overrides")
data class LyricsOverrideEntity(
    @PrimaryKey val trackKey: String,
    val lrclibId: Long?,
    val offsetMs: Long,
)

@Entity(tableName = "chart_cache", primaryKeys = ["source", "region", "chartId"], indices = [Index("date")])
data class ChartCacheEntity(
    val chartId: String,
    val source: String,
    val region: String,
    val date: String,
    val position: Int,
    val title: String,
    val artworkUrl: String?,
    val trackKeysJson: String,
)

@Entity(tableName = "import_jobs", indices = [Index("createdAt")])
data class ImportJobEntity(
    @PrimaryKey val id: String,
    val sourceUrl: String,
    val provider: String,
    val title: String?,
    val playlistId: String?,
    val state: String,
    val total: Int,
    val matched: Int,
    val processed: Int,
    val unmatchedJson: String,
    val error: String?,
    val createdAt: Long,
)
