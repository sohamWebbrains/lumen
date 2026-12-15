package com.lumen.music.playback

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QueueCheckpointTest {
    @Test
    fun given_playing_when_timePasses_then_positionIsSavedRegularly() =
        runTest {
            var saves = 0
            val checkpoint = QueueCheckpoint(backgroundScope, intervalMs = 5_000) { saves++ }

            checkpoint.onPlayingChanged(true)
            advanceTimeBy(15_000)
            runCurrent()

            assertThat(saves).isEqualTo(3)
        }

    @Test
    fun given_paused_when_timePasses_then_nothingRuns() =
        runTest {
            var saves = 0
            val checkpoint = QueueCheckpoint(backgroundScope, intervalMs = 5_000) { saves++ }
            checkpoint.onPlayingChanged(true)

            checkpoint.onPlayingChanged(false)
            advanceTimeBy(60_000)
            runCurrent()

            assertThat(saves).isEqualTo(0)
        }
}
