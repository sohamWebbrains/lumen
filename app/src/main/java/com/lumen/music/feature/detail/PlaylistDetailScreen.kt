package com.lumen.music.feature.detail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.GlassSectionHeader
import com.lumen.music.core.designsystem.component.MixArtSpec
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.ElasticOverscrollEffect
import com.lumen.music.core.motion.rememberHeroHandoff
import com.lumen.music.core.ui.overlay.LocalOverlayController
import com.lumen.music.domain.model.Track
import com.lumen.music.feature.downloads.DownloadTap
import com.lumen.music.feature.downloads.rememberDownloadPrompts
import com.lumen.music.feature.library.showConfirm
import com.lumen.music.feature.mix.rememberMixArt
import com.lumen.music.feature.player.LocalPlayerSheets
import com.lumen.music.navigation.ContentTarget

@Composable
fun PlaylistDetailScreen(
    onBack: () -> Unit,
    onOpen: (ContentTarget) -> Unit,
    modifier: Modifier = Modifier,
    onEdit: (String) -> Unit = {},
    viewModel: PlaylistDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val overlays = LocalOverlayController.current
    val context = LocalContext.current
    val sheets = LocalPlayerSheets.current
    val addedAll = stringResource(R.string.detail_added_all)
    val removeDownloadLabel = stringResource(R.string.downloads_remove)
    val prompts = rememberDownloadPrompts()
    val savedText = stringResource(R.string.detail_saved)
    val removedText = stringResource(R.string.detail_removed)
    val chooser = stringResource(R.string.detail_share_chooser)
    val queueLabel = stringResource(R.string.collection_options_add_to_queue)
    val shareLabel = stringResource(R.string.collection_options_share)
    val editLabel = stringResource(R.string.library_edit_playlist)
    val deleteLabel = stringResource(R.string.library_delete_playlist)
    val deleteBody = stringResource(R.string.library_delete_body)
    val deleteConfirm = stringResource(R.string.action_delete)
    val cancelLabel = stringResource(R.string.action_cancel)
    val deletedText = stringResource(R.string.library_deleted_toast)
    val deleteTitle =
        stringResource(
            R.string.library_delete_title,
            state.load.content
                ?.title
                .orEmpty(),
        )
    val queueIcon = LumenIcons.PlaylistAdd
    val editIcon = LumenIcons.Edit
    val deleteIcon = LumenIcons.Delete
    val shareIcon = LumenIcons.Share
    val removeDownloadIcon = LumenIcons.DownloadDone
    val detail = state.load.content
    val placeholder = playlistPlaceholder(detail, viewModel.key)
    val share = { detail?.shareUrl?.let { context.shareLink(detail.title, it, chooser) } ?: Unit }
    val removeDownload = { prompts.confirmRemove(detail?.title.orEmpty()) { viewModel.downloads.remove() } }
    val downloadTap =
        DownloadTap(
            start = { viewModel.downloads.start(prompts.started) },
            pause = viewModel.downloads::pause,
            resume = viewModel.downloads::resume,
            remove = removeDownload,
        )
    val actions =
        PlaylistDetailActions(
            onBack = onBack,
            onPlay = viewModel::play,
            onShuffle = viewModel::shuffle,
            onPlayFrom = viewModel::playFrom,
            onTrackOptions = { track -> sheets?.trackOptions(track) },
            onToggleSaved = {
                overlays.showToast(if (state.saved) removedText else savedText, null)
                viewModel.toggleSaved()
            },
            onDownload = { downloadTap.on(state.download) },
            onShare = share,
            onMore = {
                detail?.let { current ->
                    overlays.showCollectionOptions(
                        CollectionHeader(current.title, current.owner, current.artwork, placeholder),
                        buildList {
                            add(
                                CollectionOption(queueIcon, queueLabel, DetailTags.OPTION_QUEUE) {
                                    viewModel.addAllToQueue()
                                    overlays.showToast(addedAll, null)
                                },
                            )
                            if (state.download.exists) {
                                add(
                                    CollectionOption(removeDownloadIcon, removeDownloadLabel, DetailTags.OPTION_REMOVE_DOWNLOAD) {
                                        removeDownload()
                                    },
                                )
                            }
                            if (current.shareUrl != null) add(CollectionOption(shareIcon, shareLabel, DetailTags.OPTION_SHARE) { share() })
                            if (current.origin == PlaylistOrigin.Local) {
                                add(CollectionOption(editIcon, editLabel, DetailTags.OPTION_EDIT) { onEdit(current.key) })
                                add(
                                    CollectionOption(deleteIcon, deleteLabel, DetailTags.OPTION_DELETE) {
                                        overlays.showConfirm(deleteTitle, deleteBody, deleteConfirm, cancelLabel) {
                                            viewModel.deletePlaylist {
                                                overlays.showToast(deletedText, deleteIcon)
                                                onBack()
                                            }
                                        }
                                    },
                                )
                            }
                        },
                    )
                }
            },
            onRetry = viewModel::retry,
        )
    PlaylistDetailContent(state, actions, placeholder, modifier)
}

@Composable
private fun playlistPlaceholder(
    detail: PlaylistDetail?,
    key: String,
): MixArtSpec {
    val mix = detail?.mix
    return if (mix != null) rememberMixArt(mix) else rememberArtworkPlaceholder(key, null)
}

@Composable
fun PlaylistDetailContent(
    state: PlaylistDetailUiState,
    actions: PlaylistDetailActions,
    placeholder: MixArtSpec,
    modifier: Modifier = Modifier,
) {
    val detail = state.load.content
    val hero = rememberHeroHandoff(loaded = detail != null)
    val eyebrow = stringResource(if (detail?.mix != null) R.string.detail_eyebrow_mix else R.string.detail_eyebrow_playlist)
    Box(modifier.fillMaxSize().testTag(DetailTags.PLAYLIST)) {
        if (detail == null || hero.holding) {
            DetailStatus(if (detail == null) state.load else DetailLoad.Loading, actions.onBack, actions.onRetry) {
                DetailShimmer(
                    coverSize = COVER,
                    rows = SHIMMER_ROWS,
                    arriving = hero.takeIf { it.arriving != null },
                    placeholder = placeholder,
                )
            }
            return@Box
        }
        val listState = rememberLazyListState()
        val overscroll = rememberOverscrollEffect()
        val titleState = rememberCollapsingTitle()
        DetailScaffold(
            eyebrow = eyebrow,
            collapsedTitle = detail.title,
            onBack = actions.onBack,
            onMore = actions.onMore,
            listState = listState,
            titleState = titleState,
            palette = rememberDetailPalette(detail.artwork, placeholder.palette),
            overscroll = overscroll,
        ) {
            item(key = "cover") {
                CoverHero(
                    detail.artwork,
                    placeholder,
                    COVER,
                    listState,
                    overscroll as? ElasticOverscrollEffect,
                    coverModifier = hero.modifier,
                )
            }
            item(key = "title") {
                DetailTitle(detail.title, titleState, Modifier.padding(horizontal = SIDE).padding(top = TITLE_TOP))
            }
            item(key = "meta") { PlaylistMeta(detail) }
            item(key = "actions") {
                DetailActionRow(
                    state =
                        ActionRowState(
                            saved = state.saved,
                            canSave = detail.canSave,
                            canShare = detail.shareUrl != null,
                            download = state.download,
                        ),
                    callbacks =
                        ActionRowCallbacks(
                            onToggleSaved = actions.onToggleSaved,
                            onDownload = actions.onDownload,
                            onShare = actions.onShare,
                            onMore = actions.onMore,
                            onShuffle = actions.onShuffle,
                            onPlay = actions.onPlay,
                        ),
                    enabled = detail.tracks.isNotEmpty(),
                    modifier = Modifier.padding(horizontal = SIDE).padding(top = ACTIONS_TOP),
                )
            }
            item(key = "tracks_header") {
                GlassSectionHeader(
                    stringResource(R.string.detail_tracks),
                    Modifier.padding(horizontal = SIDE).padding(top = HEADER_TOP),
                    titleStyle = DetailText.section,
                )
                Spacer(Modifier.height(HEADER_BOTTOM))
            }
            if (detail.tracks.isEmpty()) {
                item(key = "empty") { EmptyTracks() }
            }
            itemsIndexed(detail.tracks, key = { index, track -> "${track.key.value}#$index" }) { index, track ->
                DetailTrackRow(index + 1, track, PlaylistRowStyle, { actions.onPlayFrom(index) }, { actions.onTrackOptions(track) })
            }
        }
    }
}

@Composable
private fun PlaylistMeta(detail: PlaylistDetail) {
    val owner =
        when (detail.origin) {
            PlaylistOrigin.Remote -> detail.owner
            PlaylistOrigin.Local -> stringResource(R.string.detail_owner_you)
            PlaylistOrigin.Mix -> stringResource(R.string.detail_owner_lumen)
        }
    val duration = detail.durationMs?.let { totalDurationText(it) }
    MetaLine(
        parts = listOfNotNull(owner, trackCountText(detail.trackCount), duration),
        avatar = detail.ownerAvatar,
        avatarSeed = if (detail.origin == PlaylistOrigin.Remote && owner != null) owner else null,
        modifier = Modifier.padding(horizontal = SIDE).padding(top = META_TOP),
    )
}

@Composable
fun EmptyTracks(modifier: Modifier = Modifier) {
    Text(
        stringResource(R.string.detail_empty_tracks),
        style = LumenTheme.typography.body,
        color = LumenTheme.colors.textSecondary,
        modifier = modifier.padding(horizontal = SIDE, vertical = EMPTY_VERTICAL),
    )
}

private const val SHIMMER_ROWS = 4
private val COVER = 210.dp
private val SIDE = 21.dp
private val TITLE_TOP = 12.dp
private val META_TOP = 10.dp
private val ACTIONS_TOP = 8.dp
private val HEADER_TOP = 18.dp
private val HEADER_BOTTOM = 4.dp
private val EMPTY_VERTICAL = 16.dp
