package com.lumen.music.data.network

import okhttp3.Interceptor
import okhttp3.Response

class CacheControlInterceptor(
    private val maxAgeSeconds: Int = DEFAULT_MAX_AGE_SECONDS,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        val cacheable = chain.request().method == "GET" && response.isSuccessful
        if (!cacheable || response.header(CACHE_CONTROL) != null) return response
        return response
            .newBuilder()
            .header(CACHE_CONTROL, "public, max-age=$maxAgeSeconds")
            .removeHeader("Pragma")
            .build()
    }

    companion object {
        const val DEFAULT_MAX_AGE_SECONDS = 300
        private const val CACHE_CONTROL = "Cache-Control"
    }
}
