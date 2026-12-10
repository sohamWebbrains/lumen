package com.lumen.music.data.source.fixture

import com.lumen.music.domain.model.Album
import com.lumen.music.domain.model.AlbumRef
import com.lumen.music.domain.model.Artist
import com.lumen.music.domain.model.ArtistRef
import com.lumen.music.domain.model.Artwork
import com.lumen.music.domain.model.ContentKey
import com.lumen.music.domain.model.License
import com.lumen.music.domain.model.LyricLine
import com.lumen.music.domain.model.Lyrics
import com.lumen.music.domain.model.Playlist
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.model.TrackCredits
import com.lumen.music.domain.model.TrackKey
import java.time.LocalDate

object FixtureCatalog {
    private val CcBy = License("CC BY 4.0", "https://creativecommons.org/licenses/by/4.0/")
    private val CcBySa = License("CC BY-SA 4.0", "https://creativecommons.org/licenses/by-sa/4.0/")

    private fun key(id: String) = ContentKey.of(SourceId.FIXTURE, id)

    private fun slug(value: String) = value.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')

    private fun artistRef(name: String) = ArtistRef(key("artist-${slug(name)}"), name)

    private fun albumRef(title: String) = AlbumRef(key("album-${slug(title)}"), title)

    private fun duration(text: String): Long {
        val (minutes, seconds) = text.split(':').map { it.toLong() }
        return (minutes * 60 + seconds) * 1000
    }

    private fun track(
        title: String,
        artist: String,
        length: String,
        display: SourceId = SourceId.JAMENDO,
        album: String? = null,
        genre: String = "Ambient",
        plays: Long = 120_000,
    ) = Track(
        key = TrackKey.of(SourceId.FIXTURE, slug(title)),
        source = display,
        title = title,
        artist = artistRef(artist),
        album = album?.let(::albumRef),
        durationMs = duration(length),
        artwork = Artwork.None,
        genre = genre,
        playCount = plays,
        license = if (display == SourceId.JAMENDO) CcBy else null,
        shareUrl = "https://lumen.invalid/track/${slug(title)}",
        releaseDate = LocalDate.of(2026, 8, 14),
    )

    private const val AMBER_FOLD = "The Amber Fold"

    val ApricotReceiver =
        track("Apricot Receiver", "Iona Veyl", "3:48", album = AMBER_FOLD, genre = "Lo-fi", plays = 1_240_000).copy(
            license = CcBySa,
            credits = TrackCredits(writtenBy = listOf("Iona Veyl", "Senn Tavi"), producedBy = listOf("Maro Venn")),
        )

    val AmberFoldTracks =
        listOf(
            ApricotReceiver,
            track("Folded Weather", "Iona Veyl", "3:36", album = AMBER_FOLD, genre = "Lo-fi"),
            track("Amber Latitude", "Iona Veyl", "4:06", album = AMBER_FOLD, genre = "Lo-fi"),
            track("Ochre Dialtone", "Iona Veyl", "2:43", album = AMBER_FOLD, genre = "Lo-fi"),
            track("Pollen Voltage", "Iona Veyl", "4:15", album = AMBER_FOLD, genre = "Lo-fi"),
            track("Sleeve of Light", "Iona Veyl", "3:18", album = AMBER_FOLD, genre = "Lo-fi"),
        )

    val WireGardenEtude = track("Wire Garden Etude", "Iona Veyl", "2:55", album = "Wire Garden", genre = "Ambient")
    val PeachGeometry = track("Peach Geometry I", "Iona Veyl", "4:13", album = "Peach Geometry", genre = "Electronic")

    val AfterglowTracks =
        listOf(
            ApricotReceiver,
            track("Silt in Stereo", "Senn Tavi", "3:16", genre = "Chill"),
            track("Glass Meridian", "Maro Venn", "4:02", display = SourceId.AUDIUS, genre = "Electronic"),
            track("Quiet Antenna", "Orris Fern", "2:59", genre = "Ambient"),
            track("Lantern Lattice", "Cato Vell", "4:12", display = SourceId.AUDIUS, genre = "Indie"),
        )

    val MidnightTracks =
        listOf(
            track("Mica at Midnight", "Mica Oru", "3:41", genre = "Lo-fi", plays = 880_000),
            track("Midnight Filament", "Nella Sora", "3:27", display = SourceId.AUDIUS, genre = "Electronic"),
            track("Midnight in Silt", "Senn Tavi", "4:01", genre = "Chill"),
        )

    val FreshTracks =
        listOf(
            track("Cinder Hours", "Moth Vale", "3:33", display = SourceId.AUDIUS, genre = "Indie"),
            track("Petal Frequency", "Mica Oru", "3:05", genre = "Electronic"),
            track("Tidal Syntax", "Maro Venn", "4:20", display = SourceId.AUDIUS, genre = "Electronic"),
            track("Hollow Prism", "Orris Fern", "3:52", genre = "Ambient"),
            track("Low Sun Club", "Senn Tavi", "3:11", genre = "House"),
            track("Dune Register", "Moth Vale", "2:58", display = SourceId.AUDIUS, genre = "World"),
        )

    val Trending: List<Track> =
        (listOf(ApricotReceiver, AfterglowTracks[2]) + MidnightTracks + FreshTracks + AfterglowTracks.drop(1) + AmberFoldTracks.drop(1))
            .distinctBy { it.key }

    val OpalRelay = track("Opal Relay", "Moth Vale", "3:24", display = SourceId.AUDIUS, genre = "Lo-fi")

    val AllTracks: List<Track> = (Trending + WireGardenEtude + PeachGeometry + OpalRelay).distinctBy { it.key }

    val Artists: List<Artist> =
        listOf(
            "Iona Veyl" to "Iona folds field recordings into warm, looping synths. Her first sketches began on a coastal night train.",
            "Maro Venn" to "Glass synths and patient drums.",
            "Senn Tavi" to "Low-tide house and silt-colored chords.",
            "Mica Oru" to "Midnight songs for slow trains.",
            "Moth Vale" to "Cinder pop from a lantern-lit attic.",
            "Orris Fern" to "Quiet antennae, hollow prisms, long evenings.",
            "Nella Sora" to "Filament-thin electronics.",
            "Cato Vell" to "Lattice guitars and warm tape.",
        ).mapIndexed { index, (name, bio) ->
            Artist(
                key = artistRef(name).key,
                source = if (index % 2 == 0) SourceId.JAMENDO else SourceId.AUDIUS,
                name = name,
                avatar = Artwork.None,
                cover = null,
                followers = 1_200_000L / (index + 1),
                bio = bio,
            )
        }

    val Albums: List<Album> =
        listOf(
            Album(
                albumRef(AMBER_FOLD).key,
                SourceId.JAMENDO,
                AMBER_FOLD,
                artistRef("Iona Veyl"),
                Artwork.None,
                LocalDate.of(2026, 8, 14),
                AmberFoldTracks,
            ),
            Album(
                albumRef("Wire Garden").key,
                SourceId.JAMENDO,
                "Wire Garden",
                artistRef("Iona Veyl"),
                Artwork.None,
                LocalDate.of(2025, 5, 2),
                listOf(WireGardenEtude),
            ),
            Album(
                albumRef("Peach Geometry").key,
                SourceId.JAMENDO,
                "Peach Geometry",
                artistRef("Iona Veyl"),
                Artwork.None,
                LocalDate.of(2024, 10, 9),
                listOf(PeachGeometry),
            ),
        )

    val Playlists: List<Playlist> =
        listOf(
            Playlist(
                key("playlist-afterglow-index"),
                SourceId.AUDIUS,
                "Afterglow Index",
                "Orris Fern",
                Artwork.None,
                null,
                AfterglowTracks,
                36,
            ),
            Playlist(
                key("playlist-midnight-silicate"),
                SourceId.AUDIUS,
                "Midnight Silicate",
                "Maro Venn",
                Artwork.None,
                null,
                MidnightTracks,
            ),
            Playlist(key("playlist-violet-current"), SourceId.JAMENDO, "Violet Current", "Lumen", Artwork.None, null, FreshTracks),
            Playlist(
                key("playlist-silt-atlas"),
                SourceId.JAMENDO,
                "Silt Atlas",
                "Senn Tavi",
                Artwork.None,
                null,
                AfterglowTracks.reversed(),
            ),
            Playlist(
                key("playlist-lo-fi-nights"),
                SourceId.AUDIUS,
                "Lo-Fi Nights",
                "Lumen",
                Artwork.None,
                null,
                AmberFoldTracks + MidnightTracks,
            ),
            Playlist(
                key("playlist-low-sun-club"),
                SourceId.JAMENDO,
                "Low Sun Club",
                "Senn Tavi",
                Artwork.None,
                "Lo-fi loops for golden hours.",
                AmberFoldTracks,
                32,
            ),
            Playlist(
                key("playlist-dune-register"),
                SourceId.AUDIUS,
                "Dune Register",
                "Moth Vale",
                Artwork.None,
                "Warm lo-fi from the dunes.",
                FreshTracks,
                28,
            ),
        )

    val ApricotLyrics =
        Lyrics(
            lines =
                listOf(
                    LyricLine(12_000, "Paper boats of amber"),
                    LyricLine(16_500, "turn under the rain."),
                    LyricLine(24_000, "I fold the evening"),
                    LyricLine(28_500, "into a copper wave."),
                    LyricLine(36_000, "Send it through the glass,"),
                    LyricLine(40_500, "past the sleeping quay."),
                    LyricLine(48_000, "A small light answers"),
                    LyricLine(52_500, "in a color meant for me."),
                ),
            synced = true,
            provider = "Fixture",
        )
}
