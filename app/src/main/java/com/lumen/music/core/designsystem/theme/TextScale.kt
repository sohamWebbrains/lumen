package com.lumen.music.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp

object TextScale {
    const val LARGE = 1.35f
    private const val TEXT_SHARE = 0.8f
    private val REFERENCE = 16.sp

    fun of(density: Density): Float = with(density) { (REFERENCE.toDp().value / REFERENCE.value).coerceAtLeast(1f) }

    fun containerFactor(density: Density): Float = 1f + (of(density) - 1f) * TEXT_SHARE
}

@Composable
@ReadOnlyComposable
fun Dp.withText(): Dp = this * TextScale.containerFactor(LocalDensity.current)

@Composable
@ReadOnlyComposable
fun isLargeText(): Boolean = TextScale.of(LocalDensity.current) >= TextScale.LARGE

fun LumenDimens.withText(density: Density): LumenDimens {
    val factor = TextScale.containerFactor(density)
    if (factor <= 1f) return this
    return copy(
        rowHeight = rowHeight * factor,
        miniPlayerHeight = miniPlayerHeight * factor,
        navBarHeight = navBarHeight * factor,
        navBubbleHeight = navBubbleHeight * factor,
        buttonHeight = buttonHeight * factor,
        chipHeight = chipHeight * factor,
    )
}
