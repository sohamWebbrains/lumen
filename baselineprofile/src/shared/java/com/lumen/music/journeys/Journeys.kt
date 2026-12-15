package com.lumen.music.journeys

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until

const val TARGET_PACKAGE = "com.lumen.music"

private const val LOAD_MS = 20_000L
private const val SHORT_MS = 5_000L
private const val PLAY_MS = 3_000L
private const val SWIPE_SHARE = 0.7f
private const val EDGE_MARGIN = 0.2f
private const val QUERY = "midnight"
private const val GENRE = "Lo-fi"

private fun tag(name: String): BySelector = By.res(name)

private fun MacrobenchmarkScope.waitFor(
    selector: BySelector,
    timeoutMs: Long = LOAD_MS,
): UiObject2? = device.wait(Until.findObject(selector), timeoutMs)

private fun MacrobenchmarkScope.need(selector: BySelector): UiObject2 = checkNotNull(waitFor(selector)) { "Missing on screen: $selector" }

fun MacrobenchmarkScope.launchToHome() {
    startActivityAndWait()
    val first = waitFor(By.res("lumen_home|onboarding_genres".toPattern()))
    if (first?.resourceName == "onboarding_genres") finishOnboarding()
    need(tag("lumen_home"))
}

private fun MacrobenchmarkScope.finishOnboarding() {
    need(By.text(GENRE)).click()
    need(tag("onboarding_continue").enabled(true)).click()
    need(tag("onboarding_artists"))
    need(tag("onboarding_done").enabled(true)).click()
}

fun MacrobenchmarkScope.openTab(
    label: String,
    screen: String,
) {
    need(By.text(label)).click()
    need(tag(screen))
}

fun MacrobenchmarkScope.scroll(
    listTag: String,
    times: Int = 3,
) {
    val list = need(tag(listTag))
    list.setGestureMargin((device.displayHeight * EDGE_MARGIN).toInt())
    repeat(times) {
        list.fling(Direction.DOWN)
        device.waitForIdle()
    }
    repeat(times) {
        list.fling(Direction.UP)
        device.waitForIdle()
    }
}

fun MacrobenchmarkScope.searchResults() {
    openTab("Search", "lumen_search")
    need(tag("search_field")).click()
    val field = need(By.clazz("android.widget.EditText"))
    field.text = QUERY
    device.pressEnter()
    need(tag("search_song"))
}

fun MacrobenchmarkScope.openCollection() {
    val home = need(tag("lumen_home"))
    home.setGestureMargin((device.displayHeight * EDGE_MARGIN).toInt())
    val card = waitFor(tag("home_chart_card"), SHORT_MS) ?: home.scrollUntil(Direction.DOWN, Until.findObject(tag("home_chart_card")))
    checkNotNull(card) { "No playlist on Home" }.click()
    need(tag("detail_play"))
}

fun MacrobenchmarkScope.playAndExpand() {
    need(tag("detail_play")).click()
    need(tag("lumen_mini_player"))
    device.waitForWindowUpdate(TARGET_PACKAGE, PLAY_MS)
    need(tag("lumen_mini_player")).click()
    need(tag("now_playing"))
}

fun MacrobenchmarkScope.collapsePlayer() {
    need(tag("now_playing")).swipe(Direction.DOWN, SWIPE_SHARE)
    need(tag("lumen_mini_player"))
}
