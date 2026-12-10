package com.lumen.music.feature.search

import com.lumen.music.data.repository.SearchTab
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class SearchRequest(
    val query: String,
    val tab: SearchTab,
)

@Singleton
class SearchRequests
    @Inject
    constructor() {
        private val pending = MutableStateFlow<SearchRequest?>(null)
        val requests: StateFlow<SearchRequest?> = pending.asStateFlow()

        fun submit(request: SearchRequest) {
            pending.value = request
        }

        fun consume(request: SearchRequest) {
            pending.compareAndSet(request, null)
        }
    }
