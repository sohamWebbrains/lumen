package com.lumen.music.data.source.jamendo

import okhttp3.Interceptor
import okhttp3.Response

class JamendoInterceptor(
    private val clientId: String,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val url =
            request.url
                .newBuilder()
                .setQueryParameter(CLIENT_ID, clientId)
                .setQueryParameter("format", "json")
                .build()
        return chain.proceed(request.newBuilder().url(url).build())
    }

    companion object {
        const val CLIENT_ID = "client_id"
    }
}
