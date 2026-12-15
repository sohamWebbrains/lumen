package com.lumen.music.data.repository

import java.time.Clock
import java.time.Duration

class RecentPages(
    private val clock: Clock,
    private val ttl: Duration = DefaultTtl,
    private val maxEntries: Int = MAX_ENTRIES,
) {
    private class Entry(
        val value: Any,
        val savedAtMs: Long,
    )

    private val entries = LinkedHashMap<String, Entry>(maxEntries, LOAD_FACTOR, true)

    @Suppress("UNCHECKED_CAST")
    suspend fun <T> remember(
        key: String,
        refresh: Boolean = false,
        worthKeeping: (T) -> Boolean = { it != null },
        load: suspend () -> T,
    ): T {
        if (!refresh) fresh(key)?.let { return it as T }
        val loaded = load()
        if (loaded != null && worthKeeping(loaded)) put(key, loaded)
        return loaded
    }

    private fun fresh(key: String): Any? =
        synchronized(entries) { entries[key] }
            ?.takeIf { clock.millis() - it.savedAtMs < ttl.toMillis() }
            ?.value

    private fun put(
        key: String,
        value: Any,
    ) = synchronized(entries) {
        entries[key] = Entry(value, clock.millis())
        if (entries.size > maxEntries) entries.remove(entries.keys.first())
    }

    private companion object {
        val DefaultTtl: Duration = Duration.ofMinutes(10)
        const val MAX_ENTRIES = 60
        const val LOAD_FACTOR = 0.75f
    }
}
