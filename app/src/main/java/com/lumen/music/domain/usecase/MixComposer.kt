package com.lumen.music.domain.usecase

import com.lumen.music.data.repository.CatalogRepository
import com.lumen.music.domain.model.Genre
import com.lumen.music.domain.model.Mix
import com.lumen.music.domain.model.Track
import java.time.LocalDate
import kotlin.math.roundToInt
import kotlin.random.Random

object MixComposer {
    private const val PERSONAL_SHARE = 0.4f
    private const val SEED_PRIME = 31L

    fun seed(
        date: LocalDate,
        mixId: String,
    ): Long = date.toEpochDay() * SEED_PRIME + mixId.hashCode()

    fun pairGenres(
        ranked: List<Genre>,
        all: List<Genre>,
        neighbours: (Genre) -> List<Genre>,
        count: Int = Mix.DAILY_COUNT,
    ): List<List<Genre>> {
        val seeds = ranked.distinctBy { it.id }
        val candidates = (seeds + seeds.flatMap(neighbours) + all).distinctBy { it.id }
        val used = HashSet<String>()
        val pairs = mutableListOf<List<Genre>>()
        for (primary in candidates) {
            if (pairs.size < count && used.add(primary.id)) {
                val near = neighbours(primary)
                val partner =
                    seeds.firstOrNull { it.id !in used && near.any { n -> n.id == it.id } }
                        ?: near.firstOrNull { it.id !in used }
                        ?: candidates.firstOrNull { it.id !in used }
                partner?.let { used += it.id }
                pairs += listOfNotNull(primary, partner)
            }
        }
        return pairs
    }

    fun composeDaily(
        personal: List<Track>,
        pool: List<Track>,
        seed: Long,
        hidden: Set<String> = emptySet(),
        size: Int = Mix.TRACKS_PER_MIX,
    ): List<Track> {
        val random = Random(seed)
        val mine = clean(personal, hidden).shuffled(random)
        val theirs = clean(pool, hidden).shuffled(random)
        val personalTarget = (size * PERSONAL_SHARE).roundToInt()
        val picked = mine.take(personalTarget)
        val pickedKeys = picked.mapTo(HashSet()) { it.key }
        val fresh = theirs.filter { it.key !in pickedKeys }.take(size - picked.size)
        val topUp = mine.drop(personalTarget).take(size - picked.size - fresh.size)
        return CatalogRepository.dedupTracks(picked + fresh + topUp).shuffled(random).take(size)
    }

    fun clean(
        tracks: List<Track>,
        hidden: Set<String>,
    ): List<Track> = CatalogRepository.dedupTracks(tracks.filterNot { it.key.value in hidden || it.title.isBlank() })
}
