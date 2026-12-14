package com.lumen.music.data.repository

import com.lumen.music.data.local.db.NotificationDao
import com.lumen.music.data.local.db.NotificationEntity
import com.lumen.music.domain.model.MusicUpdate
import com.lumen.music.domain.model.UpdateKind
import com.lumen.music.domain.model.UpdateTarget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class UpdatesRepository(
    private val dao: NotificationDao,
) {
    val updates: Flow<List<MusicUpdate>> = dao.observeAll().map { rows -> rows.mapNotNull { it.toUpdate() } }

    suspend fun markRead(id: Long) = dao.markRead(id)

    suspend fun markAllRead() = dao.markAllRead()
}

fun NotificationEntity.toUpdate(): MusicUpdate? {
    val kind = UpdateKind.entries.firstOrNull { it.name == type } ?: return null
    return MusicUpdate(id, kind, title, body, artKey, UpdateTarget.decode(targetRoute), itemCount, createdAt, read)
}
