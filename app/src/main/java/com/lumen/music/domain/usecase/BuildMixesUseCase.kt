package com.lumen.music.domain.usecase

import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.data.network.ConnectivityObserver
import com.lumen.music.data.repository.CatalogRepository
import com.lumen.music.data.repository.GenreCatalog
import com.lumen.music.data.repository.HistoryRepository
import com.lumen.music.data.repository.InterleavedPagingSource
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.data.repository.MixRepository
import com.lumen.music.data.repository.catching
import com.lumen.music.domain.model.CatalogResult
import com.lumen.music.domain.model.Genre
import com.lumen.music.domain.model.Mix
import com.lumen.music.domain.model.MixKind
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.text.TextNormalizer
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

fun interface SimilarArtistsProvider {
    suspend fun similar(artist: String): List<String>
}

@Singleton
class BuildMixesUseCase
    @Inject
    constructor(
        private val catalog: CatalogRepository,
        private val history: HistoryRepository,
        private val library: LibraryRepository,
        private val mixes: MixRepository,
        private val preferences: UserPreferencesRepository,
        private val genres: GenreCatalog,
        private val connectivity: ConnectivityObserver,
        private val clock: Clock,
        private val similarArtists: SimilarArtistsProvider = SimilarArtistsProvider { emptyList() },
    ) {
        private val lock = Mutex()

        suspend operator fun invoke(forceRefresh: Boolean = false): List<Mix> =
            lock.withLock {
                val date = mixes.today()
                val cached = cached(date)
                val online = connectivity.isOnline.value
                if (cached.isNotEmpty() && (!forceRefresh || !online)) return@withLock cached.playable()
                val built = build(date)
                if (online && built.catalogReached) {
                    mixes.save(
                        mixes = built.mixes.associate { it.id to it.tracks },
                        date = date,
                        genres = built.mixes.associate { mix -> mix.id to mix.genres.map { it.id } },
                    )
                }
                built.mixes.playable()
            }

        suspend fun cached(date: LocalDate = mixes.today()): List<Mix> {
            val genreIds = mixes.cachedGenres(date)
            return genreIds.keys
                .mapNotNull { id ->
                    val kind = Mix.kindOf(id) ?: return@mapNotNull null
                    val tracks = mixes.cached(id, date) ?: return@mapNotNull null
                    Mix(id, kind, Mix.numberOf(id), genres.byIds(genreIds[id].orEmpty()).sortedBy { genreIds[id]?.indexOf(it.id) }, tracks)
                }.sortedWith(MixOrder)
        }

        private suspend fun build(date: LocalDate): BuildResult =
            coroutineScope {
                val now = Instant.now(clock)
                val monthAgo = now.minus(MONTH)
                val hidden = library.hiddenKeys.first()
                val userGenres = rankedGenres(monthAgo)
                val personal = personalPool()
                val pairs = MixComposer.pairGenres(userGenres, genres.all, genres::neighbours)
                val daily =
                    pairs.mapIndexed { index, pair ->
                        async { dailyMix(index + 1, pair, personal, hidden, date) }
                    }
                val fresh = async { freshFinds(userGenres) }
                val newForYou = async { newForYou(userGenres) }
                val throwback = async { history.throwback(monthAgo, now.minus(FORTNIGHT), Mix.TRACKS_PER_MIX) }
                val onRepeat = async { history.topTracks(monthAgo, Mix.TRACKS_PER_MIX).map { it.track } }
                val similar = async { catching { similarMix(onRepeat.await(), hidden) }.getOrNull() }
                val dailyResults = daily.awaitAll()
                val freshResult = fresh.await()
                val newResult = newForYou.await()
                val seedGenres = userGenres.take(Mix.DAILY_COUNT)
                val built =
                    dailyResults.map { it.first } +
                        listOf(
                            Mix(
                                Mix.idOf(MixKind.FreshFinds),
                                MixKind.FreshFinds,
                                0,
                                seedGenres,
                                MixComposer.clean(freshResult.items, hidden).take(Mix.TRACKS_PER_MIX),
                            ),
                            Mix(
                                Mix.idOf(MixKind.NewForYou),
                                MixKind.NewForYou,
                                0,
                                seedGenres,
                                MixComposer.clean(newResult.items, hidden).take(Mix.TRACKS_PER_MIX),
                            ),
                            Mix(
                                Mix.idOf(MixKind.Throwback),
                                MixKind.Throwback,
                                0,
                                emptyList(),
                                MixComposer.clean(throwback.await(), hidden),
                            ),
                            Mix(Mix.idOf(MixKind.OnRepeat), MixKind.OnRepeat, 0, emptyList(), MixComposer.clean(onRepeat.await(), hidden)),
                        ) + listOfNotNull(similar.await())
                val reached = (dailyResults.map { it.second } + freshResult + newResult).any { !it.allFailed && !it.offline }
                BuildResult(built, reached)
            }

        private suspend fun rankedGenres(since: Instant): List<Genre> {
            val played = history.topGenres(since, GENRE_SCAN).mapNotNull { genres.match(it.genre) }
            val chosen = genres.byIds(preferences.current().selectedGenres)
            return (played + chosen).distinctBy { it.id }
        }

        private suspend fun personalPool(): List<Track> {
            val liked = library.likedTracks.first()
            val played = history.topTracks(Instant.EPOCH, PERSONAL_SCAN).map { it.track }
            return (liked + played).distinctBy { it.key }
        }

        private suspend fun dailyMix(
            number: Int,
            pair: List<Genre>,
            personal: List<Track>,
            hidden: Set<String>,
            date: LocalDate,
        ): Pair<Mix, CatalogResult<Track>> =
            coroutineScope {
                val ids = pair.mapTo(HashSet()) { it.id }
                val mine = personal.filter { genres.match(it.genre)?.id in ids }
                val results = pair.map { genre -> async { catalog.trendingByGenre(genre) } }.awaitAll()
                val pool = results.flatMap { it.items }
                val id = Mix.dailyId(number)
                val tracks = MixComposer.composeDaily(mine, pool, MixComposer.seed(date, id), hidden)
                val merged =
                    CatalogResult(
                        items = pool,
                        failedSources = results.flatMap { it.failedSources }.toSet(),
                        offline = results.any { it.offline },
                    )
                Mix(id, MixKind.Daily, number, pair, tracks) to merged
            }

        private suspend fun freshFinds(userGenres: List<Genre>): CatalogResult<Track> {
            val result = catalog.freshFinds()
            val ids = userGenres.mapTo(HashSet()) { it.id }
            val matching = result.items.filter { genres.match(it.genre)?.id in ids }
            return if (matching.size >= Mix.MIN_TRACKS) result.copy(items = matching) else result
        }

        private suspend fun newForYou(userGenres: List<Genre>): CatalogResult<Track> =
            coroutineScope {
                val followed = library.followedArtists.first().take(FOLLOWED_SCAN)
                val fromArtists = followed.map { artist -> async { catalog.artistTracks(artist.key) } }
                val releases = async { catalog.newReleases(userGenres.take(Mix.DAILY_COUNT)) }
                val artistResults = fromArtists.awaitAll()
                val releaseResult = releases.await()
                val newest =
                    artistResults
                        .flatMap { it.items }
                        .sortedByDescending { it.releaseDate ?: LocalDate.MIN }
                val all = artistResults + releaseResult
                CatalogResult(
                    items = CatalogRepository.dedupTracks(newest + releaseResult.items),
                    failedSources = all.flatMap { it.failedSources }.toSet(),
                    offline = all.any { it.offline },
                )
            }

        private suspend fun similarMix(
            top: List<Track>,
            hidden: Set<String>,
        ): Mix? {
            val seed = top.firstOrNull { it.artist.name.isNotBlank() } ?: return null
            val artist = TrackMatchScorer.splitArtists(seed.artist.name).firstOrNull() ?: return null
            val names = catching { similarArtists.similar(artist) }.getOrDefault(emptyList()).take(SIMILAR_ARTISTS)
            val sources = catalog.enabledSources()
            val fromArtists =
                if (names.isEmpty()) {
                    emptyList()
                } else {
                    coroutineScope {
                        names
                            .map { name ->
                                async {
                                    val wanted = TextNormalizer.normalize(name)
                                    catching { catalog.searchTracks(name, sources) }
                                        .getOrDefault(emptyList())
                                        .filter { TextNormalizer.normalize(it.artist.name).contains(wanted) }
                                        .take(PER_SIMILAR_ARTIST)
                                }
                            }.awaitAll()
                    }
                }
            val pool = InterleavedPagingSource.interleave(fromArtists).ifEmpty { catalog.radio(seed) }
            val tracks = MixComposer.clean(CatalogRepository.dedupTracks(pool), hidden).take(Mix.TRACKS_PER_MIX)
            return Mix(Mix.similarId(artist), MixKind.Similar, 0, emptyList(), tracks)
        }

        private fun List<Mix>.playable(): List<Mix> = filter { it.tracks.size >= Mix.MIN_TRACKS }

        private class BuildResult(
            val mixes: List<Mix>,
            val catalogReached: Boolean,
        )

        private companion object {
            val MONTH: Duration = Duration.ofDays(30)
            val FORTNIGHT: Duration = Duration.ofDays(14)
            const val GENRE_SCAN = 20
            const val PERSONAL_SCAN = 200
            const val FOLLOWED_SCAN = 8
            const val SIMILAR_ARTISTS = 8
            const val PER_SIMILAR_ARTIST = 4
            val MixOrder: Comparator<Mix> = compareBy<Mix>({ it.kind.ordinal }, { it.number })
        }
    }
