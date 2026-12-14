package com.lumen.music.data.account.lastfm

import com.lumen.music.data.account.CredentialsStore
import com.lumen.music.data.account.LastFmSession
import com.lumen.music.data.network.await
import com.lumen.music.data.source.common.int
import com.lumen.music.data.source.common.objects
import com.lumen.music.data.source.common.str
import com.lumen.music.domain.usecase.MatchTarget
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.security.MessageDigest

class LastFmException(
    val code: Int,
    message: String,
) : IOException(message) {
    val retryable: Boolean get() = code in RETRYABLE

    val sessionInvalid: Boolean get() = code == INVALID_SESSION

    companion object {
        const val INVALID_SESSION = 9
        private val RETRYABLE = setOf(11, 16, 29)
    }
}

data class Scrobble(
    val artist: String,
    val track: String,
    val album: String?,
    val durationMs: Long,
    val timestampSeconds: Long,
)

object LastFmSigner {
    private val unsigned = setOf("format", "callback")

    fun signature(
        params: Map<String, String>,
        secret: String,
    ): String {
        val base =
            params
                .filterKeys { it !in unsigned }
                .toSortedMap()
                .entries
                .joinToString("") { (key, value) -> key + value } + secret
        return MessageDigest
            .getInstance("MD5")
            .digest(base.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }
}

class LastFmClient(
    private val http: OkHttpClient,
    private val credentials: CredentialsStore,
    private val apiKey: String,
    private val secret: String,
    private val apiUrl: HttpUrl = API_URL.toHttpUrl(),
    private val authUrl: HttpUrl = AUTH_URL.toHttpUrl(),
) {
    val isConfigured: Boolean get() = apiKey.isNotBlank() && secret.isNotBlank()

    val hasApiKey: Boolean get() = apiKey.isNotBlank()

    fun authorizationUrl(): String =
        authUrl
            .newBuilder()
            .addQueryParameter("api_key", apiKey)
            .addQueryParameter("cb", CALLBACK)
            .build()
            .toString()

    suspend fun completeAuthorization(token: String): Boolean {
        val json = signedCall(mapOf("method" to "auth.getSession", "token" to token), post = false)
        val key = json.str("session", "key") ?: return false
        val name = json.str("session", "name").orEmpty()
        credentials.saveLastFm(LastFmSession(key, name))
        return true
    }

    fun disconnect() {
        credentials.clearLastFm()
    }

    suspend fun updateNowPlaying(
        artist: String,
        track: String,
        album: String?,
        durationMs: Long,
    ) {
        val session = credentials.lastFm() ?: return
        val params =
            buildMap {
                put("method", "track.updateNowPlaying")
                put("artist", artist)
                put("track", track)
                album?.takeIf { it.isNotBlank() }?.let { put("album", it) }
                if (durationMs > 0) put("duration", (durationMs / MS_PER_SECOND).toString())
                put("sk", session.key)
            }
        guarded { signedCall(params, post = true) }
    }

    suspend fun scrobble(batch: List<Scrobble>) {
        if (batch.isEmpty()) return
        val session = credentials.lastFm() ?: throw LastFmException(LastFmException.INVALID_SESSION, "not connected")
        val params = mutableMapOf("method" to "track.scrobble", "sk" to session.key)
        batch.take(MAX_BATCH).forEachIndexed { index, item ->
            params["artist[$index]"] = item.artist
            params["track[$index]"] = item.track
            params["timestamp[$index]"] = item.timestampSeconds.toString()
            item.album?.takeIf { it.isNotBlank() }?.let { params["album[$index]"] = it }
            if (item.durationMs > 0) params["duration[$index]"] = (item.durationMs / MS_PER_SECOND).toString()
        }
        guarded { signedCall(params, post = true) }
    }

    suspend fun similarArtists(
        artist: String,
        limit: Int = SIMILAR_LIMIT,
    ): List<String> {
        if (!hasApiKey || artist.isBlank()) return emptyList()
        return publicCall("artist.getSimilar", mapOf("artist" to artist), limit)
            .objects("similarartists", "artist")
            .mapNotNull { it.str("name") }
    }

    suspend fun similarTracks(
        artist: String,
        title: String,
        limit: Int = SIMILAR_LIMIT,
    ): List<MatchTarget> {
        if (!hasApiKey || artist.isBlank() || title.isBlank()) return emptyList()
        return publicCall("track.getSimilar", mapOf("artist" to artist, "track" to title), limit)
            .objects("similartracks", "track")
            .mapNotNull { item ->
                val name = item.str("name") ?: return@mapNotNull null
                val by = item.str("artist", "name") ?: return@mapNotNull null
                MatchTarget(name, listOf(by))
            }
    }

    private suspend fun publicCall(
        method: String,
        params: Map<String, String>,
        limit: Int,
    ): JsonElement {
        val url = apiUrl.newBuilder().addQueryParameter("method", method)
        params.forEach { (key, value) -> url.addQueryParameter(key, value) }
        url
            .addQueryParameter("autocorrect", "1")
            .addQueryParameter("limit", limit.toString())
            .addQueryParameter("api_key", apiKey)
            .addQueryParameter("format", "json")
        return execute(Request.Builder().url(url.build()).build())
    }

    private suspend fun guarded(block: suspend () -> JsonElement) {
        try {
            block()
        } catch (error: LastFmException) {
            if (error.sessionInvalid) credentials.clearLastFm()
            throw error
        }
    }

    private suspend fun signedCall(
        params: Map<String, String>,
        post: Boolean,
    ): JsonElement {
        val signed = params + ("api_key" to apiKey)
        val all = signed + ("api_sig" to LastFmSigner.signature(signed, secret)) + ("format" to "json")
        val request =
            if (post) {
                val form = FormBody.Builder()
                all.forEach { (key, value) -> form.add(key, value) }
                Request
                    .Builder()
                    .url(apiUrl)
                    .post(form.build())
                    .build()
            } else {
                val url = apiUrl.newBuilder()
                all.forEach { (key, value) -> url.addQueryParameter(key, value) }
                Request.Builder().url(url.build()).build()
            }
        return execute(request)
    }

    private suspend fun execute(request: Request): JsonElement {
        val text = http.newCall(request).await().use { it.body.string() }
        val json = runCatching { Json.parseToJsonElement(text) }.getOrElse { throw LastFmException(0, "unreadable response") }
        json.int("error")?.let { code -> throw LastFmException(code, json.str("message") ?: "error $code") }
        return json
    }

    companion object {
        const val API_URL = "https://ws.audioscrobbler.com/2.0/"
        const val AUTH_URL = "https://www.last.fm/api/auth/"
        const val CALLBACK = "lumen://lastfm-callback"
        const val MAX_BATCH = 50
        private const val SIMILAR_LIMIT = 12
        private const val MS_PER_SECOND = 1000L
    }
}
