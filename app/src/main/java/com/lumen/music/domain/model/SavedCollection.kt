package com.lumen.music.domain.model

enum class CollectionKind {
    Playlist,
    Album,
}

data class SavedCollection(
    val key: String,
    val kind: CollectionKind,
    val title: String,
    val subtitle: String?,
    val artworkUrl: String?,
    val source: SourceId,
    val savedAt: Long = 0,
)
