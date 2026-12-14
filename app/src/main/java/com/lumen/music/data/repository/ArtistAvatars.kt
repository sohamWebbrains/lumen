package com.lumen.music.data.repository

import com.lumen.music.data.network.ConnectivityObserver
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.util.Optional
import java.util.concurrent.ConcurrentHashMap

class ArtistAvatars(
    private val catalog: CatalogRepository,
    private val connectivity: ConnectivityObserver,
) {
    private val cache = ConcurrentHashMap<String, Optional<String>>()

    fun cached(artistKey: String): String? = cache[artistKey]?.orElse(null)

    suspend fun load(artistKeys: List<String>): Boolean {
        if (!connectivity.isOnline.value) return false
        val missing = artistKeys.distinct().filterNot { cache.containsKey(it) }
        if (missing.isEmpty()) return false
        coroutineScope {
            missing
                .map { key ->
                    async {
                        catching { catalog.artist(key) }.onSuccess { artist -> cache[key] = Optional.ofNullable(artist?.avatar?.thumbnail) }
                    }
                }.awaitAll()
        }
        return true
    }
}
