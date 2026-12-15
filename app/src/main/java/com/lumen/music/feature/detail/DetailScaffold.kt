package com.lumen.music.feature.detail

import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lumen.music.R
import com.lumen.music.core.designsystem.backdrop.ArtworkPalette
import com.lumen.music.core.designsystem.backdrop.rememberArtworkPalette
import com.lumen.music.core.designsystem.component.EmptyState
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.component.OfflineState
import com.lumen.music.core.designsystem.glass.BubbleButton
import com.lumen.music.core.designsystem.glass.GlassIconButton
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.ArtPalette
import com.lumen.music.core.designsystem.theme.GlassContrast
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.feature.shell.LocalBottomChromePadding

@Composable
fun DetailScaffold(
    eyebrow: String?,
    collapsedTitle: String,
    onBack: () -> Unit,
    listState: LazyListState,
    titleState: CollapsingTitleState,
    palette: ArtworkPalette,
    modifier: Modifier = Modifier,
    onMore: (() -> Unit)? = null,
    overscroll: OverscrollEffect? = null,
    heroUnderBar: Boolean = false,
    content: LazyListScope.() -> Unit,
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val fadePx = with(LocalDensity.current) { TITLE_FADE.toPx() }
    Box(modifier.fillMaxSize()) {
        PaletteTint(palette)
        LazyColumn(
            state = listState,
            overscrollEffect = overscroll,
            modifier = Modifier.fillMaxSize().testTag(DetailTags.LIST),
            contentPadding =
                PaddingValues(
                    top = if (heroUnderBar) 0.dp else statusTop + BAR_HEIGHT.withText(),
                    bottom = LocalBottomChromePadding.current + LumenTheme.dimens.sectionGap,
                ),
            content = content,
        )
        DetailTopBar(
            eyebrow = eyebrow,
            title = collapsedTitle,
            fraction = { titleState.fraction(listState, fadePx) },
            onBack = onBack,
            onMore = onMore,
            modifier =
                Modifier.onGloballyPositioned { coordinates ->
                    titleState.barBottom = coordinates.positionInRoot().y + coordinates.size.height
                },
        )
    }
}

@Composable
private fun DetailTopBar(
    eyebrow: String?,
    title: String,
    fraction: () -> Float,
    onBack: () -> Unit,
    onMore: (() -> Unit)?,
    modifier: Modifier,
) {
    val colors = LumenTheme.colors
    Box(modifier.fillMaxWidth().testTag(DetailTags.TOP_BAR)) {
        GlassSurface(
            modifier = Modifier.matchParentSize().graphicsLayer { alpha = fraction() },
            shape = RectangleShape,
            tone = GlassTone.Regular,
            shadow = false,
            border = false,
            sheen = false,
        )
        Row(
            Modifier
                .statusBarsPadding()
                .height(BAR_HEIGHT.withText())
                .padding(horizontal = BAR_PADDING),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassIconButton(
                icon = LumenIcons.ChevronLeft,
                contentDescription = stringResource(R.string.cd_back),
                onClick = onBack,
                size = BUBBLE,
                modifier = Modifier.testTag(DetailTags.BACK),
            )
            Spacer(Modifier.width(EYEBROW_GAP))
            Box(Modifier.weight(1f)) {
                if (eyebrow != null) {
                    EyebrowText(eyebrow, Modifier.graphicsLayer { alpha = 1f - fraction() })
                }
                Text(
                    title,
                    style = DetailText.rowTitle,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.graphicsLayer { alpha = fraction() }.testTag(DetailTags.BAR_TITLE),
                )
            }
            if (onMore != null) {
                GlassIconButton(
                    icon = LumenIcons.MoreHoriz,
                    contentDescription = stringResource(R.string.cd_more_options),
                    onClick = onMore,
                    size = BUBBLE,
                    modifier = Modifier.testTag(DetailTags.MORE),
                )
            }
        }
    }
}

@Composable
private fun BoxScope.PaletteTint(palette: ArtworkPalette) {
    val dark = LumenTheme.colors.isDark
    val strength = if (dark) TINT_DARK else TINT_LIGHT
    val colors = LumenTheme.colors
    val left = remember(palette, colors) { GlassContrast.readableWash(palette.vibrant, strength, colors) }
    val right = remember(palette, colors) { GlassContrast.readableWash(palette.lightVibrant, strength * TINT_SECOND, colors) }
    Box(
        Modifier
            .matchParentSize()
            .drawBehind {
                val radius = size.width * TINT_RADIUS
                drawCircle(
                    Brush.radialGradient(
                        listOf(palette.vibrant.copy(alpha = left), Color.Transparent),
                        center = Offset(size.width * TINT_LEFT_X, size.height * TINT_LEFT_Y),
                        radius = radius,
                    ),
                    radius = radius,
                    center = Offset(size.width * TINT_LEFT_X, size.height * TINT_LEFT_Y),
                )
                drawCircle(
                    Brush.radialGradient(
                        listOf(palette.lightVibrant.copy(alpha = right), Color.Transparent),
                        center = Offset(size.width * TINT_RIGHT_X, size.height * TINT_RIGHT_Y),
                        radius = radius,
                    ),
                    radius = radius,
                    center = Offset(size.width * TINT_RIGHT_X, size.height * TINT_RIGHT_Y),
                )
            }.testTag(DetailTags.TINT),
    )
}

@Composable
fun rememberDetailPalette(
    artwork: String?,
    fallback: ArtPalette,
): ArtworkPalette {
    val placeholder =
        remember(fallback) {
            ArtworkPalette(vibrant = fallback.mid, darkVibrant = fallback.deep, muted = fallback.mid, lightVibrant = fallback.light)
        }
    return rememberArtworkPalette(artwork, placeholder)
}

@Composable
fun DetailStatus(
    load: DetailLoad<*>,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    loading: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.fillMaxSize().statusBarsPadding()) {
        when (load) {
            DetailLoad.Loading -> {
                loading()
            }

            is DetailLoad.Failed -> {
                if (load.offline) {
                    OfflineState(Modifier.align(Alignment.Center))
                } else {
                    StatusMessage(
                        icon = LumenIcons.CloudOff,
                        title = stringResource(R.string.detail_failed_title),
                        body = stringResource(R.string.detail_failed_body),
                        onRetry = onRetry,
                    )
                }
            }

            DetailLoad.NotFound -> {
                StatusMessage(
                    icon = LumenIcons.MusicNote,
                    title = stringResource(R.string.detail_not_found_title),
                    body = stringResource(R.string.detail_not_found_body),
                    onRetry = null,
                )
            }

            is DetailLoad.Ready<*> -> {}
        }
        Row(Modifier.height(BAR_HEIGHT.withText()).padding(horizontal = BAR_PADDING), verticalAlignment = Alignment.CenterVertically) {
            GlassIconButton(
                icon = LumenIcons.ChevronLeft,
                contentDescription = stringResource(R.string.cd_back),
                onClick = onBack,
                size = BUBBLE,
                modifier = Modifier.testTag(DetailTags.BACK),
            )
        }
    }
}

@Composable
private fun BoxScope.StatusMessage(
    icon: ImageVector,
    title: String,
    body: String,
    onRetry: (() -> Unit)?,
) {
    Column(
        Modifier.align(Alignment.Center).padding(horizontal = LumenTheme.dimens.screenPadding).testTag(DetailTags.STATUS),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        EmptyState(icon = icon, title = title, body = body)
        if (onRetry != null) {
            Spacer(Modifier.height(RETRY_GAP))
            BubbleButton(
                text = stringResource(R.string.detail_retry),
                onClick = onRetry,
                leadingIcon = LumenIcons.Refresh,
                modifier = Modifier.testTag(DetailTags.RETRY),
            )
        }
    }
}

@Composable
fun DetailTitle(
    text: String,
    titleState: CollapsingTitleState,
    modifier: Modifier = Modifier,
) {
    Text(
        text,
        style = DetailText.title,
        color = LumenTheme.colors.textPrimary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier =
            modifier
                .collapsingTitle(titleState)
                .semantics { heading() }
                .testTag(DetailTags.TITLE),
    )
}

@Composable
fun DetailHairline(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(LumenTheme.colors.divider))
}

val DetailBarHeight: Dp = 56.dp
private val BAR_HEIGHT = DetailBarHeight
private val BAR_PADDING = 12.dp
private val BUBBLE = 36.dp
private val EYEBROW_GAP = 12.dp
private val TITLE_FADE = 32.dp
private val RETRY_GAP = 20.dp
private const val TINT_DARK = 0.34f
private const val TINT_LIGHT = 0.22f
private const val TINT_SECOND = 0.6f
private const val TINT_RADIUS = 0.95f
private const val TINT_LEFT_X = 0.2f
private const val TINT_LEFT_Y = 0.12f
private const val TINT_RIGHT_X = 0.9f
private const val TINT_RIGHT_Y = 0.32f
