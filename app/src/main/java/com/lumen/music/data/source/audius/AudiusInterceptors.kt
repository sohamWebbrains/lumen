package com.lumen.music.data.source.audius

import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import java.io.IOException

class AudiusAppNameInterceptor(
    private val appName: String,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val url =
            request.url
                .newBuilder()
                .setQueryParameter(APP_NAME, appName)
                .build()
        return chain.proceed(request.newBuilder().url(url).build())
    }

    companion object {
        const val APP_NAME = "app_name"
    }
}

class AudiusHostInterceptor(
    private val hostProvider: AudiusHostProvider,
    private val maxHostAttempts: Int = DEFAULT_MAX_HOST_ATTEMPTS,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        var host = runBlocking { hostProvider.currentHost() }
        var lastResponse: Response? = null
        var lastError: IOException? = null
        var attempts = 0
        while (attempts < maxHostAttempts) {
            attempts++
            lastResponse?.close()
            lastResponse = null
            try {
                val response = chain.proceed(chain.request().withHost(host))
                if (response.code < SERVER_ERROR) return response
                lastResponse = response
            } catch (error: IOException) {
                lastError = error
            }
            host = runBlocking { hostProvider.markFailed(host) } ?: break
        }
        return lastResponse ?: throw lastError ?: IOException("No Audius host available")
    }

    private fun Request.withHost(host: String): Request {
        val target = host.toHttpUrlOrNull() ?: return this
        val url =
            url
                .newBuilder()
                .scheme(target.scheme)
                .host(target.host)
                .port(target.port)
                .build()
        return newBuilder().url(url).build()
    }

    companion object {
        const val DEFAULT_MAX_HOST_ATTEMPTS = 3
        private const val SERVER_ERROR = 500
    }
}
