package com.lumen.music.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class LumenDimens(
    val screenPadding: Dp = 20.dp,
    val sectionGap: Dp = 24.dp,
    val rowGap: Dp = 10.dp,
    val chipHeight: Dp = 36.dp,
    val shortcutHeight: Dp = 48.dp,
    val shortcutGap: Dp = 8.dp,
    val rowHeight: Dp = 72.dp,
    val rowArt: Dp = 52.dp,
    val miniPlayerHeight: Dp = 64.dp,
    val miniPlayerGap: Dp = 12.dp,
    val navBarHeight: Dp = 68.dp,
    val navBarSideMargin: Dp = 16.dp,
    val navBarBottomMargin: Dp = 12.dp,
    val navBubbleWidth: Dp = 88.dp,
    val navBubbleHeight: Dp = 56.dp,
    val playBubbleSmall: Dp = 56.dp,
    val playBubbleHero: Dp = 64.dp,
    val playBubbleLarge: Dp = 88.dp,
    val progressIdle: Dp = 4.dp,
    val progressActive: Dp = 10.dp,
    val thumbIdle: Dp = 14.dp,
    val thumbActive: Dp = 22.dp,
    val sheetHandleWidth: Dp = 36.dp,
    val sheetHandleHeight: Dp = 4.dp,
    val iconButton: Dp = 44.dp,
    val icon: Dp = 22.dp,
    val buttonHeight: Dp = 56.dp,
)
