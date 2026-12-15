package com.lumen.music.playback

import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.test.utils.TestExoPlayerBuilder
import androidx.media3.test.utils.robolectric.RobolectricUtil
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.TrackKey
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okio.Buffer
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import java.util.concurrent.atomic.AtomicInteger

@OptIn(UnstableApi::class)
@RunWith(AndroidJUnit4::class)
@kotlin.OptIn(ExperimentalCoroutinesApi::class)
class PlaybackErrorRecoveryTest {
    private val server = MockWebServer()
    private val audio = Wav.silence(millis = 300)
    private val flakyHits = AtomicInteger()
    private val invalidated = mutableListOf<TrackKey>()
    private val events = PlaybackEvents()
    private lateinit var player: ExoPlayer

    @After
    fun tearDown() {
        if (::player.isInitialized) player.release()
        server.shutdown()
    }

    private val redirected = mutableSetOf<String>()

    private fun start(
        scope: kotlinx.coroutines.CoroutineScope? = null,
        offlineQueue: OfflineQueue? = null,
        replace: (suspend (TrackKey) -> Boolean)? = null,
    ) {
        server.dispatcher =
            object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse =
                    when (request.requestUrl!!.encodedPath) {
                        "/flaky" -> if (flakyHits.incrementAndGet() == 1) MockResponse().setResponseCode(403) else wav()
                        "/good" -> wav()
                        else -> MockResponse().setResponseCode(404)
                    }
            }
        server.start()
        val resolver = RecordingResolver { key -> server.url(if (key.rawId in redirected) "/good" else "/${key.rawId}").toString() }
        val network = PlaybackDataSources.network(OkHttpClient(), "Lumen/test")
        val factory = PlaybackDataSources.resolving(network, resolver)
        player =
            TestExoPlayerBuilder(ApplicationProvider.getApplicationContext())
                .setMediaSourceFactory(PlayerFactory.mediaSourceFactory(factory))
                .build()
        player.addListener(PlaybackErrorRecovery(player, { invalidated += it }, events, scope, replace, offlineQueue))
    }

    private fun wav() = MockResponse().setHeader("Content-Type", "audio/wav").setBody(Buffer().write(audio))

    private fun play(vararg ids: String) {
        player.setMediaItems(ids.map { MediaItemFactory.build(testTrack(SourceId.AUDIUS, it)) })
        player.prepare()
        player.play()
    }

    @Test
    fun given_expiredStreamUrl_when_firstLoadFails_then_retriesOnceWithFreshUrlAndPlays() =
        runTest(UnconfinedTestDispatcher()) {
            start()
            val collected = mutableListOf<PlaybackEvent>()
            backgroundScope.launch { events.events.toList(collected) }

            play("flaky")
            RobolectricUtil.runMainLooperUntil { player.playbackState == Player.STATE_READY || player.playbackState == Player.STATE_ENDED }

            assertThat(invalidated).containsExactly(TrackKey.of(SourceId.AUDIUS, "flaky"))
            assertThat(flakyHits.get()).isEqualTo(2)
            assertThat(player.playerError).isNull()
            assertThat(collected).isEmpty()
        }

    @Test
    fun given_brokenTrack_when_retryAlsoFails_then_reportsAndSkipsToNext() =
        runTest(UnconfinedTestDispatcher()) {
            start()
            val collected = mutableListOf<PlaybackEvent>()
            backgroundScope.launch { events.events.toList(collected) }

            play("broken", "good")
            RobolectricUtil.runMainLooperUntil {
                player.currentMediaItemIndex == 1 &&
                    (player.playbackState == Player.STATE_READY || player.playbackState == Player.STATE_ENDED)
            }

            val failure = collected.single() as PlaybackEvent.TrackFailed
            assertThat(failure.skipped).isTrue()
            assertThat(failure.message).isEqualTo("Couldn't play this track")
            assertThat(invalidated).containsExactly(TrackKey.of(SourceId.AUDIUS, "broken"))
            assertThat(server.requestCount).isAtLeast(3)
        }

    @Test
    fun given_brokenTrackWithSmartReplace_when_retryFails_then_playsTheReplacementWithoutSkipping() =
        runTest(UnconfinedTestDispatcher()) {
            val asked = mutableListOf<TrackKey>()
            start(backgroundScope) { key ->
                asked += key
                redirected += key.rawId
                true
            }
            val collected = mutableListOf<PlaybackEvent>()
            backgroundScope.launch { events.events.toList(collected) }

            play("broken", "good")
            RobolectricUtil.runMainLooperUntil { player.playbackState == Player.STATE_READY && player.playerError == null }

            assertThat(asked).containsExactly(TrackKey.of(SourceId.AUDIUS, "broken"))
            assertThat(player.currentMediaItemIndex).isEqualTo(0)
            assertThat(collected.filterIsInstance<PlaybackEvent.TrackFailed>()).isEmpty()
        }

    @Test
    fun given_smartReplaceFindsNothing_when_retryFails_then_skipsAsBefore() =
        runTest(UnconfinedTestDispatcher()) {
            start(backgroundScope) { false }
            val collected = mutableListOf<PlaybackEvent>()
            backgroundScope.launch { events.events.toList(collected) }

            play("broken", "good")
            RobolectricUtil.runMainLooperUntil { collected.isNotEmpty() }

            assertThat((collected.single() as PlaybackEvent.TrackFailed).skipped).isTrue()
        }

    @Test
    fun given_lastTrackBroken_when_retryFails_then_reportsWithoutSkipping() =
        runTest(UnconfinedTestDispatcher()) {
            start()
            val collected = mutableListOf<PlaybackEvent>()
            backgroundScope.launch { events.events.toList(collected) }

            play("broken")
            RobolectricUtil.runMainLooperUntil { collected.isNotEmpty() }

            assertThat((collected.single() as PlaybackEvent.TrackFailed).skipped).isFalse()
            assertThat(player.playerError).isNotNull()
        }

    @Test
    fun given_connectionLost_when_loadFails_then_keepsItsPlaceAndResumesOnReconnect() =
        runTest(UnconfinedTestDispatcher()) {
            val online = MutableStateFlow(false)
            start(backgroundScope, offlineQueue = OfflineQueue(online) { false })
            val collected = mutableListOf<PlaybackEvent>()
            backgroundScope.launch { events.events.toList(collected) }

            play("broken", "good", "good")
            RobolectricUtil.runMainLooperUntil { player.playerError != null }
            shadowOf(Looper.getMainLooper()).idle()

            assertThat(player.currentMediaItemIndex).isEqualTo(0)
            assertThat(player.playWhenReady).isTrue()
            assertThat(collected).isEmpty()

            redirected += "broken"
            online.value = true
            RobolectricUtil.runMainLooperUntil { player.playbackState == Player.STATE_READY }

            assertThat(player.currentMediaItemIndex).isEqualTo(0)
            assertThat(player.playerError).isNull()
        }

    @Test
    fun given_connectionLostWithADownloadLater_when_loadFails_then_jumpsToTheDownload() =
        runTest(UnconfinedTestDispatcher()) {
            val downloaded = TrackKey.of(SourceId.AUDIUS, "good").value
            start(backgroundScope, offlineQueue = OfflineQueue(MutableStateFlow(false)) { it == downloaded })

            play("broken", "gone", "good")
            RobolectricUtil.runMainLooperUntil { player.playbackState == Player.STATE_READY }

            assertThat(player.currentMediaItemIndex).isEqualTo(2)
        }

    @Test
    fun given_serverError_when_loading_then_playerStillRetriesInternallyWithoutRecovery() =
        runTest(UnconfinedTestDispatcher()) {
            start()
            server.dispatcher =
                object : Dispatcher() {
                    private val hits = AtomicInteger()

                    override fun dispatch(request: RecordedRequest): MockResponse =
                        if (hits.incrementAndGet() == 1) MockResponse().setResponseCode(503) else wav()
                }

            play("unstable")
            RobolectricUtil.runMainLooperUntil { player.playbackState == Player.STATE_READY || player.playbackState == Player.STATE_ENDED }

            assertThat(invalidated).isEmpty()
            assertThat(player.playerError).isNull()
        }

    @Test
    fun given_errorCodes_when_classifying_then_onlyIoErrorsAreRetried() {
        assertThat(
            PlaybackErrorRecovery.isNetworkError(PlaybackException("x", null, PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS)),
        ).isTrue()
        assertThat(
            PlaybackErrorRecovery.isNetworkError(PlaybackException("x", null, PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED)),
        ).isTrue()
        assertThat(
            PlaybackErrorRecovery.isNetworkError(PlaybackException("x", null, PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED)),
        ).isFalse()
        assertThat(
            PlaybackErrorRecovery.isNetworkError(PlaybackException("x", null, PlaybackException.ERROR_CODE_DECODING_FAILED)),
        ).isFalse()
    }
}
