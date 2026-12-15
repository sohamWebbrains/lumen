package com.lumen.music.core.designsystem.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText

@Composable
fun GlassTopBar(
    title: String,
    collapseFraction: () -> Float,
    modifier: Modifier = Modifier,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = LumenTheme.colors
    Box(modifier.fillMaxWidth()) {
        GlassSurface(
            modifier =
                Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = collapseFraction() },
            shape = RectangleShape,
            tone = GlassTone.Regular,
            shadow = false,
            border = false,
            sheen = false,
        )
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(HAIRLINE)
                .graphicsLayer { alpha = collapseFraction() }
                .background(colors.divider),
        )
        Row(
            modifier =
                Modifier
                    .statusBarsPadding()
                    .height(BAR_HEIGHT.withText())
                    .padding(horizontal = BAR_PADDING),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (navigationIcon != null) navigationIcon()
            Box(Modifier.weight(1f).padding(horizontal = BAR_PADDING), contentAlignment = Alignment.Center) {
                Text(
                    text = title,
                    style = LumenTheme.typography.rowTitle,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.graphicsLayer { alpha = collapseFraction() },
                )
            }
            actions()
        }
    }
}

@Composable
fun rememberCollapseFraction(
    listState: LazyListState,
    distance: Dp = COLLAPSE_DISTANCE,
): () -> Float {
    val distancePx = with(LocalDensity.current) { distance.toPx() }
    return remember(listState, distancePx) {
        {
            if (listState.firstVisibleItemIndex > 0) {
                1f
            } else {
                (listState.firstVisibleItemScrollOffset / distancePx).coerceIn(0f, 1f)
            }
        }
    }
}

private val BAR_HEIGHT = 56.dp
private val BAR_PADDING = 8.dp
private val HAIRLINE = 1.dp
private val COLLAPSE_DISTANCE = 96.dp
