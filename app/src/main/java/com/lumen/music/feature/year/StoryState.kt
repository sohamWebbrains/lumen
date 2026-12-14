package com.lumen.music.feature.year

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis

@Stable
class StoryState(
    val pageCount: Int,
    initialPage: Int = 0,
) {
    var page by mutableIntStateOf(initialPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0)))
        private set

    var progress by mutableFloatStateOf(0f)
        private set

    val isFinished: Boolean get() = page >= pageCount - 1 && progress >= 1f

    fun advance(deltaMs: Long) {
        if (isFinished) return
        val moved = progress + deltaMs.coerceIn(0, MAX_FRAME_MS).toFloat() / PAGE_MS
        when {
            moved < 1f -> progress = moved
            page < pageCount - 1 -> next()
            else -> progress = 1f
        }
    }

    fun next() {
        if (page < pageCount - 1) {
            page++
            progress = 0f
        } else {
            progress = 1f
        }
    }

    fun previous() {
        if (page > 0) page--
        progress = 0f
    }

    fun fill(index: Int): Float =
        when {
            index < page -> 1f
            index == page -> progress
            else -> 0f
        }

    companion object {
        const val PAGE_MS = 6_000L
        private const val MAX_FRAME_MS = 100L

        fun saver(pageCount: Int): Saver<StoryState, Int> = Saver(save = { it.page }, restore = { StoryState(pageCount, it) })
    }
}

@Composable
fun rememberStoryState(
    pageCount: Int,
    running: Boolean,
    initialPage: Int = 0,
): StoryState {
    val state = rememberSaveable(pageCount, saver = StoryState.saver(pageCount)) { StoryState(pageCount, initialPage) }
    LaunchedEffect(state, running) {
        if (!running) return@LaunchedEffect
        var last = withFrameMillis { it }
        while (!state.isFinished) {
            withFrameMillis { now ->
                state.advance(now - last)
                last = now
            }
        }
    }
    return state
}
