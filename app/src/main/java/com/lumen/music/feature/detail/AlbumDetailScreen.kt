package com.lumen.music.feature.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.component.GlassSectionHeader
import com.lumen.music.core.designsystem.component.MixArtSpec
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.ElasticOverscrollEffect
import com.lumen.music.core.motion.rememberHeroHandoff
import com.lumen.music.core.ui.overlay.LocalOverlayController
import com.lumen.music.domain.model.Album
import com.lumen.music.domain.model.Track
import com.lumen.music.feature.downloads.DownloadTap
import com.lumen.music.feature.downloads.rememberDownloadPrompts
import com.lumen.music.feature.player.LocalPlayerSheets
import com.lumen.music.navigation.ContentTarget
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun AlbumDetailScreen(
    onBack: () -> Unit,
    onOpen: (ContentTarget) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AlbumDetailViewModel = hiltViewModel(),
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
    val artistLabel = stringResource(R.string.collection_options_go_to_artist)
    val queueIcon = LumenIcons.PlaylistAdd
    val shareIcon = LumenIcons.Share
    val artistIcon = LumenIcons.Person
    val removeDownloadIcon = LumenIcons.DownloadDone
    val album = state.load.content?.album
    val placeholder = rememberArtworkPlaceholder(viewModel.key, album?.tracks?.firstOrNull()?.genre)
    val share = { album?.shareUrl?.let { context.shareLink(album.title, it, chooser) } ?: Unit }
    val removeDownload = { prompts.confirmRemove(album?.title.orEmpty()) { viewModel.downloads.remove() } }
    val downloadTap =
        DownloadTap(
            start = { viewModel.downloads.start(prompts.started) },
            pause = viewModel.downloads::pause,
            resume = viewModel.downloads::resume,
            remove = removeDownload,
        )
    val actions =
        AlbumDetailActions(
            onBack = onBack,
            onPlay = viewModel::play,
            onShuffle = viewModel::shuffle,
            onPlayFrom = viewModel::playFrom,
            onTrackOptions = { track -> sheets?.trackOptions(track, showAlbum = false) },
            onToggleSaved = {
                overlays.showToast(if (state.saved) removedText else savedText, null)
                viewModel.toggleSaved()
            },
            onDownload = { downloadTap.on(state.download) },
            onShare = share,
            onMore = {
                album?.let { current ->
                    overlays.showCollectionOptions(
                        CollectionHeader(current.title, current.artist.name, current.artwork.best, placeholder),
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
                            add(
                                CollectionOption(
                                    artistIcon,
                                    artistLabel,
                                    DetailTags.OPTION_ARTIST,
                                ) { onOpen(ContentTarget.Artist(current.artist.key)) },
                            )
                        },
                    )
                }
            },
            onOpen = onOpen,
            onRetry = viewModel::retry,
        )
    AlbumDetailContent(state, actions, placeholder, modifier)
}

@Composable
fun AlbumDetailContent(
    state: AlbumDetailUiState,
    actions: AlbumDetailActions,
    placeholder: MixArtSpec,
    modifier: Modifier = Modifier,
) {
    val detail = state.load.content
    val hero = rememberHeroHandoff(loaded = detail != null)
    Box(modifier.fillMaxSize().testTag(DetailTags.ALBUM)) {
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
        val album = detail.album
        val listState = rememberLazyListState()
        val overscroll = rememberOverscrollEffect()
        val titleState = rememberCollapsingTitle()
        DetailScaffold(
            eyebrow = stringResource(R.string.detail_eyebrow_album),
            collapsedTitle = album.title,
            onBack = actions.onBack,
            onMore = actions.onMore,
            listState = listState,
            titleState = titleState,
            palette = rememberDetailPalette(album.artwork.best, placeholder.palette),
            overscroll = overscroll,
        ) {
            item(key = "cover") {
                CoverHero(
                    album.artwork.best,
                    placeholder,
                    COVER,
                    listState,
                    overscroll as? ElasticOverscrollEffect,
                    coverModifier = hero.modifier,
                )
            }
            item(key = "title") { DetailTitle(album.title, titleState, Modifier.padding(horizontal = SIDE).padding(top = TITLE_TOP)) }
            item(key = "meta") {
                MetaLine(
                    parts =
                        listOfNotNull(
                            album.artist.name,
                            album.releaseDate?.year?.toString(),
                            stringResource(R.string.detail_album_type),
                        ),
                    avatar = detail.artistAvatar,
                    avatarSeed = album.artist.key,
                    modifier = Modifier.padding(horizontal = SIDE).padding(top = META_TOP),
                )
            }
            item(key = "actions") {
                DetailActionRow(
                    state =
                        ActionRowState(
                            saved = state.saved,
                            canSave = true,
                            canShare = album.shareUrl != null,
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
                    enabled = album.tracks.isNotEmpty(),
                    modifier = Modifier.padding(horizontal = SIDE).padding(top = ACTIONS_TOP),
                )
            }
            item(key = "released") { ReleaseHeader(album) }
            if (album.tracks.isEmpty()) item(key = "empty") { EmptyTracks() }
            itemsIndexed(album.tracks, key = { index, track -> "${track.key.value}#$index" }) { index, track ->
                DetailTrackRow(index + 1, track, AlbumRowStyle, { actions.onPlayFrom(index) }, { actions.onTrackOptions(track) })
            }
            if (detail.moreByArtist.isNotEmpty()) {
                item(
                    key = "more",
                ) { MoreByArtist(detail.moreByArtist, actions.onOpen) { actions.onOpen(ContentTarget.Artist(album.artist.key)) } }
            }
        }
    }
}

@Composable
private fun ReleaseHeader(album: Album) {
    val released = album.releaseDate?.let { stringResource(R.string.detail_released, formatReleaseDate(it)) }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = SIDE).padding(top = RELEASED_TOP, bottom = RELEASED_BOTTOM),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) { if (released != null) EyebrowText(released) }
        Text(trackCountText(album.trackCount), style = DetailText.rowSecondary, color = LumenTheme.colors.textSecondary)
    }
}

@Composable
private fun formatReleaseDate(date: LocalDate): String {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) { DateTimeFormatter.ofPattern(RELEASE_PATTERN, locale) }
    return date.format(formatter)
}

@Composable
private fun MoreByArtist(
    albums: List<Album>,
    onOpen: (ContentTarget) -> Unit,
    onSeeArtist: () -> Unit,
) {
    GlassSectionHeader(
        stringResource(R.string.detail_more_by_artist),
        Modifier.padding(horizontal = SIDE).padding(top = MORE_TOP, bottom = MORE_HEADER_BOTTOM),
        onMore = onSeeArtist,
        titleStyle = DetailText.section,
    )
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cardWidth = (maxWidth - SIDE * 2 - CARD_GAP) / 2
        LazyRow(
            contentPadding = PaddingValues(horizontal = SIDE),
            horizontalArrangement = Arrangement.spacedBy(CARD_GAP),
        ) {
            items(albums, key = { it.key }) { album ->
                CollectionCard(
                    title = album.title,
                    artwork = album.artwork.best,
                    seed = album.key,
                    width = cardWidth,
                    height = CARD_HEIGHT,
                    onClick = { onOpen(ContentTarget.Album(album.key)) },
                )
            }
        }
    }
}

private const val SHIMMER_ROWS = 5
private const val RELEASE_PATTERN = "d MMMM yyyy"
private val COVER = 181.dp
private val SIDE = 21.dp
private val TITLE_TOP = 12.dp
private val META_TOP = 8.dp
private val ACTIONS_TOP = 8.dp
private val RELEASED_TOP = 26.dp
private val RELEASED_BOTTOM = 6.dp
private val MORE_TOP = 40.dp
private val MORE_HEADER_BOTTOM = 8.dp
private val CARD_GAP = 8.dp
private val CARD_HEIGHT = 80.dp
