package com.lumen.music.feature.library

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumen.music.R
import com.lumen.music.core.designsystem.backdrop.ArtworkPalette
import com.lumen.music.core.designsystem.component.ArtworkImage
import com.lumen.music.core.designsystem.component.LikedHeartOrb
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.glass.GlassIconButton
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.glass.GlassSwitch
import com.lumen.music.core.designsystem.glass.PlayBubble
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.core.motion.LumenHaptic
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.core.motion.rememberHaptics
import com.lumen.music.core.ui.overlay.LocalOverlayController
import com.lumen.music.domain.model.Track
import com.lumen.music.feature.detail.CollectionHeader
import com.lumen.music.feature.detail.CollectionOption
import com.lumen.music.feature.detail.DetailScaffold
import com.lumen.music.feature.detail.DetailTags
import com.lumen.music.feature.detail.collapsingTitle
import com.lumen.music.feature.detail.rememberCollapsingTitle
import com.lumen.music.feature.detail.showCollectionOptions
import com.lumen.music.feature.downloads.downloadStatusText
import com.lumen.music.feature.downloads.rememberDownloadPrompts
import com.lumen.music.feature.player.LocalPlayerSheets

@Composable
fun LikedSongsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LikedSongsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val overlays = LocalOverlayController.current
    val sheets = LocalPlayerSheets.current
    val title = stringResource(R.string.home_liked_songs)
    val subtitle = pluralStringResource(R.plurals.library_song_count, state.tracks.size, state.tracks.size)
    val queueLabel = stringResource(R.string.collection_options_add_to_queue)
    val addedAll = stringResource(R.string.detail_added_all)
    val queueIcon = LumenIcons.PlaylistAdd
    val prompts = rememberDownloadPrompts()
    val placeholder = rememberArtworkPlaceholder(LikedSongsViewModel.CONTEXT_KEY, null)
    LikedSongsContent(
        state = state,
        actions =
            LikedActions(
                onBack = onBack,
                onPlay = viewModel::play,
                onShuffle = viewModel::shuffle,
                onPlayFrom = viewModel::playFrom,
                onTrackOptions = { track -> sheets?.trackOptions(track) },
                onDownload = { enabled ->
                    if (enabled) viewModel.download(title, prompts.started) else prompts.confirmRemove(title) { viewModel.removeDownload() }
                },
                onMore = {
                    overlays.showCollectionOptions(
                        CollectionHeader(title, subtitle, null, placeholder),
                        listOf(
                            CollectionOption(queueIcon, queueLabel, DetailTags.OPTION_QUEUE) {
                                viewModel.addAllToQueue()
                                overlays.showToast(addedAll, null)
                            },
                        ),
                    )
                },
            ),
        modifier = modifier,
    )
}

@Composable
fun LikedSongsContent(
    state: LikedUiState,
    actions: LikedActions,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    val listState = rememberLazyListState()
    val titleState = rememberCollapsingTitle()
    val title = stringResource(R.string.home_liked_songs)
    val palette =
        ArtworkPalette(vibrant = colors.accent, darkVibrant = colors.bgDeep, muted = colors.accent, lightVibrant = colors.accentGradientEnd)
    Box(modifier.fillMaxSize().testTag(LibraryTags.LIKED)) {
        DetailScaffold(
            eyebrow = stringResource(R.string.liked_eyebrow),
            collapsedTitle = title,
            onBack = actions.onBack,
            onMore = actions.onMore.takeIf { state.tracks.isNotEmpty() },
            listState = listState,
            titleState = titleState,
            palette = palette,
        ) {
            item(key = "hero") {
                Box(Modifier.fillMaxWidth().padding(top = HERO_TOP), contentAlignment = Alignment.Center) {
                    LikedHeartOrb(Modifier.size(HERO).testTag(LibraryTags.LIKED_HERO))
                }
            }
            item(key = "title") {
                Column(Modifier.fillMaxWidth().padding(top = TITLE_TOP), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        title,
                        style =
                            LumenTheme.typography.bigTitle.copy(
                                fontSize = TITLE_SIZE.sp,
                                lineHeight = TITLE_LINE.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.collapsingTitle(titleState).semantics { heading() },
                    )
                    Text(
                        pluralStringResource(R.plurals.library_song_count, state.tracks.size, state.tracks.size),
                        style = LumenTheme.typography.body.copy(fontSize = COUNT_SIZE.sp),
                        color = colors.textSecondary,
                        modifier = Modifier.padding(top = COUNT_TOP),
                    )
                }
            }
            item(key = "actions") { HeroActions(state.tracks.isNotEmpty(), actions) }
            item(key = "download") { DownloadRow(state, actions.onDownload) }
            item(key = "songs_header") {
                Text(
                    stringResource(R.string.liked_songs_header),
                    style = LumenTheme.typography.sectionTitle.copy(fontSize = SECTION_SIZE.sp, fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    modifier =
                        Modifier
                            .padding(
                                horizontal = SIDE,
                            ).padding(top = SECTION_TOP, bottom = SECTION_BOTTOM)
                            .semantics { heading() },
                )
            }
            if (state.loaded && state.tracks.isEmpty()) {
                item(key = "empty") {
                    Column(Modifier.padding(horizontal = SIDE).testTag(LibraryTags.LIKED_EMPTY)) {
                        Text(stringResource(R.string.liked_empty_title), style = LumenTheme.typography.rowTitle, color = colors.textPrimary)
                        Text(stringResource(R.string.liked_empty_body), style = LumenTheme.typography.body, color = colors.textSecondary)
                    }
                }
            }
            itemsIndexed(state.tracks, key = { _, track -> track.key.value }) { index, track ->
                LikedTrackRow(track, onClick = { actions.onPlayFrom(index) }, onOptions = { actions.onTrackOptions(track) })
            }
        }
    }
}

@Composable
private fun HeroActions(
    enabled: Boolean,
    actions: LikedActions,
) {
    Row(
        Modifier.fillMaxWidth().padding(top = ACTIONS_TOP),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(SHUFFLE + ACTION_GAP))
        PlayBubble(
            isPlaying = false,
            onClick = { if (enabled) actions.onPlay() },
            size = PLAY,
            modifier = Modifier.testTag(LibraryTags.LIKED_PLAY),
        )
        Spacer(Modifier.width(ACTION_GAP))
        GlassIconButton(
            icon = LumenIcons.Shuffle,
            contentDescription = stringResource(R.string.cd_shuffle_play),
            onClick = actions.onShuffle,
            size = SHUFFLE,
            enabled = enabled,
            modifier = Modifier.testTag(LibraryTags.LIKED_SHUFFLE),
        )
    }
}

@Composable
private fun DownloadRow(
    state: LikedUiState,
    onDownload: (Boolean) -> Unit,
) {
    val colors = LumenTheme.colors
    GlassSurface(
        modifier =
            Modifier
                .padding(horizontal = SIDE)
                .padding(top = DOWNLOAD_TOP)
                .fillMaxWidth()
                .height(DOWNLOAD_HEIGHT.withText()),
        shape = LumenTheme.shapes.lg,
        tone = GlassTone.Regular,
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(Modifier.padding(horizontal = DOWNLOAD_PADDING), verticalAlignment = Alignment.CenterVertically) {
            Icon(LumenIcons.Download, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(DOWNLOAD_ICON))
            Spacer(Modifier.width(DOWNLOAD_GAP))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.liked_download),
                    style = LumenTheme.typography.rowTitle.copy(fontSize = DOWNLOAD_TEXT.sp, fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )
                if (state.downloading && state.download.exists) {
                    Text(
                        downloadStatusText(state.download, state.wifiOnly),
                        style = LumenTheme.typography.caption,
                        color = colors.textTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            GlassSwitch(
                checked = state.downloading,
                onCheckedChange = onDownload,
                enabled = state.loaded,
                modifier = Modifier.testTag(LibraryTags.LIKED_DOWNLOAD),
                label = stringResource(R.string.liked_download),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LikedTrackRow(
    track: Track,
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
            .height(TRACK_ROW.withText())
            .combinedClickable(
                onClick = onClick,
                onLongClickLabel = optionsLabel,
                onLongClick = {
                    haptics.perform(LumenHaptic.Confirm)
                    onOptions()
                },
            ).semantics {
                customActions =
                    listOf(
                        CustomAccessibilityAction(optionsLabel) {
                            onOptions()
                            true
                        },
                    )
            }.padding(start = SIDE, end = MORE_END)
            .testTag(LibraryTags.LIKED_TRACK),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ArtworkImage(
            track.artwork.thumbnail,
            contentDescription = null,
            modifier = Modifier.size(TRACK_ART),
            shape = LumenTheme.shapes.xs,
            placeholder = rememberArtworkPlaceholder(track.key.value, track.genre),
        )
        Spacer(Modifier.width(TRACK_GAP))
        Column(Modifier.weight(1f)) {
            Text(
                track.title,
                style = LumenTheme.typography.rowTitle.copy(fontSize = TRACK_TITLE.sp, fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                track.artist.name,
                style = LumenTheme.typography.body.copy(fontSize = TRACK_ARTIST.sp),
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            Modifier
                .size(MORE_TOUCH)
                .bubblyClickable(onClick = onOptions, onClickLabel = optionsLabel)
                .testTag(LibraryTags.LIKED_TRACK_MORE),
            contentAlignment = Alignment.Center,
        ) {
            Icon(LumenIcons.MoreHoriz, contentDescription = optionsLabel, tint = colors.textSecondary, modifier = Modifier.size(MORE_ICON))
        }
    }
}

private const val TITLE_SIZE = 38
private const val TITLE_LINE = 44
private const val COUNT_SIZE = 17
private const val SECTION_SIZE = 22
private const val DOWNLOAD_TEXT = 18
private const val TRACK_TITLE = 17
private const val TRACK_ARTIST = 14
private val SIDE = 21.dp
private val HERO_TOP = 8.dp
private val HERO = 176.dp
private val TITLE_TOP = 22.dp
private val COUNT_TOP = 4.dp
private val ACTIONS_TOP = 18.dp
private val PLAY = 62.dp
private val SHUFFLE = 42.dp
private val ACTION_GAP = 14.dp
private val DOWNLOAD_TOP = 26.dp
private val DOWNLOAD_HEIGHT = 60.dp
private val DOWNLOAD_PADDING = 18.dp
private val DOWNLOAD_ICON = 22.dp
private val DOWNLOAD_GAP = 14.dp
private val SECTION_TOP = 26.dp
private val SECTION_BOTTOM = 8.dp
private val TRACK_ROW = 57.dp
private val TRACK_ART = 42.dp
private val TRACK_GAP = 12.dp
private val MORE_END = 8.dp
private val MORE_TOUCH = 44.dp
private val MORE_ICON = 24.dp
