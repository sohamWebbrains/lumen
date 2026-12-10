package com.lumen.music.playback

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SleepTimerTest {
    private class FakeTarget : SleepTarget {
        override var volume: Float = 0.8f
        var paused = false
        var pauseAtEnd = false
        val volumes = mutableListOf<Float>()

        override fun pause() {
            paused = true
        }

        override fun pauseAtEndOfTrack(enabled: Boolean) {
            pauseAtEnd = enabled
        }

        fun record() {
            volumes += volume
        }
    }

    private fun TestScope.timer(target: FakeTarget) =
        SleepTimer(backgroundScope, now = { testScheduler.currentTime }).also { it.attach(target) }

    @Test
    fun given_fiveMinutes_when_started_then_countsDownEachSecond() =
        runTest {
            val timer = timer(FakeTarget())

            timer.start(SleepOption.Five)
            runCurrent()
            assertThat(timer.state.value.remainingMs).isEqualTo(300_000L)
            assertThat(timer.state.value.fraction).isEqualTo(1f)

            advanceTimeBy(60_000)
            runCurrent()
            assertThat(timer.state.value.remainingMs).isEqualTo(240_000L)
            assertThat(timer.state.value.fraction).isWithin(0.001f).of(0.8f)
        }

    @Test
    fun given_runningTimer_when_deadlineReached_then_fadesPausesAndRestoresVolume() =
        runTest {
            val target = FakeTarget()
            val timer = timer(target)

            timer.start(SleepOption.Five)
            advanceTimeBy(290_001)
            assertThat(timer.state.value.fading).isTrue()
            assertThat(target.paused).isFalse()

            advanceTimeBy(5_000)
            target.record()
            assertThat(target.volumes.single()).isLessThan(0.8f)

            advanceTimeBy(5_000)
            runCurrent()
            assertThat(testScheduler.currentTime).isAtMost(300_001L)
            assertThat(target.paused).isTrue()
            assertThat(target.volume).isEqualTo(0.8f)
            assertThat(timer.state.value.active).isFalse()
        }

    @Test
    fun given_fadingTimer_when_cancelled_then_volumeRestoredAndNotPaused() =
        runTest {
            val target = FakeTarget()
            val timer = timer(target)
            timer.start(SleepOption.Five)
            advanceTimeBy(295_000)

            timer.cancel()
            advanceTimeBy(60_000)

            assertThat(target.paused).isFalse()
            assertThat(target.volume).isEqualTo(0.8f)
            assertThat(timer.state.value).isEqualTo(SleepTimerState())
        }

    @Test
    fun given_endOfTrack_when_started_then_playerPausesAtEndAndTimerClearsAfterward() =
        runTest {
            val target = FakeTarget()
            val timer = timer(target)

            timer.start(SleepOption.EndOfTrack)
            assertThat(target.pauseAtEnd).isTrue()
            assertThat(timer.state.value.active).isTrue()
            assertThat(timer.state.value.fraction).isEqualTo(1f)

            timer.onTrackEnded()
            assertThat(target.pauseAtEnd).isFalse()
            assertThat(timer.state.value.active).isFalse()
        }

    @Test
    fun given_endOfTrack_when_switchingToMinutes_then_endOfTrackFlagCleared() =
        runTest {
            val target = FakeTarget()
            val timer = timer(target)
            timer.start(SleepOption.EndOfTrack)

            timer.start(SleepOption.Fifteen)

            assertThat(target.pauseAtEnd).isFalse()
            assertThat(timer.state.value.option).isEqualTo(SleepOption.Fifteen)
        }

    @Test
    fun given_trackEndsWithoutEndOfTrackTimer_when_notified_then_minutesTimerKeepsRunning() =
        runTest {
            val timer = timer(FakeTarget())
            timer.start(SleepOption.Thirty)

            timer.onTrackEnded()

            assertThat(timer.state.value.option).isEqualTo(SleepOption.Thirty)
        }
}
