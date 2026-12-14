package com.lumen.music.feature.library

import com.lumen.music.domain.model.HistoryEntry
import com.lumen.music.domain.model.LibraryFilter
import com.lumen.music.domain.model.LibraryItem
import com.lumen.music.domain.model.Track

data class LibraryActions(
    val onFilter: (LibraryFilter) -> Unit = {},
    val onDownloaded: () -> Unit = {},
    val onSort: () -> Unit = {},
    val onToggleGrid: () -> Unit = {},
    val onSearch: (Boolean) -> Unit = {},
    val onQuery: (String) -> Unit = {},
    val onCreate: () -> Unit = {},
    val onProfile: () -> Unit = {},
    val onOpenLiked: () -> Unit = {},
    val onOpen: (LibraryItem) -> Unit = {},
    val onOptions: (LibraryItem) -> Unit = {},
    val onFindMusic: () -> Unit = {},
)

data class LikedActions(
    val onBack: () -> Unit = {},
    val onPlay: () -> Unit = {},
    val onShuffle: () -> Unit = {},
    val onPlayFrom: (Int) -> Unit = {},
    val onTrackOptions: (Track) -> Unit = {},
    val onMore: () -> Unit = {},
    val onDownload: (Boolean) -> Unit = {},
)

data class HistoryActions(
    val onBack: () -> Unit = {},
    val onClear: () -> Unit = {},
    val onPlay: (HistoryEntry) -> Unit = {},
    val onOptions: (Track) -> Unit = {},
)

data class EditPlaylistActions(
    val onBack: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onPickCover: () -> Unit = {},
    val onName: (String) -> Unit = {},
    val onDescription: (String) -> Unit = {},
    val onMove: (String, String) -> Boolean = { _, _ -> false },
    val onMoveBy: (String, Int) -> Unit = { _, _ -> },
    val onRemove: (String) -> Unit = {},
)

data class LibraryOptionHandlers(
    val onPin: () -> Unit = {},
    val onRemove: () -> Unit = {},
    val onEdit: () -> Unit = {},
)
