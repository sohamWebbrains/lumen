package com.lumen.music.feature.library

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.ArtworkImage
import com.lumen.music.core.designsystem.component.BubbleClusterOrb
import com.lumen.music.core.designsystem.component.CircleAvatar
import com.lumen.music.core.designsystem.component.EmptyState
import com.lumen.music.core.designsystem.component.LikedHeartTile
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.glass.GlassChip
import com.lumen.music.core.designsystem.glass.GlassChipSize
import com.lumen.music.core.designsystem.glass.GlassIconButton
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.glass.GlassTextField
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.BubbleInState
import com.lumen.music.core.motion.BubblyIndication
import com.lumen.music.core.motion.LumenHaptic
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.core.motion.rememberArtworkHandoff
import com.lumen.music.core.motion.rememberBubbleInState
import com.lumen.music.core.motion.rememberHaptics
import com.lumen.music.core.motion.staggeredBubbleIn
import com.lumen.music.core.ui.overlay.LocalOverlayController
import com.lumen.music.domain.model.LibraryFilter
import com.lumen.music.domain.model.LibraryItem
import com.lumen.music.domain.model.LibraryItemKind
import com.lumen.music.domain.model.LibrarySort
import com.lumen.music.feature.shell.LocalBottomChromePadding
import com.lumen.music.feature.shell.LumenRootTags
import com.lumen.music.navigation.ContentTarget

@Composable
internal fun LikedRow(
    count: Int,
    onClick: () -> Unit,
) {
    val subtitle = stringResource(R.string.library_subtitle, stringResource(R.string.library_pinned), songCount(count))
    LibraryRowFrame(
        title = stringResource(R.string.home_liked_songs),
        subtitle = subtitle,
        onClick = onClick,
        onLongClick = null,
        art = { LikedHeartTile(Modifier.size(ROW_ART), LumenTheme.shapes.xs) },
        pinned = true,
        modifier = Modifier.testTag(LibraryTags.LIKED_ROW),
    )
}

@Composable
internal fun LibraryRow(
    item: LibraryItem,
    actions: LibraryActions,
) {
    val handoff = rememberArtworkHandoff(item.artwork)
    LibraryRowFrame(
        title = item.title,
        subtitle = subtitleOf(item),
        onClick = handoff.opening { actions.onOpen(item) },
        onLongClick = { actions.onOptions(item) },
        art = { ItemArt(item, handoff.modifier.size(ROW_ART)) },
        pinned = item.pinned,
        modifier = Modifier.testTag(LibraryTags.ITEM),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryRowFrame(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    art: @Composable () -> Unit,
    pinned: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    val haptics = rememberHaptics()
    val optionsLabel = stringResource(R.string.cd_item_options, title)
    GlassSurface(
        modifier =
            modifier
                .fillMaxWidth()
                .height(ROW_HEIGHT.withText())
                .combinedClickable(
                    interactionSource = null,
                    indication = BubblyIndication.Subtle,
                    onClick = onClick,
                    onLongClickLabel = optionsLabel.takeIf { onLongClick != null },
                    onLongClick =
                        onLongClick?.let { action ->
                            {
                                haptics.perform(LumenHaptic.Confirm)
                                action()
                            }
                        },
                ).then(
                    if (onLongClick != null) {
                        Modifier.semantics {
                            customActions =
                                listOf(
                                    CustomAccessibilityAction(optionsLabel) {
                                        onLongClick()
                                        true
                                    },
                                )
                        }
                    } else {
                        Modifier
                    },
                ),
        shape = LumenTheme.shapes.lg,
        tone = GlassTone.Regular,
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(Modifier.padding(start = ROW_START, end = ROW_END), verticalAlignment = Alignment.CenterVertically) {
            art()
            Spacer(Modifier.width(ROW_ART_GAP))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = LumenTheme.typography.rowTitle.copy(fontSize = ROW_TITLE.sp, fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    subtitle,
                    style = LumenTheme.typography.body.copy(fontSize = ROW_SUBTITLE.sp),
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(ROW_ART_GAP))
            if (pinned) {
                Icon(
                    LumenIcons.PushPin,
                    contentDescription = stringResource(R.string.cd_pinned),
                    tint = colors.textPrimary,
                    modifier = Modifier.size(TRAILING).testTag(LibraryTags.PIN_ICON),
                )
            } else {
                Icon(LumenIcons.ChevronRight, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(TRAILING))
            }
        }
    }
}

@Composable
internal fun LikedCard(
    count: Int,
    onClick: () -> Unit,
) {
    LibraryCardFrame(
        title = stringResource(R.string.home_liked_songs),
        subtitle = stringResource(R.string.library_subtitle, stringResource(R.string.library_pinned), songCount(count)),
        onClick = onClick,
        onLongClick = null,
        modifier = Modifier.testTag(LibraryTags.LIKED_ROW),
    ) { LikedHeartTile(Modifier.fillMaxWidth().aspectRatio(1f), LumenTheme.shapes.lg) }
}

@Composable
internal fun LibraryCard(
    item: LibraryItem,
    actions: LibraryActions,
) {
    val handoff = rememberArtworkHandoff(item.artwork)
    LibraryCardFrame(
        title = item.title,
        subtitle = subtitleOf(item),
        onClick = handoff.opening { actions.onOpen(item) },
        onLongClick = { actions.onOptions(item) },
        modifier = Modifier.testTag(LibraryTags.ITEM),
    ) { ItemArt(item, handoff.modifier.fillMaxWidth().aspectRatio(1f), large = true) }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryCardFrame(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    art: @Composable () -> Unit,
) {
    val colors = LumenTheme.colors
    val haptics = rememberHaptics()
    Column(
        modifier
            .fillMaxWidth()
            .combinedClickable(
                interactionSource = null,
                indication = BubblyIndication.Regular,
                onClick = onClick,
                onLongClickLabel = onLongClick?.let { stringResource(R.string.cd_item_options, title) },
                onLongClick =
                    onLongClick?.let { action ->
                        {
                            haptics.perform(LumenHaptic.Confirm)
                            action()
                        }
                    },
            ),
    ) {
        art()
        Text(
            title,
            style = LumenTheme.typography.rowTitle.copy(fontSize = CARD_TITLE.sp, fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = CARD_TEXT_TOP),
        )
        Text(
            subtitle,
            style = LumenTheme.typography.body.copy(fontSize = CARD_SUBTITLE.sp),
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun ItemArt(
    item: LibraryItem,
    modifier: Modifier,
    large: Boolean = false,
) {
    val shape =
        when {
            item.kind == LibraryItemKind.Artist -> LumenTheme.shapes.circle
            large -> LumenTheme.shapes.lg
            else -> LumenTheme.shapes.xs
        }
    ArtworkImage(
        item.artwork,
        contentDescription = null,
        modifier = modifier,
        shape = shape,
        placeholder = rememberArtworkPlaceholder(item.key, null),
    )
}

@Composable
fun subtitleOf(item: LibraryItem): String {
    val kind =
        stringResource(
            when (item.kind) {
                LibraryItemKind.Playlist -> R.string.library_kind_playlist
                LibraryItemKind.Album -> R.string.library_kind_album
                LibraryItemKind.Artist -> R.string.library_kind_artist
            },
        )
    val detail =
        when {
            item.kind == LibraryItemKind.Artist -> null
            item.local -> pluralStringResource(R.plurals.detail_track_count, item.trackCount ?: 0, item.trackCount ?: 0)
            else -> item.creator?.takeIf { it.isNotBlank() }
        }
    return if (detail == null) kind else stringResource(R.string.library_subtitle, kind, detail)
}

@Composable
private fun songCount(count: Int): String = pluralStringResource(R.plurals.library_song_count, count, count)

private const val ROW_TITLE = 18
private const val ROW_SUBTITLE = 15
private const val CARD_TITLE = 16
private const val CARD_SUBTITLE = 14
private val ROW_HEIGHT = 60.dp
private val ROW_ART = 43.dp
private val ROW_START = 11.dp
private val ROW_END = 16.dp
private val ROW_ART_GAP = 13.dp
private val TRAILING = 22.dp
private val CARD_TEXT_TOP = 8.dp
