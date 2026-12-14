package com.lumen.music.data.export

import android.content.Context
import android.net.Uri
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.data.repository.SavedCollectionRepository
import com.lumen.music.domain.model.Track
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException
import java.time.Clock

@Serializable
data class ExportedTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val durationMs: Long,
    val link: String? = null,
)

@Serializable
data class ExportedPlaylist(
    val title: String,
    val description: String? = null,
    val tracks: List<ExportedTrack>,
)

@Serializable
data class ExportedArtist(
    val id: String,
    val name: String,
)

@Serializable
data class ExportedCollection(
    val id: String,
    val kind: String,
    val title: String,
    val subtitle: String? = null,
)

@Serializable
data class LibraryExport(
    val app: String = "Lumen",
    val formatVersion: Int = FORMAT_VERSION,
    val exportedAt: String,
    val likedSongs: List<ExportedTrack>,
    val playlists: List<ExportedPlaylist>,
    val followedArtists: List<ExportedArtist>,
    val savedCollections: List<ExportedCollection>,
) {
    companion object {
        const val FORMAT_VERSION = 1
    }
}

fun interface DocumentWriter {
    suspend fun write(
        target: Uri,
        text: String,
    )
}

class ContentDocumentWriter(
    private val context: Context,
    private val io: CoroutineDispatcher,
) : DocumentWriter {
    override suspend fun write(
        target: Uri,
        text: String,
    ) = withContext(io) {
        val stream = context.contentResolver.openOutputStream(target, MODE) ?: throw IOException("No output stream for the chosen file")
        stream.bufferedWriter().use { it.write(text) }
    }

    private companion object {
        const val MODE = "wt"
    }
}

class LibraryExporter(
    private val library: LibraryRepository,
    private val collections: SavedCollectionRepository,
    private val writer: DocumentWriter,
    private val clock: Clock,
) {
    private val json =
        Json {
            prettyPrint = true
            encodeDefaults = true
            explicitNulls = false
        }

    suspend fun export(target: Uri) = writer.write(target, json.encodeToString(LibraryExport.serializer(), snapshot()))

    suspend fun snapshot(): LibraryExport =
        LibraryExport(
            exportedAt = clock.instant().toString(),
            likedSongs = library.likedTracks.first().map(::exported),
            playlists =
                library.playlists
                    .first()
                    .mapNotNull { library.playlist(it.id).first() }
                    .map { ExportedPlaylist(it.title, it.description?.takeIf(String::isNotBlank), it.tracks.map(::exported)) },
            followedArtists = library.followedArtists.first().map { ExportedArtist(it.key, it.name) },
            savedCollections = collections.saved.first().map { ExportedCollection(it.key, it.kind.name, it.title, it.subtitle) },
        )

    private fun exported(track: Track) =
        ExportedTrack(
            id = track.key.value,
            title = track.title,
            artist = track.artist.name,
            album = track.album?.title,
            durationMs = track.durationMs,
            link = track.shareUrl,
        )
}
