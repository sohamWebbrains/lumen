package com.lumen.music.data.source.saavn

import okhttp3.Interceptor
import okhttp3.Response
import java.net.URLEncoder

class SaavnInterceptor(
    private val userAgent: String,
    private val languages: () -> Set<String>,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val url = request.url.newBuilder()
        FIXED_PARAMS.forEach { (name, value) -> url.setQueryParameter(name, value) }
        if (request.url.queryParameter(SaavnApi.CTX) == null) url.setQueryParameter(SaavnApi.CTX, SaavnApi.CTX_WEB)
        val builder =
            request
                .newBuilder()
                .url(url.build())
                .header("User-Agent", userAgent)
                .header("Accept", "application/json")
        val chosen = languages().filter { it.isNotBlank() }
        if (chosen.isNotEmpty()) {
            builder.header("Cookie", "L=" + URLEncoder.encode(chosen.joinToString(","), Charsets.UTF_8.name()))
        }
        return chain.proceed(builder.build())
    }

    companion object {
        const val BROWSER_AGENT = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0 Safari/537.36"
        private val FIXED_PARAMS = listOf("_format" to "json", "_marker" to "0", "api_version" to "4")
    }
}
