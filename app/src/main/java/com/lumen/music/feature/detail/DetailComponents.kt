package com.lumen.music.feature.detail

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.ArtworkImage
import com.lumen.music.core.designsystem.component.CircleAvatar
import com.lumen.music.core.designsystem.component.MixArtSpec
import com.lumen.music.core.designsystem.component.mixArt
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.glass.GlassCard
import com.lumen.music.core.designsystem.glass.GlassIconButton
import com.lumen.music.core.designsystem.glass.LikeButton
import com.lumen.music.core.designsystem.glass.PlayBubble
import com.lumen.music.core.designsystem.glass.formatDuration
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.ElasticOverscrollEffect
import com.lumen.music.core.motion.LumenHaptic
import com.lumen.music.core.motion.rememberArtworkHandoff
import com.lumen.music.core.motion.rememberHaptics
import com.lumen.music.domain.model.DownloadSummary
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.text.DurationFormat
import com.lumen.music.feature.downloads.DownloadButton

@Composable
fun CoverHero(
    artwork: String?,
    placeholder: MixArtSpec,
    size: Dp,
    listState: LazyListState,
    overscroll: ElasticOverscrollEffect?,
    modifier: Modifier = Modifier,
    coverModifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(COVER_RADIUS)
    val sizePx = with(LocalDensity.current) { size.toPx() }
    Column(
        modifier
            .fillMaxWidth()
            .graphicsLayer {
                val scrolled = if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset.toFloat() else 0f
                translationY = scrolled * PARALLAX
                val pull = overscroll?.visualOffset?.y?.coerceAtLeast(0f) ?: 0f
                val zoom = 1f + (pull / sizePx).coerceIn(0f, 1f) * STRETCH_ZOOM
                scaleX = zoom
                scaleY = zoom
                transformOrigin = TransformOrigin(CENTER, 0f)
            }.testTag(DetailTags.COVER),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        GlassCard(modifier = coverModifier.size(size), shape = shape, tone = GlassTone.Thin) {
            ArtworkImage(artwork, contentDescription = null, modifier = Modifier.fillMaxSize(), shape = shape, placeholder = placeholder)
        }
        Box(
            Modifier
                .size(width = size * REFLECTION_WIDTH, height = REFLECTION_HEIGHT)
                .clipToBounds()
                .wrapContentHeight(Alignment.Top, unbounded = true)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        Brush.verticalGradient(listOf(Color.Black.copy(alpha = REFLECTION_ALPHA), Color.Transparent)),
                        blendMode = BlendMode.DstIn,
                    )
                },
        ) {
            ArtworkImage(
                artwork,
                contentDescription = null,
                modifier =
                    Modifier
                        .requiredHeight(size)
                        .fillMaxWidth()
                        .graphicsLayer { scaleY = -1f },
                shape = shape,
                placeholder = placeholder,
            )
        }
    }
}

@Composable
fun MixCoverArt(
    spec: MixArtSpec,
    modifier: Modifier = Modifier,
) {
    Box(modifier.mixArt(spec))
}

@Composable
fun MetaLine(
    parts: List<String>,
    avatar: String?,
    avatarSeed: String?,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    Row(modifier.fillMaxWidth().testTag(DetailTags.META), verticalAlignment = Alignment.CenterVertically) {
        if (avatarSeed != null) {
            CircleAvatar(
                model = avatar,
                contentDescription = null,
                size = META_AVATAR,
                placeholder = rememberArtworkPlaceholder(avatarSeed, null),
            )
            Spacer(Modifier.width(META_GAP))
        }
        Text(
            parts.filter { it.isNotBlank() }.joinToString(SEPARATOR),
            style = DetailText.meta,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

data class ActionRowState(
    val saved: Boolean,
    val canSave: Boolean,
    val canShare: Boolean,
    val canDownload: Boolean = true,
    val download: DownloadSummary = DownloadSummary.None,
)

data class ActionRowCallbacks(
    val onToggleSaved: () -> Unit = {},
    val onDownload: () -> Unit = {},
    val onShare: () -> Unit = {},
    val onMore: () -> Unit = {},
    val onShuffle: () -> Unit = {},
    val onPlay: () -> Unit = {},
)

@Composable
fun DetailActionRow(
    state: ActionRowState,
    callbacks: ActionRowCallbacks,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().testTag(DetailTags.ACTIONS),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ACTION_GAP),
    ) {
        if (state.canSave) {
            LikeButton(liked = state.saved, onLikedChange = {
                callbacks.onToggleSaved()
            }, size = ACTION_SIZE, modifier = Modifier.testTag(DetailTags.SAVE))
        }
        if (state.canDownload) {
            DownloadButton(
                state.download,
                callbacks.onDownload,
                size = ACTION_SIZE,
                enabled = enabled,
                modifier = Modifier.testTag(DetailTags.DOWNLOAD),
            )
        }
        if (state.canShare) {
            GlassIconButton(
                LumenIcons.Share,
                stringResource(R.string.cd_share),
                callbacks.onShare,
                size = ACTION_SIZE,
                modifier = Modifier.testTag(DetailTags.SHARE),
            )
        }
        GlassIconButton(
            LumenIcons.MoreHoriz,
            stringResource(R.string.cd_more_options),
            callbacks.onMore,
            size = ACTION_SIZE,
            modifier = Modifier.testTag(DetailTags.ROW_MORE),
        )
        Spacer(Modifier.weight(1f))
        GlassIconButton(
            LumenIcons.Shuffle,
            stringResource(R.string.cd_shuffle_play),
            callbacks.onShuffle,
            size = SHUFFLE_SIZE,
            enabled = enabled,
            modifier = Modifier.testTag(DetailTags.SHUFFLE),
        )
        Spacer(Modifier.width(PLAY_GAP))
        PlayBubble(isPlaying = false, onClick = callbacks.onPlay, size = PLAY_SIZE, modifier = Modifier.testTag(DetailTags.PLAY))
    }
}

data class TrackRowStyle(
    val showArt: Boolean,
    val showArtist: Boolean,
    val height: Dp,
    val artSize: Dp = ROW_ART,
)

val PlaylistRowStyle = TrackRowStyle(showArt = true, showArtist = true, height = 52.dp, artSize = 34.dp)
val AlbumRowStyle = TrackRowStyle(showArt = false, showArtist = false, height = 48.dp)
val PopularRowStyle = TrackRowStyle(showArt = true, showArtist = false, height = 48.dp, artSize = 27.dp)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DetailTrackRow(
    number: Int,
    track: Track,
    style: TrackRowStyle,
    onClick: () -> Unit,
    onOptions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    val haptics = rememberHaptics()
    val optionsLabel = stringResource(R.string.cd_track_options, track.title)
    Row(
        modifier
            .fillMaxWidth()
            .height(style.height.withText())
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptics.perform(LumenHaptic.Confirm)
                    onOptions()
                },
                onLongClickLabel = optionsLabel,
            ).semantics {
                customActions =
                    listOf(
                        CustomAccessibilityAction(optionsLabel) {
                            onOptions()
                            true
                        },
                    )
            }.padding(horizontal = LumenTheme.dimens.screenPadding)
            .testTag(DetailTags.TRACK),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            number.toString().padStart(2, '0'),
            maxLines = 1,
            style = DetailText.rowSecondary,
            color = colors.textTertiary,
            modifier = Modifier.widthIn(min = NUMBER_WIDTH),
        )
        if (style.showArt) {
            ArtworkImage(
                track.artwork.thumbnail,
                contentDescription = null,
                modifier = Modifier.size(style.artSize),
                shape = LumenTheme.shapes.xs,
                placeholder = rememberArtworkPlaceholder(track.key.value, track.genre),
            )
            Spacer(Modifier.width(ART_GAP))
        }
        Column(Modifier.weight(1f)) {
            Text(track.title, style = DetailText.rowTitle, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (style.showArtist) {
                Text(
                    track.artist.name,
                    style = DetailText.rowSecondary,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(
            formatDuration(track.durationMs),
            style = DetailText.rowSecondary,
            color = colors.textSecondary,
            modifier = Modifier.padding(start = ART_GAP, end = DURATION_END),
        )
    }
}

@Composable
fun CollectionCard(
    title: String,
    artwork: String?,
    seed: String,
    width: Dp,
    height: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    titleSize: Int = CARD_TITLE,
    opensPage: Boolean = true,
) {
    val shape = LumenTheme.shapes.sm
    val handoff = rememberArtworkHandoff(artwork, enabled = opensPage)
    GlassCard(
        modifier = modifier.width(width).height(height.withText()).testTag(DetailTags.CARD),
        onClick = handoff.opening(onClick),
        shape = shape,
        tone = GlassTone.Thin,
        depth = BubbleDepth.Regular,
    ) {
        ArtworkImage(
            artwork,
            contentDescription = null,
            modifier = handoff.modifier.fillMaxSize(),
            shape = shape,
            placeholder = rememberArtworkPlaceholder(seed, null),
        )
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(
                        Brush.verticalGradient(
                            CARD_SCRIM_START to Color.Transparent,
                            1f to Color.Black.copy(alpha = CARD_SCRIM),
                        ),
                    )
                },
        )
        Text(
            title,
            style =
                LumenTheme.typography.sectionTitle.copy(
                    fontSize = titleSize.sp,
                    lineHeight = (titleSize + TITLE_LEADING).sp,
                    fontWeight = FontWeight.Bold,
                ),
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = CARD_INSET, vertical = CARD_BOTTOM),
        )
    }
}

@Composable
fun trackCountText(count: Int): String = pluralStringResource(R.plurals.detail_track_count, count, count)

@Composable
fun totalDurationText(durationMs: Long): String {
    val parts = remember(durationMs) { DurationFormat.total(durationMs) }
    return if (parts.hours > 0) {
        stringResource(R.string.detail_duration_hours, parts.hours.toInt(), parts.minutes.toInt())
    } else {
        stringResource(R.string.detail_duration_minutes, parts.minutes.toInt().coerceAtLeast(1))
    }
}

object DetailTags {
    const val PLAYLIST = "detail_playlist"
    const val ALBUM = "detail_album"
    const val ARTIST = "detail_artist"
    const val LIST = "detail_list"
    const val TOP_BAR = "detail_top_bar"
    const val BAR_TITLE = "detail_bar_title"
    const val BACK = "detail_back"
    const val MORE = "detail_more"
    const val TINT = "detail_tint"
    const val STATUS = "detail_status"
    const val RETRY = "detail_retry"
    const val TITLE = "detail_title"
    const val COVER = "detail_cover"
    const val META = "detail_meta"
    const val ACTIONS = "detail_actions"
    const val SAVE = "detail_save"
    const val DOWNLOAD = "detail_download"
    const val SHARE = "detail_share"
    const val ROW_MORE = "detail_row_more"
    const val SHUFFLE = "detail_shuffle"
    const val PLAY = "detail_play"
    const val TRACK = "detail_track"
    const val CARD = "detail_card"
    const val FOLLOW = "detail_follow"
    const val RELATED = "detail_related"
    const val ABOUT = "detail_about"
    const val DISCOGRAPHY_TAB = "detail_discography_"
    const val SHIMMER = "detail_shimmer"
    const val ARRIVING = "detail_arriving"
    const val COLLECTION_OPTIONS = "detail_collection_options"
    const val OPTION_QUEUE = "detail_option_queue"
    const val OPTION_SHARE = "detail_option_share"
    const val OPTION_EDIT = "detail_option_edit"
    const val OPTION_DELETE = "detail_option_delete"
    const val OPTION_REMOVE_DOWNLOAD = "detail_option_remove_download"
    const val OPTION_ARTIST = "detail_option_artist"
}

private const val SEPARATOR = "  ·  "
private const val PARALLAX = 0.5f
private const val STRETCH_ZOOM = 0.3f
private const val CENTER = 0.5f
private const val REFLECTION_WIDTH = 0.86f
private const val REFLECTION_ALPHA = 0.28f
private const val CARD_TITLE = 18
private const val TITLE_LEADING = 4
private const val CARD_SCRIM = 0.55f
private const val CARD_SCRIM_START = 0.35f
private val COVER_RADIUS = 28.dp
private val REFLECTION_HEIGHT = 22.dp
private val META_AVATAR = 22.dp
private val META_GAP = 8.dp
private val ACTION_SIZE = 32.dp
private val ACTION_GAP = 9.dp
private val SHUFFLE_SIZE = 34.dp
private val PLAY_SIZE = 51.dp
private val PLAY_GAP = 17.dp
private val ROW_ART = 34.dp
private val DURATION_END = 8.dp
private val ART_GAP = 11.dp
private val NUMBER_WIDTH = 25.dp
private val CARD_INSET = 9.dp
private val CARD_BOTTOM = 11.dp
