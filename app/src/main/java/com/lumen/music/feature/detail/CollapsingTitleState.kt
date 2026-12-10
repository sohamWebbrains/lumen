package com.lumen.music.feature.detail

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot

@Stable
class CollapsingTitleState {
    var titleBottom by mutableFloatStateOf(Float.NaN)
    var barBottom by mutableFloatStateOf(0f)

    fun fraction(
        listState: LazyListState,
        fadePx: Float,
    ): Float {
        if (listState.firstVisibleItemIndex > 0) return 1f
        if (titleBottom.isNaN()) return 0f
        return ((barBottom + fadePx - titleBottom) / fadePx).coerceIn(0f, 1f)
    }
}

@Composable
fun rememberCollapsingTitle(): CollapsingTitleState = remember { CollapsingTitleState() }

fun Modifier.collapsingTitle(state: CollapsingTitleState): Modifier =
    onGloballyPositioned { coordinates ->
        state.titleBottom = coordinates.positionInRoot().y + coordinates.size.height
    }
