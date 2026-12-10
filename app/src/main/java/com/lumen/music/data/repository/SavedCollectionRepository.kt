package com.lumen.music.data.repository

import com.lumen.music.data.local.db.SavedCollectionDao
import com.lumen.music.data.local.db.SavedCollectionEntity
import com.lumen.music.domain.model.CollectionKind
import com.lumen.music.domain.model.SavedCollection
import com.lumen.music.domain.model.SourceId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.Clock

class SavedCollectionRepository(
    private val dao: SavedCollectionDao,
    private val clock: Clock,
) {
    val saved: Flow<List<SavedCollection>> = dao.observeAll().map { rows -> rows.mapNotNull { it.toDomain() } }

    fun isSaved(key: String): Flow<Boolean> = dao.observeIsSaved(key).distinctUntilChanged()

    suspend fun save(collection: SavedCollection) = dao.upsert(collection.toEntity(clock.millis()))

    suspend fun unsave(key: String) = dao.delete(key)

    suspend fun setSaved(
        collection: SavedCollection,
        saved: Boolean,
    ) = if (saved) save(collection) else unsave(collection.key)

    private fun SavedCollection.toEntity(now: Long) = SavedCollectionEntity(key, kind.name, title, subtitle, artworkUrl, source.name, now)

    private fun SavedCollectionEntity.toDomain(): SavedCollection? {
        val kind = CollectionKind.entries.firstOrNull { it.name == kind } ?: return null
        val source = SourceId.entries.firstOrNull { it.name == source } ?: return null
        return SavedCollection(key, kind, title, subtitle, artworkUrl, source, savedAt)
    }
}
