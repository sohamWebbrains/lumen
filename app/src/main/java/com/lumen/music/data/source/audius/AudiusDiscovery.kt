package com.lumen.music.data.source.audius

import com.lumen.music.data.network.LumenJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

fun interface AudiusDiscovery {
    suspend fun hosts(): List<String>
}

class HttpAudiusDiscovery(
    private val client: OkHttpClient,
    private val discoveryUrl: String = DISCOVERY_URL,
) : AudiusDiscovery {
    override suspend fun hosts(): List<String> =
        withContext(Dispatchers.IO) {
            val request =
                Request
                    .Builder()
                    .url(discoveryUrl)
                    .get()
                    .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyList()
                val body = response.body.string()
                LumenJson
                    .decodeFromString(AudiusHostsDto.serializer(), body)
                    .data
                    .map { it.trimEnd('/') }
                    .filter { it.startsWith("https://") || it.startsWith("http://") }
            }
        }

    companion object {
        const val DISCOVERY_URL = "https://api.audius.co"
    }
}
