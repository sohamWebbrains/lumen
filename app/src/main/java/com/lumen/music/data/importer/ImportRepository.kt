package com.lumen.music.data.importer

import com.lumen.music.data.account.spotify.SpotifyClient
import com.lumen.music.data.account.spotify.SpotifyLinks
import com.lumen.music.data.local.db.ImportJobDao
import com.lumen.music.domain.model.ExternalPlaylistSummary
import com.lumen.music.domain.model.ImportProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import java.util.UUID

enum class ImportReadiness {
    Ready,
    Unsupported,
    SpotifyNotConfigured,
    SpotifyNeedsConnect,
}

class ImportRepository(
    private val importer: PlaylistImporter,
    private val jobs: ImportJobDao,
    private val spotify: SpotifyClient,
    private val spotifyConnected: () -> Boolean,
    private val spotifyAppAccess: Boolean,
    private val schedule: (String) -> Unit,
) {
    fun readiness(url: String): ImportReadiness {
        if (url.isBlank()) return ImportReadiness.Unsupported
        return when (importer.provider(url)) {
            null -> ImportReadiness.Unsupported
            ImportProvider.Native -> ImportReadiness.Ready
            ImportProvider.Spotify -> spotifyReadiness()
        }
    }

    fun isSpotifyLink(url: String): Boolean = SpotifyLinks.parse(url) != null

    suspend fun start(url: String): String {
        val id = UUID.randomUUID().toString()
        importer.create(id, url)
        schedule(id)
        return id
    }

    suspend fun spotifyPlaylists(): List<ExternalPlaylistSummary> =
        if (spotify.isConfigured &&
            spotifyConnected()
        ) {
            spotify.myPlaylists()
        } else {
            emptyList()
        }

    fun observe(id: String): Flow<ImportProgress> = jobs.observe(id).filterNotNull().map(PlaylistImporter::progressOf)

    private fun spotifyReadiness(): ImportReadiness =
        when {
            !spotify.isConfigured -> ImportReadiness.SpotifyNotConfigured
            spotifyConnected() || spotifyAppAccess -> ImportReadiness.Ready
            else -> ImportReadiness.SpotifyNeedsConnect
        }
}
