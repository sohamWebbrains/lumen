package com.lumen.music.domain.usecase

import com.lumen.music.data.repository.CatalogRepository
import com.lumen.music.data.repository.catching
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.text.TextNormalizer

fun interface SimilarMusic {
    suspend fun after(
        seed: Track,
        queue: List<Track>,
    ): List<Track>
}

class SimilarMusicUseCase(
    private val radio: suspend (Track) -> List<Track>,
    private val artistTracks: suspend (Track) -> List<Track>,
    private val genreTracks: suspend (Track) -> List<Track>,
    private val isEnabled: (Track) -> Boolean,
    private val withoutHidden: suspend (List<Track>) -> List<Track>,
) : SimilarMusic {
    override suspend fun after(
        seed: Track,
        queue: List<Track>,
    ): List<Track> {
        val queued = (queue + seed).map(::signature).toSet()
        val queuedKeys = (queue + seed).map { it.key }.toSet()
        var found = emptyList<Track>()
        for (source in listOf(radio, genreTracks, artistTracks)) {
            if (found.size >= BATCH) break
            val more = catching { source(seed) }.getOrDefault(emptyList())
            val fresh =
                withoutHidden(more.filter { it.key !in queuedKeys && signature(it) !in queued && isEnabled(it) })
            found = CatalogRepository.dedupTracks(found + fresh)
        }
        return found.take(BATCH)
    }

    private fun signature(track: Track): String = TextNormalizer.dedupKey(track.title, track.artist.name)

    companion object {
        const val BATCH = 20
    }
}
