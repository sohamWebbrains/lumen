package com.lumen.music.data.network

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

class RetryInterceptor(
    private val maxRetries: Int = DEFAULT_MAX_RETRIES,
    private val baseDelayMs: Long = DEFAULT_BASE_DELAY_MS,
    private val sleeper: (Long) -> Unit = { Thread.sleep(it) },
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.method != "GET") return chain.proceed(request)
        var attempt = 0
        while (true) {
            val outcome = runCatching { chain.proceed(request) }
            val response = outcome.getOrNull()
            val error = outcome.exceptionOrNull()
            if (error != null && error !is IOException) throw error
            val retryable = response == null || response.code >= SERVER_ERROR
            if (!retryable || attempt >= maxRetries || chain.call().isCanceled()) {
                return response ?: throw error as IOException
            }
            response?.close()
            sleeper(baseDelayMs shl attempt)
            attempt++
        }
    }

    companion object {
        const val DEFAULT_MAX_RETRIES = 2
        const val DEFAULT_BASE_DELAY_MS = 400L
        private const val SERVER_ERROR = 500
    }
}
