package com.lumen.music.domain.usecase

import com.lumen.music.data.repository.CatalogRepository
import com.lumen.music.data.repository.catching
import com.lumen.music.domain.model.Track
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

fun interface SimilarTracksProvider {
    suspend fun similar(
        artist: String,
        title: String,
    ): List<MatchTarget>
}

class TrackRadio(
    private val sourceRadio: suspend (Track) -> List<Track>,
    private val similarTracks: SimilarTracksProvider,
    private val matcher: TrackMatcher,
    private val withoutHidden: suspend (List<Track>) -> List<Track>,
) {
    suspend fun from(seed: Track): List<Track> =
        catching { sourceRadio(seed) }
            .getOrDefault(emptyList())
            .ifEmpty { fromSimilar(seed) }

    private suspend fun fromSimilar(seed: Track): List<Track> {
        val artist = TrackMatchScorer.splitArtists(seed.artist.name).firstOrNull() ?: return emptyList()
        val targets = catching { similarTracks.similar(artist, seed.title) }.getOrDefault(emptyList()).take(MAX_TRACKS)
        val permits = Semaphore(PARALLEL_MATCHES)
        val found =
            coroutineScope {
                targets
                    .map { target -> async { permits.withPermit { catching { matcher.match(target) }.getOrNull()?.track } } }
                    .awaitAll()
                    .filterNotNull()
            }
        return withoutHidden(CatalogRepository.dedupTracks(found).filterNot { it.key == seed.key })
    }

    companion object {
        const val MAX_TRACKS = 20
        private const val PARALLEL_MATCHES = 4
    }
}
