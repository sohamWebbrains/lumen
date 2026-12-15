package com.lumen.music.core.designsystem.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import com.lumen.music.R
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.BubblyIndication
import com.lumen.music.core.motion.LIKE_BURST_MILLIS
import com.lumen.music.core.motion.LikeBurst
import com.lumen.music.core.motion.LumenHaptic
import com.lumen.music.core.motion.LumenSprings
import com.lumen.music.core.motion.rememberHaptics
import kotlinx.coroutines.launch

@Composable
fun LikeButton(
    liked: Boolean,
    onLikedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = LumenTheme.dimens.iconButton,
) {
    val colors = LumenTheme.colors
    val reduceMotion = LumenTheme.reduceMotion
    val haptics = rememberHaptics()
    val heartScale = remember { Animatable(1f) }
    val burst = remember { Animatable(0f) }
    val first = remember { booleanArrayOf(true) }
    LaunchedEffect(liked) {
        if (first[0]) {
            first[0] = false
            return@LaunchedEffect
        }
        if (!liked) return@LaunchedEffect
        haptics.perform(LumenHaptic.Confirm)
        if (reduceMotion) return@LaunchedEffect
        launch {
            heartScale.snapTo(0f)
            heartScale.animateTo(PEAK_SCALE, tween(PEAK_MILLIS))
            heartScale.animateTo(1f, LumenSprings.bubble())
        }
        launch {
            burst.snapTo(0f)
            burst.animateTo(1f, tween(LIKE_BURST_MILLIS))
            burst.snapTo(0f)
        }
    }
    val description = stringResource(if (liked) R.string.cd_unlike else R.string.cd_like)
    Box(
        modifier =
            modifier
                .size(size)
                .toggleable(
                    value = liked,
                    indication = BubblyIndication.Regular,
                    interactionSource = null,
                    role = Role.Checkbox,
                    onValueChange = onLikedChange,
                ),
        contentAlignment = Alignment.Center,
    ) {
        LikeBurst(
            progress = { burst.value },
            colors = listOf(colors.accent, colors.accentGlow, colors.danger),
            modifier = Modifier.size(size),
        )
        Icon(
            imageVector = if (liked) LumenIcons.FavoriteFilled else LumenIcons.Favorite,
            contentDescription = description,
            tint = if (liked) colors.danger else colors.textPrimary,
            modifier =
                Modifier
                    .size(LumenTheme.dimens.icon)
                    .graphicsLayer {
                        scaleX = heartScale.value
                        scaleY = heartScale.value
                    },
        )
    }
}

private const val PEAK_SCALE = 1.25f
private const val PEAK_MILLIS = 160
