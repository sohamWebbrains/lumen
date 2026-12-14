package com.lumen.music.data.account.spotify

import com.lumen.music.data.account.CredentialsStore
import com.lumen.music.data.account.SpotifyToken
import com.lumen.music.data.network.await
import com.lumen.music.data.source.common.long
import com.lumen.music.data.source.common.obj
import com.lumen.music.data.source.common.objects
import com.lumen.music.data.source.common.str
import com.lumen.music.domain.model.ExternalPlaylist
import com.lumen.music.domain.model.ExternalPlaylistSummary
import com.lumen.music.domain.usecase.MatchTarget
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Clock
import java.util.Base64

class SpotifyNotConnectedException : IOException("Spotify is not connected")

class SpotifyNotConfiguredException : IOException("Spotify is not configured")

class SpotifyApiException(
    val code: Int,
    message: String,
) : IOException(message)

enum class SpotifyLinkType {
    Playlist,
    Album,
    Track,
}

data class SpotifyLink(
    val type: SpotifyLinkType,
    val id: String,
)

object SpotifyLinks {
    private val web =
        Regex("""open\.spotify\.com/(?:intl-[a-z-]+/)?(?:embed/)?(playlist|album|track)/([A-Za-z0-9]{10,40})""", RegexOption.IGNORE_CASE)
    private val uri = Regex("""^spotify:(playlist|album|track):([A-Za-z0-9]{10,40})$""", RegexOption.IGNORE_CASE)

    fun parse(url: String): SpotifyLink? {
        val trimmed = url.trim()
        val match = web.find(trimmed) ?: uri.find(trimmed) ?: return null
        val type =
            when (match.groupValues[1].lowercase()) {
                "playlist" -> SpotifyLinkType.Playlist
                "album" -> SpotifyLinkType.Album
                else -> SpotifyLinkType.Track
            }
        return SpotifyLink(type, match.groupValues[2])
    }
}

object Pkce {
    private val random = SecureRandom()
    private const val VERIFIER_BYTES = 64
    private const val STATE_BYTES = 16

    fun verifier(): String = token(VERIFIER_BYTES)

    fun state(): String = token(STATE_BYTES)

    fun challenge(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        return Base64.getUrlEncoder().withoutPadding().encodeToString(digest)
    }

    private fun token(bytes: Int): String {
        val buffer = ByteArray(bytes)
        random.nextBytes(buffer)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(buffer)
    }
}

@Suppress("TooManyFunctions")
class SpotifyClient(
    private val http: OkHttpClient,
    private val credentials: CredentialsStore,
    private val clientId: String,
    private val clientSecret: String,
    private val clock: Clock,
    private val accountsUrl: HttpUrl = ACCOUNTS_URL.toHttpUrl(),
    private val apiUrl: HttpUrl = API_URL.toHttpUrl(),
) {
    @Volatile private var appToken: SpotifyToken? = null

    val isConfigured: Boolean get() = clientId.isNotBlank()

    fun authorizationUrl(): String {
        if (!isConfigured) throw SpotifyNotConfiguredException()
        val verifier = Pkce.verifier()
        val state = Pkce.state()
        credentials.putPending(PENDING_VERIFIER, verifier)
        credentials.putPending(PENDING_STATE, state)
        return accountsUrl
            .newBuilder()
            .addPathSegments("authorize")
            .addQueryParameter("client_id", clientId)
            .addQueryParameter("response_type", "code")
            .addQueryParameter("redirect_uri", REDIRECT_URI)
            .addQueryParameter("code_challenge_method", "S256")
            .addQueryParameter("code_challenge", Pkce.challenge(verifier))
            .addQueryParameter("state", state)
            .addQueryParameter("scope", SCOPES)
            .build()
            .toString()
    }

    suspend fun completeAuthorization(
        code: String,
        state: String?,
    ): Boolean {
        val expected = credentials.takePending(PENDING_STATE)
        val verifier = credentials.takePending(PENDING_VERIFIER)
        if (verifier == null || expected == null || expected != state) return false
        val body =
            FormBody
                .Builder()
                .add("grant_type", "authorization_code")
                .add("code", code)
                .add("redirect_uri", REDIRECT_URI)
                .add("client_id", clientId)
                .add("code_verifier", verifier)
                .build()
        val token = tokenRequest(body, null) ?: return false
        val user =
            runCatching {
                get(
                    apiUrl.newBuilder().addPathSegments("v1/me").build(),
                    token.accessToken,
                ).str("display_name")
            }.getOrNull()
        credentials.saveSpotify(token.copy(userName = user))
        return true
    }

    fun disconnect() {
        credentials.clearSpotify()
    }

    suspend fun playlist(link: SpotifyLink): ExternalPlaylist =
        when (link.type) {
            SpotifyLinkType.Playlist -> playlist(link.id)
            SpotifyLinkType.Album -> album(link.id)
            SpotifyLinkType.Track -> track(link.id)
        }

    suspend fun myPlaylists(): List<ExternalPlaylistSummary> {
        if (credentials.spotify() == null) throw SpotifyNotConnectedException()
        val token = token()
        val found = ArrayList<ExternalPlaylistSummary>()
        var next: HttpUrl? =
            apiUrl
                .newBuilder()
                .addPathSegments("v1/me/playlists")
                .addQueryParameter("limit", MY_PLAYLISTS_PAGE.toString())
                .build()
        while (next != null && found.size < MAX_MY_PLAYLISTS) {
            val page = get(next, token)
            page.objects("items").mapNotNullTo(found) { item ->
                val id = item.str("id") ?: return@mapNotNullTo null
                ExternalPlaylistSummary(
                    id = id,
                    title = item.str("name").orEmpty(),
                    trackCount = (item.long("items", "total") ?: item.long("tracks", "total") ?: 0L).toInt(),
                    artworkUrl = item.str("images", 0, "url"),
                    url = "https://open.spotify.com/playlist/$id",
                )
            }
            next = page.str("next")?.toHttpUrl()?.let(::rebase)
        }
        return found
    }

    private suspend fun playlist(id: String): ExternalPlaylist {
        val token = token()
        val head =
            get(
                apiUrl
                    .newBuilder()
                    .addPathSegments("v1/playlists/$id")
                    .addQueryParameter("fields", "name,description,images(url)")
                    .build(),
                token,
            )
        val tracks = ArrayList<MatchTarget>()
        var next: HttpUrl? =
            apiUrl
                .newBuilder()
                .addPathSegments("v1/playlists/$id/items")
                .addQueryParameter("limit", PAGE_LIMIT.toString())
                .addQueryParameter("fields", "items(item($TRACK_FIELDS),track($TRACK_FIELDS)),next")
                .build()
        while (next != null && tracks.size < MAX_TRACKS) {
            val page = get(next, token)
            page.objects("items").mapNotNullTo(tracks) { entry ->
                (entry.obj("item") ?: entry.obj("track"))?.takeIf { it.str("type") != "episode" }?.let(::target)
            }
            next = page.str("next")?.toHttpUrl()?.let(::rebase)
        }
        return ExternalPlaylist(
            provider = PROVIDER,
            title = head.str("name").orEmpty(),
            description = head.str("description")?.takeIf { it.isNotBlank() },
            artworkUrl = head.str("images", 0, "url"),
            tracks = tracks,
        )
    }

    private suspend fun album(id: String): ExternalPlaylist {
        val token = token()
        val album = get(apiUrl.newBuilder().addPathSegments("v1/albums/$id").build(), token)
        val albumName = album.str("name")
        val tracks =
            album.objects("tracks", "items").mapNotNull { target(it, albumName) }.toMutableList()
        var next = album.str("tracks", "next")?.toHttpUrl()?.let(::rebase)
        while (next != null && tracks.size < MAX_TRACKS) {
            val page = get(next, token)
            page.objects("items").mapNotNullTo(tracks) { target(it, albumName) }
            next = page.str("next")?.toHttpUrl()?.let(::rebase)
        }
        return ExternalPlaylist(PROVIDER, albumName.orEmpty(), null, album.str("images", 0, "url"), tracks)
    }

    private suspend fun track(id: String): ExternalPlaylist {
        val track = get(apiUrl.newBuilder().addPathSegments("v1/tracks/$id").build(), token())
        val target = (track as? JsonObject)?.let { target(it) } ?: throw SpotifyApiException(NOT_FOUND, "track not found")
        return ExternalPlaylist(PROVIDER, target.title, null, track.str("album", "images", 0, "url"), listOf(target))
    }

    private fun target(
        track: JsonObject,
        albumName: String? = null,
    ): MatchTarget? {
        val title = track.str("name")?.takeIf { it.isNotBlank() } ?: return null
        return MatchTarget(
            title = title,
            artists = track.objects("artists").mapNotNull { it.str("name") },
            durationMs = track.long("duration_ms") ?: 0L,
            album = track.str("album", "name") ?: albumName,
        )
    }

    private fun rebase(url: HttpUrl): HttpUrl =
        if (url.host == apiUrl.host) {
            url
        } else {
            url
                .newBuilder()
                .scheme(apiUrl.scheme)
                .host(apiUrl.host)
                .port(apiUrl.port)
                .build()
        }

    @Suppress("ReturnCount", "ThrowsCount")
    suspend fun token(): String {
        if (!isConfigured) throw SpotifyNotConfiguredException()
        val now = clock.millis()
        val user = credentials.spotify()
        if (user != null) {
            if (user.expiresAtMs - EXPIRY_MARGIN_MS > now) return user.accessToken
            val refresh = user.refreshToken
            if (refresh != null) {
                val body =
                    FormBody
                        .Builder()
                        .add("grant_type", "refresh_token")
                        .add("refresh_token", refresh)
                        .add("client_id", clientId)
                        .build()
                val renewed = tokenRequest(body, null)
                if (renewed != null) {
                    credentials.saveSpotify(renewed.copy(refreshToken = renewed.refreshToken ?: refresh, userName = user.userName))
                    return renewed.accessToken
                }
                credentials.clearSpotify()
            }
        }
        appToken?.takeIf { it.expiresAtMs - EXPIRY_MARGIN_MS > now }?.let { return it.accessToken }
        if (clientSecret.isBlank()) throw SpotifyNotConnectedException()
        val body = FormBody.Builder().add("grant_type", "client_credentials").build()
        val basic = Base64.getEncoder().encodeToString("$clientId:$clientSecret".toByteArray(Charsets.UTF_8))
        val app = tokenRequest(body, "Basic $basic") ?: throw SpotifyNotConnectedException()
        appToken = app
        return app.accessToken
    }

    private suspend fun tokenRequest(
        body: FormBody,
        authorization: String?,
    ): SpotifyToken? {
        val request =
            Request
                .Builder()
                .url(accountsUrl.newBuilder().addPathSegments("api/token").build())
                .post(body)
                .apply { authorization?.let { header("Authorization", it) } }
                .build()
        val text =
            http.newCall(request).await().use { response ->
                if (response.code == TOO_MANY_REQUESTS || response.code >= SERVER_ERROR) {
                    throw SpotifyApiException(response.code, response.message)
                }
                if (!response.isSuccessful) return null
                response.body.string()
            }
        val json = Json.parseToJsonElement(text)
        val access = json.str("access_token") ?: return null
        val expiresIn = json.long("expires_in") ?: DEFAULT_EXPIRY_S
        return SpotifyToken(access, json.str("refresh_token"), clock.millis() + expiresIn * MS_PER_SECOND)
    }

    private suspend fun get(
        url: HttpUrl,
        token: String,
    ): JsonElement {
        val request =
            Request
                .Builder()
                .url(url)
                .header("Authorization", "Bearer $token")
                .build()
        val text =
            http.newCall(request).await().use { response ->
                if (response.code == UNAUTHORIZED) appToken = null
                if (!response.isSuccessful) throw SpotifyApiException(response.code, response.message)
                response.body.string()
            }
        return Json.parseToJsonElement(text)
    }

    companion object {
        const val PROVIDER = "Spotify"
        const val REDIRECT_URI = "lumen://spotify-callback"
        const val ACCOUNTS_URL = "https://accounts.spotify.com/"
        const val API_URL = "https://api.spotify.com/"
        const val SCOPES = "playlist-read-private playlist-read-collaborative"
        private const val PENDING_VERIFIER = "spotify_verifier"
        private const val PENDING_STATE = "spotify_state"
        private const val PAGE_LIMIT = 100
        private const val MAX_TRACKS = 2000
        private const val MY_PLAYLISTS_PAGE = 50
        private const val MAX_MY_PLAYLISTS = 500
        private const val EXPIRY_MARGIN_MS = 60_000L
        private const val DEFAULT_EXPIRY_S = 3600L
        private const val MS_PER_SECOND = 1000L
        private const val UNAUTHORIZED = 401
        private const val NOT_FOUND = 404
        private const val TOO_MANY_REQUESTS = 429
        private const val SERVER_ERROR = 500
        private const val TRACK_FIELDS = "name,duration_ms,type,artists(name),album(name)"
    }
}
