package com.lumen.music.core.designsystem.glass

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.core.designsystem.theme.LumenTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class JellySliderTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var value = 0f
    private var finished = 0

    private fun setSlider(
        initial: Float,
        steps: Int = 0,
    ) {
        value = initial
        composeRule.setContent {
            LumenTheme {
                var state by remember { mutableFloatStateOf(initial) }
                JellySlider(
                    value = state,
                    onValueChange = {
                        state = it
                        value = it
                    },
                    steps = steps,
                    onValueChangeFinished = { finished++ },
                    modifier = Modifier.width(300.dp).testTag(TAG),
                )
            }
        }
    }

    @Test
    fun given_slider_when_inspected_then_reportsRange() {
        setSlider(0.25f)

        composeRule.onNodeWithTag(TAG).assertRangeInfoEquals(ProgressBarRangeInfo(0.25f, 0f..1f, 0))
    }

    @Test
    fun given_slider_when_setProgressAction_then_valueUpdated() {
        setSlider(0.1f)

        composeRule.onNodeWithTag(TAG).performSemanticsAction(SemanticsActions.SetProgress) { it(0.7f) }

        assertThat(value).isWithin(EPSILON).of(0.7f)
        assertThat(finished).isEqualTo(1)
    }

    @Test
    fun given_steppedSlider_when_setProgress_then_snapsToStep() {
        setSlider(0f, steps = 3)

        composeRule.onNodeWithTag(TAG).performSemanticsAction(SemanticsActions.SetProgress) { it(0.4f) }

        assertThat(value).isWithin(EPSILON).of(0.5f)
    }

    @Test
    fun given_slider_when_draggedRight_then_valueIncreases() {
        setSlider(0.2f)

        composeRule.onNodeWithTag(TAG).performTouchInput { swipeRight() }

        assertThat(value).isGreaterThan(0.8f)
        assertThat(finished).isAtLeast(1)
    }

    @Test
    fun given_slider_when_draggedLeft_then_valueDecreases() {
        setSlider(0.9f)

        composeRule.onNodeWithTag(TAG).performTouchInput { swipeLeft() }

        assertThat(value).isLessThan(0.2f)
    }

    @Test
    fun given_slider_when_semanticsRead_then_setProgressAvailable() {
        setSlider(0.5f)

        val node = composeRule.onNodeWithTag(TAG).fetchSemanticsNode()

        assertThat(node.config.contains(SemanticsActions.SetProgress)).isTrue()
        assertThat(node.config.contains(SemanticsProperties.ProgressBarRangeInfo)).isTrue()
    }

    @Test
    fun given_slider_when_touchedNearItsEdge_then_targetIs48dpTall() {
        setSlider(0.5f)

        composeRule.onNodeWithTag(TAG).assertTouchHeightIsEqualTo(48.dp)
    }

    private companion object {
        const val TAG = "slider"
        const val EPSILON = 1e-3f
    }
}
