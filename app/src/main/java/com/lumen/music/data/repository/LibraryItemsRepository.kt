package com.lumen.music.data.repository

import com.lumen.music.data.local.CoverFiles
import com.lumen.music.data.local.db.LibraryDao
import com.lumen.music.data.local.db.LibraryItemRow
import com.lumen.music.data.local.db.toDomain
import com.lumen.music.domain.model.ContentKey
import com.lumen.music.domain.model.HistoryEntry
import com.lumen.music.domain.model.LibraryFilter
import com.lumen.music.domain.model.LibraryItem
import com.lumen.music.domain.model.LibraryItemKind
import com.lumen.music.domain.model.LibrarySort
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LibraryItemsRepository(
    private val dao: LibraryDao,
    private val covers: CoverFiles,
) {
    fun items(
        filter: LibraryFilter?,
        sort: LibrarySort,
    ): Flow<List<LibraryItem>> = dao.observeItems(filter?.kind?.sqlKind, sort.sqlKey).map { rows -> rows.mapNotNull { it.toDomain() } }

    fun history(limit: Int = HISTORY_LIMIT): Flow<List<HistoryEntry>> =
        dao.observeHistory(limit).map { rows ->
            rows.map { HistoryEntry(it.track.toDomain(), it.playedAt, it.contextType, it.contextKey) }
        }

    suspend fun setPinned(
        item: LibraryItem,
        pinned: Boolean,
    ) {
        when {
            item.local -> dao.setPlaylistPinned(ContentKey.rawIdOf(item.key), pinned)
            item.kind == LibraryItemKind.Artist -> dao.setArtistPinned(item.key, pinned)
            else -> dao.setSavedPinned(item.key, pinned)
        }
    }

    suspend fun remove(item: LibraryItem) {
        when {
            item.local -> deletePlaylist(ContentKey.rawIdOf(item.key))
            item.kind == LibraryItemKind.Artist -> dao.deleteArtist(item.key)
            else -> dao.deleteSaved(item.key)
        }
    }

    suspend fun deletePlaylist(id: String) {
        dao.deletePlaylistReturningCover(id)?.let { covers.delete(it) }
    }

    private fun LibraryItemRow.toDomain(): LibraryItem? {
        val itemKind = LibraryItemKind.entries.firstOrNull { it.sqlKind == kind } ?: return null
        return LibraryItem(itemKind, itemKey, title, creator, artwork, trackCount, pinned, local, addedAt, lastPlayedAt)
    }

    companion object {
        const val HISTORY_LIMIT = 300
    }
}

val LibraryItemKind.sqlKind: String get() = name.lowercase()
