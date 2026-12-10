package com.lumen.music.playback

import com.google.common.truth.Truth.assertThat
import com.lumen.music.domain.model.SourceId
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.testTrack
import org.junit.Test

class PlaybackHistoryTrackerTest {
    private val clock = MutableClock()
    private val tracker = PlaybackHistoryTracker(clock)
    private val a = testTrack(SourceId.AUDIUS, "a", durationMs = 200_000)
    private val b = testTrack(SourceId.JAMENDO, "b", durationMs = 100_000)
    private val context = PlaybackContext("playlist", "local:p", "Mix")

    @Test
    fun given_playWithPauses_when_trackChanges_then_recordsOnlyListenedTime() {
        assertThat(tracker.onItemStarted(a, context, isPlaying = true)).isNull()
        val startedAt = clock.millis()
        clock.advanceMillis(30_000)
        tracker.onPlayingChanged(false)
        clock.advanceMillis(60_000)
        tracker.onPlayingChanged(true)
        clock.advanceMillis(15_000)

        val record = tracker.onItemStarted(b, null, isPlaying = true)!!

        assertThat(record.track).isEqualTo(a)
        assertThat(record.listenedMs).isEqualTo(45_000)
        assertThat(record.startedAt).isEqualTo(startedAt)
        assertThat(record.completed).isFalse()
        assertThat(record.context).isEqualTo(context)
        assertThat(tracker.currentTrack).isEqualTo(b)
    }

    @Test
    fun given_ninetyPercentListened_when_finished_then_markedCompleted() {
        tracker.onItemStarted(b, null, isPlaying = true)
        clock.advanceMillis(90_000)

        val record = tracker.finish()!!

        assertThat(record.completed).isTrue()
        assertThat(record.listenedMs).isEqualTo(90_000)
        assertThat(tracker.finish()).isNull()
    }

    @Test
    fun given_trackReachedEndAfterSeeking_when_finished_then_completedEvenIfShortListen() {
        tracker.onItemStarted(a, null, isPlaying = true)
        clock.advanceMillis(5_000)
        tracker.onReachedEnd()

        assertThat(tracker.onItemStarted(b, null, isPlaying = true)!!.completed).isTrue()
    }

    @Test
    fun given_skipWithinASecond_when_trackChanges_then_noRecord() {
        tracker.onItemStarted(a, null, isPlaying = true)
        clock.advanceMillis(400)

        assertThat(tracker.onItemStarted(b, null, isPlaying = true)).isNull()
    }

    @Test
    fun given_startedPaused_when_playLater_then_countsFromPlayStart() {
        tracker.onItemStarted(a, null, isPlaying = false)
        clock.advanceMillis(10_000)
        tracker.onPlayingChanged(true)
        clock.advanceMillis(20_000)
        tracker.onPlayingChanged(true)
        clock.advanceMillis(5_000)

        assertThat(tracker.finish()!!.listenedMs).isEqualTo(25_000)
    }
}
