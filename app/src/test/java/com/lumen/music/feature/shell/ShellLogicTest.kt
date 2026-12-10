package com.lumen.music.feature.shell

import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import com.lumen.music.core.designsystem.theme.LumenDimens
import com.lumen.music.navigation.ChromeMode
import org.junit.Test

class ShellLogicTest {
    private val width = 1000f
    private val height = 160f
    private val fling = 1500f

    private fun swipe(
        dx: Float = 0f,
        dy: Float = 0f,
        vx: Float = 0f,
        vy: Float = 0f,
    ) = MiniPlayerSwipeRules.resolve(dx, dy, vx, vy, width, height, fling)

    @Test
    fun given_shortDrag_when_released_then_noAction() {
        assertThat(swipe(dx = -100f)).isEqualTo(MiniPlayerSwipe.None)
        assertThat(swipe(dy = -40f)).isEqualTo(MiniPlayerSwipe.None)
        assertThat(swipe()).isEqualTo(MiniPlayerSwipe.None)
    }

    @Test
    fun given_farHorizontalDrag_when_released_then_skipsByDirection() {
        assertThat(swipe(dx = -300f)).isEqualTo(MiniPlayerSwipe.Next)
        assertThat(swipe(dx = 300f)).isEqualTo(MiniPlayerSwipe.Previous)
    }

    @Test
    fun given_fastFling_when_released_then_skipsEvenIfShort() {
        assertThat(swipe(dx = -60f, vx = -2000f)).isEqualTo(MiniPlayerSwipe.Next)
        assertThat(swipe(dx = 60f, vx = 2000f)).isEqualTo(MiniPlayerSwipe.Previous)
        assertThat(swipe(dx = 60f, vx = -2000f)).isEqualTo(MiniPlayerSwipe.None)
    }

    @Test
    fun given_upwardDrag_when_released_then_expands() {
        assertThat(swipe(dy = -120f)).isEqualTo(MiniPlayerSwipe.Expand)
        assertThat(swipe(dy = -30f, vy = -2000f)).isEqualTo(MiniPlayerSwipe.Expand)
        assertThat(swipe(dy = 200f, vy = 3000f)).isEqualTo(MiniPlayerSwipe.None)
    }

    @Test
    fun given_chromeModes_when_measuringBottomPadding_then_matchesStackedChrome() {
        val dimens = LumenDimens()
        val inset = 24.dp

        assertThat(bottomChromeHeight(ChromeMode.None, hasTrack = true, dimens, inset)).isEqualTo(0.dp)
        assertThat(bottomChromeHeight(ChromeMode.Full, hasTrack = false, dimens, inset)).isEqualTo(68.dp + 12.dp + inset)
        assertThat(bottomChromeHeight(ChromeMode.Full, hasTrack = true, dimens, inset)).isEqualTo(64.dp + 12.dp + 68.dp + 12.dp + inset)
        assertThat(bottomChromeHeight(ChromeMode.MiniPlayerOnly, hasTrack = true, dimens, inset)).isEqualTo(64.dp + 12.dp + 12.dp + inset)
    }
}
