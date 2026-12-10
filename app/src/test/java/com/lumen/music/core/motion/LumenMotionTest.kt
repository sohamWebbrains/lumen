package com.lumen.music.core.motion

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class LumenMotionTest {
    @Test
    fun given_reduceMotionOff_when_tokensRead_then_returnsExpressiveSprings() {
        val motion = LumenMotion(reduceMotion = false)
        assertThat(motion.bubble<Float>()).isEqualTo(LumenSprings.bubble<Float>())
        assertThat(motion.stretch<Float>()).isEqualTo(LumenSprings.stretch<Float>())
        assertThat(motion.morph<Float>()).isEqualTo(LumenSprings.morph<Float>())
        assertThat(motion.leadingEdge<Float>()).isEqualTo(LumenSprings.leadingEdge<Float>())
    }

    @Test
    fun given_reduceMotionOn_when_tokensRead_then_everyTokenIsSnappy() {
        val motion = LumenMotion(reduceMotion = true)
        val snappy = LumenSprings.snappy<Float>()
        listOf(
            motion.bubble<Float>(),
            motion.stretch<Float>(),
            motion.morph<Float>(),
            motion.settle<Float>(),
            motion.leadingEdge<Float>(),
            motion.trailingEdge<Float>(),
        ).forEach { assertThat(it).isEqualTo(snappy) }
    }

    @Test
    fun given_bubbleSpring_when_compared_then_underdampedForOvershoot() {
        assertThat(LumenSprings.bubble<Float>().dampingRatio).isLessThan(1f)
        assertThat(LumenSprings.leadingEdge<Float>().stiffness).isGreaterThan(LumenSprings.trailingEdge<Float>().stiffness)
    }
}
