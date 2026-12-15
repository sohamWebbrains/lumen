package com.lumen.music.core.motion

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.core.designsystem.theme.LumenTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ArtworkHandoffTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var nav: NavHostController
    private var loaded by mutableStateOf(true)
    private val arrivals = mutableListOf<String?>()

    @Composable
    private fun App(reduceMotion: Boolean) {
        LumenTheme(reduceMotion = reduceMotion) {
            ArtworkHandoffLayout(Modifier.fillMaxSize()) {
                nav = rememberNavController()
                NavHost(nav, startDestination = LIST) {
                    composable(LIST) { HandoffScreen(this) { ListPage() } }
                    composable(HERO) { HandoffScreen(this) { HeroPage() } }
                }
            }
        }
    }

    @Composable
    private fun ListPage() {
        Box(Modifier.fillMaxSize()) {
            repeat(2) { index ->
                val handoff = rememberArtworkHandoff("cover")
                Box(
                    Modifier
                        .offset(x = 10.dp, y = (100 + index * 100).dp)
                        .clickable(onClick = handoff.opening { nav.navigate(HERO) })
                        .testTag("row$index"),
                ) {
                    Box(handoff.modifier.size(SMALL).background(Color.Red))
                }
            }
        }
    }

    @Composable
    private fun HeroPage() {
        val hero = rememberHeroHandoff(loaded)
        if (arrivals.isEmpty()) arrivals += hero.arriving?.preview
        Box(Modifier.fillMaxSize()) {
            val tag = if (!loaded || hero.holding) "preview" else "hero"
            Box(Modifier.offset(x = 100.dp, y = 40.dp)) {
                Box(
                    hero.modifier
                        .size(LARGE)
                        .background(Color.Red)
                        .testTag(tag),
                )
            }
        }
    }

    private fun widthOf(tag: String): Dp = composeRule.onNodeWithTag(tag).getBoundsInRoot().width

    private fun framesUntilHeroExists(tag: String) {
        repeat(MAX_FRAMES) {
            if (runCatching { composeRule.onNodeWithTag(tag).assertExists() }.isSuccess) return
            composeRule.mainClock.advanceTimeByFrame()
        }
        composeRule.onNodeWithTag(tag).assertExists()
    }

    @Test
    fun given_sameCoverTwice_when_rowTapped_then_coverGrowsFromThatRowIntoTheHero() {
        composeRule.setContent { App(reduceMotion = false) }
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithTag("row1").performClick()

        framesUntilHeroExists("hero")
        composeRule.mainClock.advanceTimeBy(64)
        val early = composeRule.onNodeWithTag("hero").getBoundsInRoot()

        assertThat(early.width.value).isGreaterThan(SMALL.value - 1)
        assertThat(early.width.value).isLessThan(LARGE.value - 20)
        assertThat(early.top.value).isGreaterThan(60f)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertThat(widthOf("hero")).isEqualTo(LARGE)
        assertThat(arrivals).containsExactly("cover")
    }

    @Test
    fun given_pageStillLoading_when_coverArrives_then_previewStaysUntilItLands() {
        loaded = false
        composeRule.setContent { App(reduceMotion = false) }
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithTag("row0").performClick()
        framesUntilHeroExists("preview")

        loaded = true
        composeRule.mainClock.advanceTimeBy(48)
        composeRule.onNodeWithTag("preview").assertExists()

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hero").assertExists()
        assertThat(widthOf("hero")).isEqualTo(LARGE)
    }

    @Test
    fun given_openHero_when_goingBack_then_coverShrinksBackToTheRow() {
        composeRule.setContent { App(reduceMotion = false) }
        composeRule.onNodeWithTag("row1").performClick()
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false

        composeRule.runOnUiThread { nav.popBackStack() }
        framesUntilHeroExists("row1")
        composeRule.mainClock.advanceTimeBy(64)

        assertThat(widthOf("hero").value).isLessThan(LARGE.value - 4)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hero").assertDoesNotExist()
    }

    @Test
    fun given_reduceMotion_when_rowTapped_then_heroAppearsInPlace() {
        composeRule.setContent { App(reduceMotion = true) }
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithTag("row0").performClick()

        framesUntilHeroExists("hero")

        assertThat(widthOf("hero")).isEqualTo(LARGE)
        assertThat(arrivals).containsExactly(null)
    }

    private companion object {
        const val LIST = "list"
        const val HERO = "hero"
        const val MAX_FRAMES = 30
        val SMALL = 40.dp
        val LARGE = 180.dp
    }
}
