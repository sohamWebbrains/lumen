package com.lumen.music.playback

import com.google.common.truth.Truth.assertThat
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.TrackKey
import org.junit.Test

class LumenUriTest {
    @Test
    fun given_trackKeys_when_buildingUris_then_useLumenScheme() {
        assertThat(LumenUri.forTrack(TrackKey.of(SourceId.AUDIUS, "D7KyD"))).isEqualTo("lumen://audius/track/D7KyD")
        assertThat(LumenUri.forTrack(TrackKey.of(SourceId.JAMENDO, "1532771"))).isEqualTo("lumen://jamendo/track/1532771")
        assertThat(LumenUri.forTrack(TrackKey.of(SourceId.FIXTURE, "a b/c"))).isEqualTo("lumen://fixture/track/a+b%2Fc")
    }

    @Test
    fun given_lumenUris_when_parsing_then_roundTripToTrackKeys() {
        assertThat(LumenUri.parse("lumen://audius/track/x")).isEqualTo(TrackKey("audius:x"))
        assertThat(LumenUri.parse("lumen://jamendo/track/42?quality=high")).isEqualTo(TrackKey("jamendo:42"))
        val odd = TrackKey.of(SourceId.FIXTURE, "a b/c")
        assertThat(LumenUri.parse(LumenUri.forTrack(odd))).isEqualTo(odd)
    }

    @Test
    fun given_otherUris_when_parsing_then_returnsNull() {
        assertThat(LumenUri.parse(null)).isNull()
        assertThat(LumenUri.parse("https://api.audius.co/v1/tracks/x/stream")).isNull()
        assertThat(LumenUri.parse("lumen://spotify/track/x")).isNull()
        assertThat(LumenUri.parse("lumen://audius/album/x")).isNull()
        assertThat(LumenUri.parse("lumen://audius/track/")).isNull()
    }

    @Test
    fun given_uri_when_cacheKey_then_prefersTrackKeyThenSpecKeyThenUri() {
        assertThat(LumenUri.cacheKey("lumen://audius/track/x", null)).isEqualTo("audius:x")
        assertThat(LumenUri.cacheKey("https://cdn/x.mp3?sig=1", "jamendo:7")).isEqualTo("jamendo:7")
        assertThat(LumenUri.cacheKey("https://cdn/x.mp3", null)).isEqualTo("https://cdn/x.mp3")
    }

    @Test
    fun given_repeatModes_when_cycling_then_offAllOneOff() {
        assertThat(RepeatMode.Off.next()).isEqualTo(RepeatMode.All)
        assertThat(RepeatMode.All.next()).isEqualTo(RepeatMode.One)
        assertThat(RepeatMode.One.next()).isEqualTo(RepeatMode.Off)
        assertThat(PlaybackContext("playlist", "local:1", "Afterglow Index").label).isEqualTo("Playing from playlist · Afterglow Index")
        assertThat(PlaybackContext("album", "x", null).label).isEqualTo("Playing from album")
    }
}
