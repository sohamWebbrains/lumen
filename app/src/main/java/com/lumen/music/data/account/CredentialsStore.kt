package com.lumen.music.data.account

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import androidx.core.content.edit
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

interface SecretCipher {
    fun encrypt(
        plain: ByteArray,
        context: ByteArray,
    ): ByteArray

    fun decrypt(
        sealed: ByteArray,
        context: ByteArray,
    ): ByteArray
}

class TinkSecretCipher(
    context: Context,
) : SecretCipher {
    private val aead: Aead by lazy {
        AeadConfig.register()
        AndroidKeysetManager
            .Builder()
            .withSharedPref(context, KEYSET_NAME, KEYSET_PREFS)
            .withKeyTemplate(KeyTemplates.get("AES256_GCM"))
            .withMasterKeyUri(MASTER_KEY_URI)
            .build()
            .keysetHandle
            .getPrimitive(RegistryConfiguration.get(), Aead::class.java)
    }

    override fun encrypt(
        plain: ByteArray,
        context: ByteArray,
    ): ByteArray = aead.encrypt(plain, context)

    override fun decrypt(
        sealed: ByteArray,
        context: ByteArray,
    ): ByteArray = aead.decrypt(sealed, context)

    private companion object {
        const val KEYSET_NAME = "lumen_credentials_keyset"
        const val KEYSET_PREFS = "lumen_credentials_keys"
        const val MASTER_KEY_URI = "android-keystore://lumen_credentials_master"
    }
}

@Serializable
data class SpotifyToken(
    val accessToken: String,
    val refreshToken: String?,
    val expiresAtMs: Long,
    val userName: String? = null,
)

@Serializable
data class LastFmSession(
    val key: String,
    val userName: String,
)

data class ConnectedServices(
    val spotifyUser: String? = null,
    val spotifyConnected: Boolean = false,
    val lastFmUser: String? = null,
) {
    val lastFmConnected: Boolean get() = lastFmUser != null
}

@Suppress("TooManyFunctions")
class CredentialsStore(
    private val prefs: SharedPreferences,
    private val cipher: SecretCipher,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val mutableStatus = MutableStateFlow(readStatus())
    val status: StateFlow<ConnectedServices> = mutableStatus.asStateFlow()

    fun spotify(): SpotifyToken? = read(SPOTIFY)?.let { runCatching { json.decodeFromString<SpotifyToken>(it) }.getOrNull() }

    fun saveSpotify(token: SpotifyToken) {
        write(SPOTIFY, json.encodeToString(SpotifyToken.serializer(), token))
        refresh()
    }

    fun clearSpotify() {
        prefs.edit { remove(SPOTIFY) }
        refresh()
    }

    fun lastFm(): LastFmSession? = read(LASTFM)?.let { runCatching { json.decodeFromString<LastFmSession>(it) }.getOrNull() }

    fun saveLastFm(session: LastFmSession) {
        write(LASTFM, json.encodeToString(LastFmSession.serializer(), session))
        refresh()
    }

    fun clearLastFm() {
        prefs.edit { remove(LASTFM) }
        refresh()
    }

    fun putPending(
        name: String,
        value: String,
    ) {
        write(PENDING + name, value)
    }

    fun takePending(name: String): String? {
        val value = read(PENDING + name)
        prefs.edit { remove(PENDING + name) }
        return value
    }

    private fun refresh() {
        mutableStatus.value = readStatus()
    }

    private fun readStatus(): ConnectedServices {
        val spotify = spotify()
        return ConnectedServices(
            spotifyUser = spotify?.userName,
            spotifyConnected = spotify?.refreshToken != null,
            lastFmUser = lastFm()?.userName,
        )
    }

    private fun write(
        name: String,
        value: String,
    ) {
        val sealed = cipher.encrypt(value.toByteArray(Charsets.UTF_8), name.toByteArray(Charsets.UTF_8))
        prefs.edit { putString(name, Base64.encodeToString(sealed, Base64.NO_WRAP)) }
    }

    private fun read(name: String): String? {
        val stored = prefs.getString(name, null) ?: return null
        return runCatching {
            String(cipher.decrypt(Base64.decode(stored, Base64.NO_WRAP), name.toByteArray(Charsets.UTF_8)), Charsets.UTF_8)
        }.getOrNull()
    }

    companion object {
        const val PREFS_NAME = "lumen_credentials"
        private const val SPOTIFY = "spotify"
        private const val LASTFM = "lastfm"
        private const val PENDING = "pending_"
    }
}
