package com.lumen.music.data.importer

import com.lumen.music.data.account.spotify.SpotifyLinks
import com.lumen.music.data.local.db.ImportJobDao
import com.lumen.music.data.local.db.ImportJobEntity
import com.lumen.music.domain.model.ExternalPlaylist
import com.lumen.music.domain.model.ImportProgress
import com.lumen.music.domain.model.ImportState
import com.lumen.music.domain.model.Playlist
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.model.UnmatchedTrack
import com.lumen.music.domain.usecase.MatchTarget
import com.lumen.music.domain.usecase.TrackMatch
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.IOException
import java.time.Clock

class ImportUnsupportedException : IOException("This link can't be imported")

enum class ImportProvider(
    val label: String,
) {
    Spotify("Spotify"),
    Native("Lumen"),
}

@Serializable
private data class UnmatchedDto(
    val title: String,
    val artist: String,
)

interface ImportLibrary {
    suspend fun createPlaylist(
        title: String,
        description: String?,
    ): String

    suspend fun add(
        playlistId: String,
        tracks: List<Track>,
    )
}

class PlaylistImporter(
    private val jobs: ImportJobDao,
    private val library: ImportLibrary,
    private val external: suspend (String) -> ExternalPlaylist?,
    private val native: suspend (String) -> Playlist?,
    private val canImportNative: (String) -> Boolean,
    private val match: suspend (MatchTarget) -> TrackMatch?,
    private val clock: Clock,
) {
    fun provider(url: String): ImportProvider? =
        when {
            SpotifyLinks.parse(url) != null -> ImportProvider.Spotify
            canImportNative(url) -> ImportProvider.Native
            else -> null
        }

    suspend fun create(
        id: String,
        url: String,
    ): ImportJobEntity {
        val provider = provider(url) ?: throw ImportUnsupportedException()
        val job =
            ImportJobEntity(
                id = id,
                sourceUrl = url.trim(),
                provider = provider.name,
                title = null,
                playlistId = null,
                state = ImportState.Queued.name,
                total = 0,
                matched = 0,
                processed = 0,
                unmatchedJson = "[]",
                error = null,
                createdAt = clock.millis(),
            )
        jobs.upsert(job)
        return job
    }

    suspend fun run(
        id: String,
        onProgress: suspend (ImportProgress) -> Unit = {},
    ): ImportProgress {
        val job = jobs.get(id) ?: throw ImportUnsupportedException()
        if (job.state == ImportState.Done.name) return progressOf(job)
        val running = job.copy(state = ImportState.Running.name, error = null)
        jobs.upsert(running)
        return try {
            val done =
                when (ImportProvider.valueOf(running.provider)) {
                    ImportProvider.Spotify -> importExternal(running, onProgress)
                    ImportProvider.Native -> importNative(running)
                }
            jobs.upsert(done)
            progressOf(done).also { onProgress(it) }
        } catch (error: IOException) {
            val failed = (jobs.get(id) ?: running).copy(state = ImportState.Failed.name, error = error.message ?: "error")
            jobs.upsert(failed)
            progressOf(failed)
        }
    }

    private suspend fun importExternal(
        job: ImportJobEntity,
        onProgress: suspend (ImportProgress) -> Unit,
    ): ImportJobEntity {
        val source = external(job.sourceUrl) ?: throw ImportUnsupportedException()
        val total = source.tracks.size
        val playlistId = job.playlistId ?: library.createPlaylist(source.title.ifBlank { DEFAULT_TITLE }, source.description)
        var current = job.copy(title = source.title, playlistId = playlistId, total = total)
        jobs.upsert(current)
        val unmatched = ArrayList<UnmatchedTrack>()
        var matched = 0
        source.tracks.chunked(CHUNK).forEachIndexed { chunkIndex, chunk ->
            val found = ArrayList<Track>()
            chunk.forEach { target ->
                val hit = runCatching { match(target) }.onFailure { if (it is CancellationException) throw it }.getOrNull()
                if (hit != null) found += hit.track else unmatched += UnmatchedTrack(target.title, target.artists.joinToString(", "))
            }
            if (found.isNotEmpty()) library.add(playlistId, found)
            matched += found.size
            val processed = minOf(total, (chunkIndex + 1) * CHUNK)
            current = current.copy(processed = processed, matched = matched, unmatchedJson = encode(unmatched))
            jobs.upsert(current)
            onProgress(progressOf(current))
        }
        return current.copy(state = ImportState.Done.name, processed = total)
    }

    private suspend fun importNative(job: ImportJobEntity): ImportJobEntity {
        val source = native(job.sourceUrl) ?: throw ImportUnsupportedException()
        val tracks = source.tracks.filter { it.title.isNotBlank() }
        val playlistId = job.playlistId ?: library.createPlaylist(source.title.ifBlank { DEFAULT_TITLE }, source.description)
        library.add(playlistId, tracks)
        return job.copy(
            title = source.title,
            playlistId = playlistId,
            state = ImportState.Done.name,
            total = tracks.size,
            matched = tracks.size,
            processed = tracks.size,
        )
    }

    companion object {
        const val CHUNK = 10
        private const val DEFAULT_TITLE = "Imported playlist"
        private val json = Json { ignoreUnknownKeys = true }
        private val serializer = ListSerializer(UnmatchedDto.serializer())

        fun encode(list: List<UnmatchedTrack>): String = json.encodeToString(serializer, list.map { UnmatchedDto(it.title, it.artist) })

        fun decode(text: String): List<UnmatchedTrack> =
            runCatching { json.decodeFromString(serializer, text) }.getOrDefault(emptyList()).map { UnmatchedTrack(it.title, it.artist) }

        fun progressOf(job: ImportJobEntity): ImportProgress =
            ImportProgress(
                id = job.id,
                title = job.title,
                state = runCatching { ImportState.valueOf(job.state) }.getOrDefault(ImportState.Failed),
                total = job.total,
                processed = job.processed,
                matched = job.matched,
                playlistId = job.playlistId,
                unmatched = decode(job.unmatchedJson),
                error = job.error,
            )
    }
}
