package com.lumen.music.playback

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.domain.model.AlbumRef
import com.lumen.music.domain.model.Artwork
import com.lumen.music.domain.model.License
import com.lumen.music.domain.model.SourceId
import com.lumen.music.testutil.testTrack
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class MediaItemFactoryTest {
    private val track =
        testTrack(
            SourceId.JAMENDO,
            "2069449",
            title = "Cosmic Inspiration",
            artist = "ZaharVips",
            genre = "Electronic",
            durationMs = 130_000,
        ).copy(
            album = AlbumRef("jamendo:534717", "Future Bass"),
            artwork = Artwork("https://img/s", "https://img/m", "https://img/l", listOf("https://mirror")),
            playCount = 29_637,
            license = License("CC BY-NC-SA 3.0", "http://creativecommons.org/licenses/by-nc-sa/3.0/"),
            shareUrl = "https://www.jamendo.com/track/2069449",
            releaseDate = LocalDate.of(2023, 9, 26),
        )
    private val context = PlaybackContext(PlaybackContext.TYPE_PLAYLIST, "local:p1", "Afterglow Index")

    @Test
    fun given_track_when_building_then_usesTrackKeyLumenUriAndFullArtwork() {
        val item = MediaItemFactory.build(track, context)

        assertThat(item.mediaId).isEqualTo("jamendo:2069449")
        assertThat(item.localConfiguration?.uri.toString()).isEqualTo("lumen://jamendo/track/2069449")
        assertThat(item.localConfiguration?.customCacheKey).isEqualTo("jamendo:2069449")
        assertThat(item.mediaMetadata.title.toString()).isEqualTo("Cosmic Inspiration")
        assertThat(item.mediaMetadata.artist.toString()).isEqualTo("ZaharVips")
        assertThat(item.mediaMetadata.albumTitle.toString()).isEqualTo("Future Bass")
        assertThat(item.mediaMetadata.artworkUri.toString()).isEqualTo("https://img/l")
        assertThat(item.mediaMetadata.isPlayable).isTrue()
    }

    @Test
    fun given_builtItem_when_readBack_then_trackAndContextRoundTrip() {
        val item = MediaItemFactory.build(track, context)

        assertThat(MediaItemFactory.track(item)).isEqualTo(track)
        assertThat(MediaItemFactory.context(item)).isEqualTo(context)
        assertThat(MediaItemFactory.context(MediaItemFactory.build(track))).isNull()
    }

    @Test
    fun given_itemWithoutUri_when_withPlaybackUri_then_restoresLumenUri() {
        val stripped =
            MediaItemFactory
                .build(track)
                .buildUpon()
                .setUri(null as String?)
                .build()

        val restored = MediaItemFactory.withPlaybackUri(stripped)

        assertThat(stripped.localConfiguration).isNull()
        assertThat(restored.localConfiguration?.uri.toString()).isEqualTo("lumen://jamendo/track/2069449")
        assertThat(MediaItemFactory.track(null)).isNull()
    }
}
