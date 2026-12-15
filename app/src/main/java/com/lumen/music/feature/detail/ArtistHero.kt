package com.lumen.music.feature.detail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.ArtworkImage
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.component.MixArtSpec
import com.lumen.music.core.designsystem.glass.GlassChip
import com.lumen.music.core.designsystem.glass.PlayBubble
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.DarkLumenColors
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.core.motion.ElasticOverscrollEffect
import com.lumen.music.core.motion.LumenHaptic
import com.lumen.music.core.motion.rememberHaptics
import com.lumen.music.domain.model.Artist
import com.lumen.music.domain.text.CompactCount

@Composable
fun ArtistHero(
    artist: Artist,
    placeholder: MixArtSpec,
    following: Boolean,
    canPlay: Boolean,
    titleState: CollapsingTitleState,
    listState: LazyListState,
    overscroll: ElasticOverscrollEffect?,
    onToggleFollow: () -> Unit,
    onPlay: () -> Unit,
    artModifier: Modifier = Modifier,
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val heroHeight = statusTop + HERO_HEIGHT.withText()
    val heightPx = with(LocalDensity.current) { heroHeight.toPx() }
    val dark = LumenTheme.colors.isDark
    val fadeStart = if (dark) FADE_START else LIGHT_FADE_START
    val scrim = if (dark) SCRIM else LIGHT_SCRIM
    val scrimPeak = if (dark) SCRIM_PEAK else LIGHT_SCRIM_PEAK
    val scrimStart = if (dark) SCRIM_START else LIGHT_SCRIM_START
    Box(Modifier.fillMaxWidth().height(heroHeight).testTag(DetailTags.COVER)) {
        ArtworkImage(
            artist.cover?.best ?: artist.avatar.best,
            contentDescription = null,
            modifier =
                artModifier
                    .fillMaxSize()
                    .clipToBounds()
                    .graphicsLayer {
                        compositingStrategy = CompositingStrategy.Offscreen
                        val scrolled = if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset.toFloat() else 0f
                        translationY = scrolled * PARALLAX
                        val pull = overscroll?.visualOffset?.y?.coerceAtLeast(0f) ?: 0f
                        val zoom = 1f + (pull / heightPx).coerceIn(0f, 1f) * STRETCH_ZOOM
                        scaleX = zoom
                        scaleY = zoom
                        transformOrigin = TransformOrigin(CENTER, 0f)
                    }.drawWithContent {
                        drawContent()
                        drawRect(
                            Brush.verticalGradient(fadeStart to Color.Black, 1f to Color.Transparent),
                            blendMode = BlendMode.DstIn,
                        )
                    },
            shape = RectangleShape,
            contentScale = ContentScale.Crop,
            placeholder = placeholder,
        )
        Box(
            Modifier
                .fillMaxSize()
                .drawWithContent {
                    drawRect(
                        Brush.verticalGradient(
                            scrimStart to Color.Transparent,
                            scrimPeak to Color.Black.copy(alpha = scrim),
                            1f to Color.Transparent,
                        ),
                    )
                },
        )
        HeroText(artist, following, canPlay, titleState, onToggleFollow, onPlay, Modifier.align(Alignment.BottomStart))
    }
}

@Composable
fun ArtistHeroPreview(
    preview: String?,
    placeholder: MixArtSpec,
    artModifier: Modifier,
) {
    val heroHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + HERO_HEIGHT.withText()
    val fadeStart = if (LumenTheme.colors.isDark) FADE_START else LIGHT_FADE_START
    ArtworkImage(
        preview,
        contentDescription = null,
        modifier =
            artModifier
                .fillMaxWidth()
                .height(heroHeight)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(Brush.verticalGradient(fadeStart to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
                }.testTag(DetailTags.ARRIVING),
        shape = RectangleShape,
        placeholder = placeholder,
    )
}

@Composable
private fun HeroText(
    artist: Artist,
    following: Boolean,
    canPlay: Boolean,
    titleState: CollapsingTitleState,
    onToggleFollow: () -> Unit,
    onPlay: () -> Unit,
    modifier: Modifier,
) {
    val haptics = rememberHaptics()
    Column(modifier.fillMaxWidth().padding(horizontal = SIDE).padding(bottom = HERO_BOTTOM)) {
        EyebrowText(stringResource(R.string.detail_eyebrow_artist), color = DarkLumenColors.eyebrow)
        Text(
            artist.name,
            style = LumenTheme.typography.heroTitle.copy(fontSize = NAME_SIZE.sp, lineHeight = NAME_LINE.sp),
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.collapsingTitle(titleState).semantics { heading() }.testTag(DetailTags.TITLE),
        )
        artist.followers?.takeIf { it > 0 }?.let { followers ->
            Spacer(Modifier.height(STAT_GAP))
            Text(
                pluralStringResource(
                    R.plurals.detail_followers,
                    followers.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                    CompactCount.format(followers),
                ),
                style = DetailText.meta.copy(fontSize = STAT_SIZE.sp),
                color = Color.White.copy(alpha = STAT_ALPHA),
                modifier = Modifier.testTag(DetailTags.META),
            )
        }
        Spacer(Modifier.height(FOLLOW_GAP))
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlassChip(
                label = stringResource(if (following) R.string.detail_following else R.string.detail_follow),
                selected = following,
                onSelectedChange = {
                    haptics.perform(LumenHaptic.Confirm)
                    onToggleFollow()
                },
                leadingIcon = LumenIcons.Add,
                modifier = Modifier.testTag(DetailTags.FOLLOW),
            )
            Spacer(Modifier.weight(1f))
            if (canPlay) {
                PlayBubble(
                    isPlaying = false,
                    onClick = onPlay,
                    size = PLAY,
                    modifier = Modifier.offset(y = PLAY_LIFT).testTag(DetailTags.PLAY),
                )
            }
        }
    }
}

private const val PARALLAX = 0.5f
private const val STRETCH_ZOOM = 0.3f
private const val CENTER = 0.5f
private const val FADE_START = 0.62f
private const val SCRIM_START = 0.4f
private const val SCRIM = 0.22f
private const val SCRIM_PEAK = 0.72f
private const val LIGHT_FADE_START = 0.8f
private const val LIGHT_SCRIM_START = 0.15f
private const val LIGHT_SCRIM = 0.5f
private const val LIGHT_SCRIM_PEAK = 0.7f
private const val NAME_SIZE = 38
private const val NAME_LINE = 44
private const val STAT_ALPHA = 0.88f
private const val STAT_SIZE = 15
internal val HERO_HEIGHT = 245.dp
private val HERO_BOTTOM = 6.dp
private val SIDE = 21.dp
private val STAT_GAP = 4.dp
private val FOLLOW_GAP = 16.dp
private val PLAY = 49.dp
private val PLAY_LIFT = (-14).dp
