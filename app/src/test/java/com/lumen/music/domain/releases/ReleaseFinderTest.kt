package com.lumen.music.domain.releases

import com.google.common.truth.Truth.assertThat
import com.lumen.music.domain.model.Album
import com.lumen.music.domain.model.AlbumRef
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.model.UpdateKind
import com.lumen.music.domain.model.UpdateTarget
import com.lumen.music.domain.model.UpdateTargetKind
import com.lumen.music.testutil.testAlbum
import com.lumen.music.testutil.testTrack
import org.junit.Test
import java.time.LocalDate

class ReleaseFinderTest {
    private val today = LocalDate.parse("2026-12-14")

    private fun album(
        id: String,
        date: String? = null,
        trackCount: Int? = null,
        tracks: List<Track> = emptyList(),
    ): Album =
        testAlbum(SourceId.JAMENDO, id).copy(releaseDate = date?.let(LocalDate::parse), tracks = tracks).let {
            if (trackCount == null) it else it.copy(trackCount = trackCount)
        }

    private fun single(
        id: String,
        date: String? = null,
        album: AlbumRef? = null,
    ) = testTrack(SourceId.JAMENDO, id).copy(releaseDate = date?.let(LocalDate::parse), album = album)

    private fun candidates(
        albums: List<Album> = emptyList(),
        singles: List<Track> = emptyList(),
    ) = ReleaseFinder.candidates(ARTIST, albums, singles)

    private fun announced(
        candidates: List<ReleaseCandidate>,
        known: Set<String> = emptySet(),
        firstCheck: Boolean = false,
    ) = ReleaseFinder.announce(candidates, known, firstCheck, today).map { it.title }

    @Test
    fun given_singleFromTheSameAlbum_when_listed_then_onlyTheAlbumCounts() {
        val inside = single("inside")
        val linked = single("linked", album = AlbumRef("jamendo:two", "Album two"))
        val sameTitle = single("other").copy(title = "ALBUM one")

        val found =
            candidates(listOf(album("one", tracks = listOf(inside)), album("two")), listOf(inside, linked, sameTitle, single("loose")))

        assertThat(found.map { it.title }).containsExactly("Album one", "Album two", "Track loose").inOrder()
        assertThat(found.last().target).isEqualTo(UpdateTarget(UpdateTargetKind.Artist, ARTIST))
    }

    @Test
    fun given_looseSingleWithAlbumLink_when_listed_then_opensThatAlbum() {
        val found = candidates(singles = listOf(single("a", album = AlbumRef("jamendo:ep", "EP")))).single()

        assertThat(found.kind).isEqualTo(UpdateKind.Single)
        assertThat(found.target).isEqualTo(UpdateTarget(UpdateTargetKind.Album, "jamendo:ep"))
    }

    @Test
    fun given_oneTrackAlbum_when_listed_then_calledASingle() {
        val found = candidates(listOf(album("solo", trackCount = 1), album("full", trackCount = 9)))

        assertThat(found.map { it.kind }).containsExactly(UpdateKind.Single, UpdateKind.Album).inOrder()
    }

    @Test
    fun given_firstCheck_when_announced_then_onlyNewestWithARecentExactDate() {
        val found =
            candidates(
                listOf(album("old", "2026-03-04"), album("yearOnly", "2026-01-01"), album("undated"), album("a", "2026-12-01")),
                listOf(single("b", "2026-12-10")),
            )

        assertThat(announced(found, firstCheck = true)).containsExactly("Track b")
    }

    @Test
    fun given_laterCheck_when_announced_then_skipsKnownAndBackCatalogue() {
        val found =
            candidates(
                listOf(
                    album("known", "2026-12-01"),
                    album("reissue", "2012-05-05"),
                    album("lastYear", "2024-01-01"),
                    album("yearOnly", "2026-01-01"),
                    album("undated"),
                    album("fresh", "2026-12-12"),
                ),
            )

        assertThat(announced(found, known = setOf("album/jamendo:known")))
            .containsExactly("Album fresh", "Album yearOnly", "Album undated")
            .inOrder()
    }

    @Test
    fun given_manyNewReleases_when_announced_then_cappedPerArtist() {
        val found = candidates(List(8) { album("n$it", "2026-12-0${it + 1}") })

        assertThat(announced(found)).containsExactly("Album n7", "Album n6", "Album n5").inOrder()
    }

    @Test
    fun given_encodedTargets_when_decoded_then_roundTripsAndRejectsJunk() {
        val target = UpdateTarget(UpdateTargetKind.Playlist, "ytmusic:PL/with/slash")

        assertThat(UpdateTarget.decode(target.encoded)).isEqualTo(target)
        assertThat(UpdateTarget.decode(null)).isNull()
        assertThat(UpdateTarget.decode("album/")).isNull()
        assertThat(UpdateTarget.decode("queue/x")).isNull()
        assertThat(UpdateTarget.decode("album")).isNull()
    }

    private companion object {
        const val ARTIST = "jamendo:iona"
    }
}
