package com.lumen.music.testutil

import com.lumen.music.data.local.db.SearchHistoryDao
import com.lumen.music.data.local.db.SearchHistoryEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeSearchHistoryDao : SearchHistoryDao {
    private val rows = MutableStateFlow<List<SearchHistoryEntity>>(emptyList())

    val queries: List<String> get() = rows.value.sortedByDescending { it.searchedAt }.map { it.query }

    override suspend fun upsert(entity: SearchHistoryEntity) {
        rows.value = rows.value.filterNot { it.query == entity.query } + entity
    }

    override fun observeRecent(limit: Int): Flow<List<SearchHistoryEntity>> =
        rows.map { list -> list.sortedByDescending { it.searchedAt }.take(limit) }

    override suspend fun delete(query: String) {
        rows.value = rows.value.filterNot { it.query == query }
    }

    override suspend fun clear() {
        rows.value = emptyList()
    }

    override suspend fun trim(keep: Int) {
        rows.value = rows.value.sortedByDescending { it.searchedAt }.take(keep)
    }
}
