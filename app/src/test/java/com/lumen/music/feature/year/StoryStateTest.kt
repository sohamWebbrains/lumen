package com.lumen.music.feature.year

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import kotlin.math.abs

class StoryStateTest {
    private fun StoryState.run(millis: Long) {
        repeat((millis / FRAME).toInt()) { advance(FRAME) }
    }

    @Test
    fun given_threePages_when_timePasses_then_advancesEverySixSecondsAndStopsFull() {
        val story = StoryState(3)

        story.run(5_900)
        assertThat(story.page).isEqualTo(0)
        story.run(200)
        assertThat(story.page).isEqualTo(1)
        story.run(20_000)

        assertThat(story.page).isEqualTo(2)
        assertThat(story.isFinished).isTrue()
        assertThat((0..2).map(story::fill)).containsExactly(1f, 1f, 1f)
    }

    @Test
    fun given_middlePage_when_tappedBackAndForward_then_progressRestarts() {
        val story = StoryState(3, initialPage = 1)
        story.run(3_000)

        assertThat(story.fill(0)).isEqualTo(1f)
        assertThat(story.fill(1)).isWithin(0.01f).of(0.5f)
        assertThat(story.fill(2)).isEqualTo(0f)

        story.previous()
        assertThat(story.page).isEqualTo(0)
        assertThat(story.progress).isEqualTo(0f)
        story.run(1_000)
        story.previous()
        assertThat(story.page).isEqualTo(0)
        assertThat(story.progress).isEqualTo(0f)
        story.next()
        assertThat(story.page).isEqualTo(1)
    }

    @Test
    fun given_longStall_when_frameArrives_then_doesNotSkipAhead() {
        val story = StoryState(3)

        story.advance(60_000)

        assertThat(story.page).isEqualTo(0)
        assertThat(story.progress).isLessThan(0.02f)
    }

    @Test
    fun given_finishedStory_when_goingBack_then_playsAgain() {
        val story = StoryState(2, initialPage = 1)
        story.next()
        assertThat(story.isFinished).isTrue()

        story.previous()

        assertThat(story.page).isEqualTo(0)
        assertThat(story.isFinished).isFalse()
    }

    @Test
    fun given_phoneHeldStill_when_tilted_then_parallaxMovesThenSettlesWithinBounds() {
        val filter = TiltFilter()
        repeat(10) { filter.next(0.3f, 0.6f) }
        assertThat(filter.next(0.3f, 0.6f).getDistance()).isEqualTo(0f)

        val tilted = List(60) { filter.next(0.9f, 0.6f) }.last()
        assertThat(tilted.x).isGreaterThan(0.3f)
        assertThat(tilted.x).isAtMost(1f)

        val settled = List(2_000) { filter.next(0.9f, 0.6f) }.last()
        assertThat(abs(settled.x)).isLessThan(0.01f)
    }

    private companion object {
        const val FRAME = 20L
    }
}
