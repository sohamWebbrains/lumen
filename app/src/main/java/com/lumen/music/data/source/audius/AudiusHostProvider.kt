package com.lumen.music.data.source.audius

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.Duration

class AudiusHostProvider(
    private val discovery: AudiusDiscovery,
    private val store: AudiusHostStore,
    private val clock: Clock,
    private val fallbackHost: String = DEFAULT_HOST,
    private val ttl: Duration = DEFAULT_TTL,
) {
    private val mutex = Mutex()
    private var state: CachedAudiusHosts? = null
    private val failed = mutableSetOf<String>()

    suspend fun currentHost(): String = mutex.withLock { ensureState().selected }

    suspend fun markFailed(host: String): String? =
        mutex.withLock {
            val current = ensureState()
            failed += host
            val next = current.hosts.firstOrNull { it !in failed }
            if (next == null) {
                failed.clear()
                state = current.copy(fetchedAtMs = 0L)
                null
            } else {
                val updated = current.copy(selected = next)
                state = updated
                store.write(updated)
                next
            }
        }

    suspend fun refresh(): String =
        mutex.withLock {
            state = null
            failed.clear()
            discover(previous = null).selected
        }

    private suspend fun ensureState(): CachedAudiusHosts {
        state?.takeIf { isFresh(it) }?.let { return it }
        val stored = runCatchingIo { store.read() }
        if (stored != null && isFresh(stored)) {
            state = stored
            return stored
        }
        return discover(previous = stored ?: state)
    }

    private suspend fun discover(previous: CachedAudiusHosts?): CachedAudiusHosts {
        val discovered = runCatchingIo { discovery.hosts() }.orEmpty().distinct()
        val hosts =
            when {
                discovered.isNotEmpty() -> discovered
                previous != null && previous.hosts.isNotEmpty() -> previous.hosts
                else -> listOf(fallbackHost)
            }
        val fetchedAt = if (discovered.isNotEmpty()) clock.millis() else clock.millis() - ttl.toMillis() + RETRY_DISCOVERY_MS
        val updated = CachedAudiusHosts(hosts = hosts, selected = hosts.first(), fetchedAtMs = fetchedAt)
        state = updated
        runCatchingIo { store.write(updated) }
        return updated
    }

    private fun isFresh(value: CachedAudiusHosts): Boolean = clock.millis() - value.fetchedAtMs < ttl.toMillis()

    @Suppress("TooGenericExceptionCaught", "SwallowedException")
    private suspend fun <T> runCatchingIo(block: suspend () -> T): T? =
        try {
            block()
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Exception) {
            null
        }

    companion object {
        const val DEFAULT_HOST = "https://api.audius.co"
        val DEFAULT_TTL: Duration = Duration.ofHours(24)
        private const val RETRY_DISCOVERY_MS = 5 * 60 * 1000L
    }
}
