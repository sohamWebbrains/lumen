package com.lumen.music.data.account

import android.net.Uri
import com.lumen.music.data.account.lastfm.LastFmClient
import com.lumen.music.data.account.spotify.SpotifyClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

enum class AccountEvent {
    SpotifyConnected,
    SpotifyFailed,
    LastFmConnected,
    LastFmFailed,
}

class AccountLinker(
    private val spotify: SpotifyClient,
    private val lastFm: LastFmClient,
    private val credentials: CredentialsStore,
    private val scope: CoroutineScope,
) {
    private val mutableEvents =
        MutableSharedFlow<AccountEvent>(replay = 1, extraBufferCapacity = BUFFER, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val events: SharedFlow<AccountEvent> = mutableEvents.asSharedFlow()

    val status: StateFlow<ConnectedServices> get() = credentials.status

    val spotifyConfigured: Boolean get() = spotify.isConfigured

    val lastFmConfigured: Boolean get() = lastFm.isConfigured

    fun spotifyAuthUrl(): String? = if (spotify.isConfigured) spotify.authorizationUrl() else null

    fun lastFmAuthUrl(): String? = if (lastFm.isConfigured) lastFm.authorizationUrl() else null

    fun disconnectSpotify() = spotify.disconnect()

    fun disconnectLastFm() = lastFm.disconnect()

    @OptIn(ExperimentalCoroutinesApi::class)
    fun consumed() {
        mutableEvents.resetReplayCache()
    }

    fun handle(uri: Uri?): Boolean {
        if (uri == null || uri.scheme != SCHEME) return false
        return when (uri.host) {
            SPOTIFY_HOST -> {
                val code = uri.getQueryParameter("code")
                val state = uri.getQueryParameter("state")
                complete(AccountEvent.SpotifyConnected, AccountEvent.SpotifyFailed) {
                    code != null && spotify.completeAuthorization(code, state)
                }
                true
            }

            LASTFM_HOST -> {
                val token = uri.getQueryParameter("token")
                complete(AccountEvent.LastFmConnected, AccountEvent.LastFmFailed) {
                    token != null && lastFm.completeAuthorization(token)
                }
                true
            }

            else -> {
                false
            }
        }
    }

    private fun complete(
        success: AccountEvent,
        failure: AccountEvent,
        block: suspend () -> Boolean,
    ) {
        scope.launch {
            val ok = runCatching { block() }.getOrDefault(false)
            mutableEvents.emit(if (ok) success else failure)
        }
    }

    companion object {
        const val SCHEME = "lumen"
        const val SPOTIFY_HOST = "spotify-callback"
        const val LASTFM_HOST = "lastfm-callback"
        private const val BUFFER = 4
    }
}
