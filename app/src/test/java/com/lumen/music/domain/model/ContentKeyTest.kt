package com.lumen.music.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ContentKeyTest {
    @Test
    fun given_sourceAndId_when_buildingKey_then_roundTrips() {
        val key = TrackKey.of(SourceId.AUDIUS, "D7KyD")

        assertThat(key.value).isEqualTo("audius:D7KyD")
        assertThat(key.source).isEqualTo(SourceId.AUDIUS)
        assertThat(key.rawId).isEqualTo("D7KyD")
        assertThat(ContentKey.of(SourceId.JAMENDO, "1532771")).isEqualTo("jamendo:1532771")
        assertThat(ContentKey.sourceOf("local:abc:def")).isEqualTo(SourceId.LOCAL)
        assertThat(ContentKey.rawIdOf("local:abc:def")).isEqualTo("abc:def")
    }

    @Test
    fun given_malformedKeys_when_parsing_then_returnsNullSource() {
        assertThat(ContentKey.sourceOf("nokey")).isNull()
        assertThat(ContentKey.sourceOf(":x")).isNull()
        assertThat(ContentKey.sourceOf("spotify:x")).isNull()
        assertThat(ContentKey.rawIdOf("nokey")).isEqualTo("nokey")
    }

    @Test
    fun given_artwork_when_choosingSizes_then_prefersLargeForBestAndSmallForThumbnail() {
        val art = Artwork("s", "m", "l")

        assertThat(art.best).isEqualTo("l")
        assertThat(art.thumbnail).isEqualTo("s")
        assertThat(Artwork.single(null)).isEqualTo(Artwork.None)
    }
}
