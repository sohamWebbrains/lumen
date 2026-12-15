package com.lumen.music.data.network

import okhttp3.Interceptor
import okhttp3.Response

class RateLimitInterceptor(
    permitsPerSecond: Int = DEFAULT_PERMITS,
    burst: Int = permitsPerSecond,
    private val maxBackoffMs: Long = MAX_BACKOFF_MS,
    private val now: () -> Long = System::currentTimeMillis,
    private val sleeper: (Long) -> Unit = { Thread.sleep(it) },
) : Interceptor {
    private val intervalMs = MS_PER_SECOND / permitsPerSecond.coerceAtLeast(1)
    private val lock = Any()
    private val burstMs = intervalMs * (burst.coerceAtLeast(1) - 1)
    private var nextSlot = Long.MIN_VALUE

    override fun intercept(chain: Interceptor.Chain): Response {
        waitForSlot()
        val response = chain.proceed(chain.request())
        if (response.code != TOO_MANY_REQUESTS || chain.call().isCanceled()) return response
        val delay = retryAfterMs(response.header("Retry-After")) ?: DEFAULT_BACKOFF_MS
        if (delay > maxBackoffMs) return response
        response.close()
        sleeper(delay)
        waitForSlot()
        return chain.proceed(chain.request())
    }

    private fun waitForSlot() {
        val wait =
            synchronized(lock) {
                val current = now()
                val slot = maxOf(current - burstMs, nextSlot)
                nextSlot = slot + intervalMs
                (slot - current).coerceAtLeast(0L)
            }
        if (wait > 0) sleeper(wait)
    }

    companion object {
        const val DEFAULT_PERMITS = 5
        const val TOO_MANY_REQUESTS = 429
        private const val MS_PER_SECOND = 1000L
        private const val DEFAULT_BACKOFF_MS = 1500L
        private const val MAX_BACKOFF_MS = 5000L

        fun retryAfterMs(value: String?): Long? = value?.trim()?.toLongOrNull()?.times(MS_PER_SECOND)
    }
}
