package com.lumen.music.data.source.fixture

import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.repository.GenreCatalog
import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.domain.model.SourceId
import kotlinx.coroutines.test.runTest
import org.junit.Test

class FixtureMusicSourceTest {
    private val source = FixtureMusicSource()

    @Test
    fun given_fixture_when_trending_then_servesReferenceContent() =
        runTest {
            val trending = source.trending(0)

            assertThat(trending.first().title).isEqualTo("Apricot Receiver")
            assertThat(trending.first().artist.name).isEqualTo("Iona Veyl")
            assertThat(
                trending.map { it.title },
            ).containsAtLeast("Glass Meridian", "Mica at Midnight", "Hollow Prism", "Dune Register", "Low Sun Club")
            assertThat(trending.all { it.key.source == SourceId.FIXTURE }).isTrue()
        }

    @Test
    fun given_midnightQuery_when_searching_then_matchesReferenceResults() =
        runTest {
            assertThat(source.search("midnight", 0).map { it.title })
                .containsExactly("Mica at Midnight", "Midnight Filament", "Midnight in Silt")
                .inOrder()
            assertThat(source.searchPlaylists("midnight", 0).single().title).isEqualTo("Midnight Silicate")
            assertThat(source.searchArtists("mica", 0).single().name).isEqualTo("Mica Oru")
        }

    @Test
    fun given_ionaVeyl_when_loadingArtistAlbumAndPlaylist_then_matchesReferenceScreens() =
        runTest {
            val iona = source.searchArtists("iona", 0).single()
            val rawId = iona.key.substringAfter(':')
            val album = source.searchAlbums("amber fold", 0).single()
            val playlist = source.searchPlaylists("afterglow", 0).single()

            assertThat(source.artist(rawId)?.bio).startsWith("Iona folds field recordings")
            assertThat(source.artistTracks(rawId, 0).first().title).isEqualTo("Apricot Receiver")
            assertThat(
                source.artistAlbums(rawId, 0).map { it.title },
            ).containsExactly("The Amber Fold", "Wire Garden", "Peach Geometry").inOrder()
            assertThat(album.tracks.map { it.title })
                .containsExactly(
                    "Apricot Receiver",
                    "Folded Weather",
                    "Amber Latitude",
                    "Ochre Dialtone",
                    "Pollen Voltage",
                    "Sleeve of Light",
                ).inOrder()
            assertThat(album.releaseDate.toString()).isEqualTo("2026-08-14")
            assertThat(playlist.owner).isEqualTo("Orris Fern")
            assertThat(playlist.trackCount).isEqualTo(36)
            assertThat(
                source.relatedArtists(rawId).map { it.name },
            ).containsExactly("Maro Venn", "Senn Tavi", "Mica Oru", "Moth Vale").inOrder()
        }

    @Test
    fun given_apricotReceiver_when_lyrics_then_returnsSyncedReferenceLyrics() =
        runTest {
            val lyrics = source.lyrics(FixtureCatalog.ApricotReceiver)

            assertThat(lyrics?.synced).isTrue()
            assertThat(lyrics?.lines?.get(2)?.text).isEqualTo("I fold the evening")
            assertThat(source.lyrics(FixtureCatalog.PeachGeometry)).isNull()
            assertThat(source.streamUri(FixtureCatalog.ApricotReceiver, AudioQuality.High)).isNull()
        }

    @Test
    fun given_genre_when_trendingByGenre_then_filtersByGenreTitle() =
        runTest {
            val lofi = source.trendingByGenre(GenreCatalog.Genres.first { it.id == "lofi" }, 0)

            assertThat(lofi).isNotEmpty()
            assertThat(lofi.all { it.genre == "Lo-fi" }).isTrue()
        }
}
