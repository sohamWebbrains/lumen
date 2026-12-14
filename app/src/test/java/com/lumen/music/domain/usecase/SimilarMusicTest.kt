package com.lumen.music.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.io.IOException

class SimilarMusicTest {
    private val seed = testTrack(SourceId.AUDIUS, "seed", title = "Believer", artist = "Nova")
    private val genre = tracks("genre", 30)
    private val artist = tracks("artist", 5)

    private fun tracks(
        prefix: String,
        count: Int,
        source: SourceId = SourceId.AUDIUS,
    ) = List(count) { testTrack(source, "$prefix$it") }

    private fun similar(
        radio: suspend (Track) -> List<Track> = { emptyList() },
        genreTracks: suspend (Track) -> List<Track> = { genre },
        disabled: SourceId? = null,
        hidden: Set<Track> = emptySet(),
    ) = SimilarMusicUseCase(
        radio = radio,
        artistTracks = { artist },
        genreTracks = genreTracks,
        isEnabled = { it.source != disabled },
        withoutHidden = { found -> found.filterNot { it in hidden } },
    )

    @Test
    fun given_fullRadio_when_queueEnds_then_addsTwentyFromItAlone() =
        runTest {
            val radio = tracks("radio", 25)

            assertThat(similar(radio = { radio }, genreTracks = { error("not needed") }).after(seed, emptyList())).isEqualTo(radio.take(20))
        }

    @Test
    fun given_shortRadio_when_queueEnds_then_genreFillsTheRest() =
        runTest {
            val radio = tracks("radio", 3)

            val next = similar(radio = { radio }).after(seed, emptyList())

            assertThat(next).hasSize(20)
            assertThat(next.take(3)).isEqualTo(radio)
            assertThat(next.drop(3)).isEqualTo(genre.take(17))
        }

    @Test
    fun given_radioAndGenreFail_when_queueEnds_then_usesTheArtist() =
        runTest {
            val next = similar(radio = { throw IOException() }, genreTracks = { throw IOException() }).after(seed, emptyList())

            assertThat(next).isEqualTo(artist)
        }

    @Test
    fun given_queuedHiddenAndDisabledTracks_when_queueEnds_then_theyAreLeftOut() =
        runTest {
            val sameSong = testTrack(SourceId.YTMUSIC, "copy", title = "Believer", artist = "Nova")
            val off = testTrack(SourceId.SAAVN, "off")
            val good = testTrack(SourceId.YTMUSIC, "good")
            val radio = listOf(seed, sameSong, genre[0], genre[1], off, good)

            val next =
                similar(radio = { radio }, genreTracks = { emptyList() }, disabled = SourceId.SAAVN, hidden = setOf(genre[1]))
                    .after(seed, listOf(genre[0]))

            assertThat(next).isEqualTo(listOf(good) + artist)
        }
}
