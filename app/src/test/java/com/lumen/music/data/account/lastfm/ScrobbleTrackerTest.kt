package com.lumen.music.data.account.lastfm

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.local.db.LumenDatabase
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.testutil.inMemoryDatabase
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScrobbleTrackerTest {
    private val db: LumenDatabase = inMemoryDatabase()
    private var now = 0L
    private var active = true
    private var queuedSignals = 0
    private val nowPlaying = mutableListOf<Track>()
    private val tracker =
        ScrobbleTracker(
            dao = db.scrobbleDao(),
            active = { active },
            wallClock = { 1_765_300_000_000 + now },
            elapsed = { now },
            onNowPlaying = { nowPlaying += it },
            onQueued = { queuedSignals++ },
        )
    private val song = testTrack(SourceId.SAAVN, "1", title = "Believer", artist = "Imagine Dragons", durationMs = 200_000)

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun given_rules_when_checkingThresholds_then_matchLastFmPolicy() {
        assertThat(ScrobbleRules.eligible(30_000, 30_000)).isFalse()
        assertThat(ScrobbleRules.eligible(31_000, 15_500)).isTrue()
        assertThat(ScrobbleRules.eligible(200_000, 99_999)).isFalse()
        assertThat(ScrobbleRules.eligible(200_000, 100_000)).isTrue()
        assertThat(ScrobbleRules.threshold(600_000)).isEqualTo(240_000)
        assertThat(ScrobbleRules.eligible(600_000, 240_000)).isTrue()
    }

    @Test
    fun given_halfPlayed_when_trackChanges_then_queuesOneScrobble() =
        runTest {
            tracker.onTrackChanged(song, playing = true)
            now += 100_000

            tracker.onTrackChanged(null, playing = false)

            val queued = db.scrobbleDao().pending(10).single()
            assertThat(queued.title).isEqualTo("Believer")
            assertThat(queued.startedAt).isEqualTo(1_765_300_000_000)
            assertThat(queuedSignals).isEqualTo(1)
            assertThat(nowPlaying).containsExactly(song)
        }

    @Test
    fun given_pausedTime_when_counting_then_pausesDoNotCount() =
        runTest {
            tracker.onTrackChanged(song, playing = true)
            now += 60_000
            tracker.onPlayingChanged(false)
            now += 500_000
            tracker.onPlayingChanged(true)
            now += 30_000

            assertThat(tracker.totalPlayed()).isEqualTo(90_000)
            tracker.finish()
            assertThat(db.scrobbleDao().count()).isEqualTo(0)
        }

    @Test
    fun given_checkpointsAfterThreshold_when_repeated_then_queuesOnlyOnce() =
        runTest {
            tracker.onTrackChanged(song, playing = true)
            now += 150_000

            tracker.checkpoint()
            tracker.checkpoint()
            tracker.finish()

            assertThat(db.scrobbleDao().count()).isEqualTo(1)
        }

    @Test
    fun given_shortTrack_when_playedFully_then_isNotScrobbled() =
        runTest {
            tracker.onTrackChanged(song.copy(durationMs = 25_000), playing = true)
            now += 25_000

            tracker.finish()

            assertThat(db.scrobbleDao().count()).isEqualTo(0)
        }

    @Test
    fun given_scrobblingOff_when_played_then_nothingIsQueuedOrSent() =
        runTest {
            active = false
            tracker.onTrackChanged(song, playing = true)
            now += 200_000

            tracker.finish()

            assertThat(db.scrobbleDao().count()).isEqualTo(0)
            assertThat(nowPlaying).isEmpty()
        }
}
