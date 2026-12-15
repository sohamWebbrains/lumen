package com.lumen.music.benchmark

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.ExperimentalMetricApi
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.MemoryUsageMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.lumen.music.journeys.TARGET_PACKAGE
import com.lumen.music.journeys.collapsePlayer
import com.lumen.music.journeys.launchToHome
import com.lumen.music.journeys.openCollection
import com.lumen.music.journeys.openTab
import com.lumen.music.journeys.playAndExpand
import com.lumen.music.journeys.scroll
import com.lumen.music.journeys.searchResults
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScrollBenchmark {
    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun scrollHome() = frames { scroll("lumen_home") }

    @Test
    fun scrollLibrary() = frames(setup = { openTab("Library", "lumen_library") }) { scroll("lumen_library") }

    @Test
    fun scrollSearchResults() = frames(setup = { searchResults() }) { scroll("search_results") }

    @Test
    fun expandAndCollapsePlayer() =
        frames(setup = { openCollection() }) {
            playAndExpand()
            collapsePlayer()
        }

    @OptIn(ExperimentalMetricApi::class)
    private fun frames(
        setup: MacrobenchmarkScope.() -> Unit = {},
        measure: MacrobenchmarkScope.() -> Unit,
    ) = rule.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(FrameTimingMetric(), MemoryUsageMetric(MemoryUsageMetric.Mode.Max)),
        iterations = ITERATIONS,
        compilationMode = CompilationMode.Partial(BaselineProfileMode.Require),
        setupBlock = {
            killProcess()
            launchToHome()
            setup()
        },
        measureBlock = measure,
    )

    private companion object {
        const val ITERATIONS = 5
    }
}
