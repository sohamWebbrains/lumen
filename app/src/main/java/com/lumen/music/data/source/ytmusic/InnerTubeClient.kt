package com.lumen.music.data.source.ytmusic

import com.lumen.music.data.network.RateLimitedException
import com.lumen.music.data.network.SourceApiException
import com.lumen.music.data.network.SourceParseException
import com.lumen.music.data.network.await
import com.lumen.music.data.source.common.str
import com.lumen.music.domain.model.SourceId
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

data class InnerTubeLocale(
    val country: String,
    val language: String = "en",
    val visitorData: String? = null,
)

interface VisitorDataStore {
    suspend fun locale(): InnerTubeLocale

    suspend fun saveVisitorData(value: String)
}

class InnerTubeClient(
    private val client: OkHttpClient,
    private val store: VisitorDataStore,
    private val baseUrl: HttpUrl = BASE_URL.toHttpUrl(),
) {
    @Suppress("ThrowsCount")
    suspend fun post(
        endpoint: String,
        body: Map<String, JsonElement>,
    ): JsonObject {
        val locale = store.locale()
        val payload =
            buildJsonObject {
                put("context", context(locale))
                body.forEach { (key, value) -> put(key, value) }
            }
        val url =
            baseUrl
                .newBuilder()
                .addPathSegments("youtubei/v1/$endpoint")
                .addQueryParameter("prettyPrint", "false")
                .build()
        val request =
            Request
                .Builder()
                .url(url)
                .post(payload.toString().toRequestBody(JSON))
                .header("User-Agent", USER_AGENT)
                .header("Origin", ORIGIN)
                .header("Referer", "$ORIGIN/")
                .header("X-Youtube-Client-Name", CLIENT_ID)
                .header("X-Youtube-Client-Version", CLIENT_VERSION)
                .apply { locale.visitorData?.let { header("X-Goog-Visitor-Id", it) } }
                .build()
        val text =
            client.newCall(request).await().use { response ->
                if (response.code == TOO_MANY) throw RateLimitedException(SourceId.YTMUSIC)
                if (!response.isSuccessful) throw SourceApiException(SourceId.YTMUSIC, response.code, response.message)
                response.body.string()
            }
        val json =
            runCatching { Json.parseToJsonElement(text) as JsonObject }.getOrElse {
                throw SourceParseException(SourceId.YTMUSIC, "not a JSON object")
            }
        json.obj("error")?.let { error ->
            throw SourceApiException(SourceId.YTMUSIC, error.str("code")?.toIntOrNull() ?: 0, error.str("message") ?: "error")
        }
        if (locale.visitorData.isNullOrBlank()) json.str("responseContext", "visitorData")?.let { store.saveVisitorData(it) }
        return json
    }

    suspend fun browse(
        browseId: String,
        params: String? = null,
        extra: Map<String, JsonElement> = emptyMap(),
    ): JsonObject {
        val body = mutableMapOf<String, JsonElement>("browseId" to JsonPrimitive(browseId))
        params?.let { body["params"] = JsonPrimitive(it) }
        body.putAll(extra)
        return post("browse", body)
    }

    suspend fun continuation(
        endpoint: String,
        token: String,
    ): JsonObject = post(endpoint, mapOf("continuation" to JsonPrimitive(token)))

    private fun context(locale: InnerTubeLocale): JsonObject =
        buildJsonObject {
            put(
                "client",
                buildJsonObject {
                    put("clientName", CLIENT_NAME)
                    put("clientVersion", CLIENT_VERSION)
                    put("hl", locale.language)
                    put("gl", locale.country)
                    locale.visitorData?.takeIf { it.isNotBlank() }?.let { put("visitorData", it) }
                },
            )
        }

    private fun JsonObject.obj(key: String): JsonObject? = get(key) as? JsonObject

    companion object {
        const val BASE_URL = "https://music.youtube.com/"
        const val CLIENT_NAME = "WEB_REMIX"
        const val CLIENT_VERSION = "1.20261208.11.00"
        private const val CLIENT_ID = "67"
        private const val ORIGIN = "https://music.youtube.com"
        private const val TOO_MANY = 429
        private const val USER_AGENT = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0 Safari/537.36"
        private val JSON = "application/json".toMediaType()
    }
}
