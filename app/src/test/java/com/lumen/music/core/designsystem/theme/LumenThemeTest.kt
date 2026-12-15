package com.lumen.music.core.designsystem.theme

import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.OverscrollFactory
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.core.motion.ElasticOverscrollEffect
import com.lumen.music.core.motion.LumenMotion
import com.lumen.music.core.motion.LumenOverscrollFactory
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h914dp-420dpi")
class LumenThemeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun given_theme_when_listRequestsOverscroll_then_getsElasticEffect() {
        var effect: OverscrollEffect? = null
        composeRule.setContent { LumenTheme { effect = rememberOverscrollEffect() } }

        assertThat(effect).isInstanceOf(ElasticOverscrollEffect::class.java)
    }

    @Test
    fun given_plainLazyColumn_when_pulledPastTop_then_stretchesAndSettles() {
        var effect: ElasticOverscrollEffect? = null
        composeRule.setContent {
            LumenTheme {
                val overscroll = rememberOverscrollEffect() as ElasticOverscrollEffect
                effect = overscroll
                LazyColumn(Modifier.fillMaxSize().testTag(LIST), overscrollEffect = overscroll) {
                    items(100) { Text("Row $it", Modifier.padding(16.dp)) }
                }
            }
        }
        composeRule.onNodeWithTag(LIST).performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(0f, 40f)) }
        }
        composeRule.waitForIdle()

        assertThat(effect!!.visualOffset.y).isGreaterThan(0f)
        assertThat(effect.isInProgress).isTrue()

        composeRule.onNodeWithTag(LIST).performTouchInput { up() }
        composeRule.waitForIdle()

        assertThat(effect.isInProgress).isFalse()
    }

    @Test
    fun given_reduceMotion_when_themeApplied_then_decorativeMotionOff() {
        var factory: OverscrollFactory? = null
        var motion: LumenMotion? = null
        var reduced = false
        composeRule.setContent {
            LumenTheme(reduceMotion = true) {
                factory = LocalOverscrollFactory.current
                motion = LumenTheme.motion
                reduced = LumenTheme.reduceMotion
            }
        }

        assertThat(reduced).isTrue()
        assertThat(motion!!.reduceMotion).isTrue()
        assertThat(factory).isEqualTo(LumenOverscrollFactory(stretchEnabled = false, bouncy = false))
    }

    @Test
    fun given_defaultTheme_when_applied_then_stretchOn() {
        var factory: OverscrollFactory? = null
        composeRule.setContent { LumenTheme { factory = LocalOverscrollFactory.current } }

        assertThat(factory).isEqualTo(LumenOverscrollFactory(stretchEnabled = true))
    }

    @Test
    fun given_themeModes_when_applied_then_colorsMatch() {
        var dark: LumenColors? = null
        var light: LumenColors? = null
        composeRule.setContent {
            LumenTheme(themeMode = ThemeMode.Dark) { dark = LumenTheme.colors }
            LumenTheme(themeMode = ThemeMode.Light) { light = LumenTheme.colors }
        }

        assertThat(dark!!.isDark).isTrue()
        assertThat(light!!.isDark).isFalse()
    }

    private companion object {
        const val LIST = "list"
    }
}
