package com.lumen.music.feature.downloads

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.ArtworkImage
import com.lumen.music.core.designsystem.component.EmptyState
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.component.LikedHeartTile
import com.lumen.music.core.designsystem.component.ProgressRing
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.glass.GlassIconButton
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.StretchyPullRefresh
import com.lumen.music.core.motion.SwipeToRemove
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.core.motion.rememberArtworkHandoff
import com.lumen.music.data.local.StorageUsage
import com.lumen.music.domain.model.DownloadKind
import com.lumen.music.domain.model.DownloadPhase
import com.lumen.music.domain.model.DownloadedCollection
import com.lumen.music.domain.model.DownloadedSong
import com.lumen.music.domain.text.ByteFormat
import com.lumen.music.feature.detail.trackCountText
import com.lumen.music.feature.shell.LocalBottomChromePadding
import com.lumen.music.navigation.ContentTarget

object DownloadsTags {
    const val SCREEN = "downloads_screen"
    const val BACK = "downloads_back"
    const val SETTINGS = "downloads_settings"
    const val STORAGE = "downloads_storage"
    const val COLLECTION = "downloads_collection"
    const val SONG = "downloads_song"
    const val RING = "downloads_ring"
    const val EMPTY = "downloads_empty"
}

data class DownloadsActions(
    val onBack: () -> Unit = {},
    val onStorageSettings: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onOpen: (DownloadedCollection) -> Unit = {},
    val onPlay: (DownloadedSong) -> Unit = {},
    val onCollectionRing: (DownloadedCollection) -> Unit = {},
    val onSongRing: (DownloadedSong) -> Unit = {},
    val onRemoveCollection: (DownloadedCollection) -> Unit = {},
    val onRemoveSong: (DownloadedSong) -> Unit = {},
)

@Composable
fun DownloadsScreen(
    onBack: () -> Unit,
    onOpen: (ContentTarget) -> Unit,
    onStorageSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DownloadsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val prompts = rememberDownloadPrompts()
    val confirmCollection = { item: DownloadedCollection ->
        prompts.confirmRemove(item.collection.title) { viewModel.remove(item) }
    }
    DownloadsContent(
        state = state,
        actions =
            DownloadsActions(
                onBack = onBack,
                onStorageSettings = onStorageSettings,
                onRefresh = viewModel::refresh,
                onOpen = { onOpen(it.target()) },
                onPlay = viewModel::play,
                onCollectionRing = { item ->
                    if (item.summary.phase == DownloadPhase.Complete) confirmCollection(item) else viewModel.toggle(item)
                },
                onSongRing = { song ->
                    if (song.summary.phase == DownloadPhase.Complete) {
                        prompts.confirmRemove(song.track.title) { viewModel.remove(song) }
                    } else {
                        viewModel.toggle(song)
                    }
                },
                onRemoveCollection = confirmCollection,
                onRemoveSong = { song ->
                    viewModel.remove(song)
                    prompts.removed()
                },
            ),
        modifier = modifier,
    )
}

fun DownloadedCollection.target(): ContentTarget =
    when (collection.kind) {
        DownloadKind.Liked -> ContentTarget.Liked
        DownloadKind.Album -> ContentTarget.Album(collection.key)
        DownloadKind.Mix -> ContentTarget.Playlist(collection.key, downloaded = true)
        DownloadKind.Playlist -> ContentTarget.Playlist(collection.key)
    }

@Composable
fun DownloadsContent(
    state: DownloadsUiState,
    actions: DownloadsActions,
    modifier: Modifier = Modifier,
) {
    val removeLabel = stringResource(R.string.downloads_remove)
    StretchyPullRefresh(isRefreshing = state.refreshing, onRefresh = actions.onRefresh, modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag(DownloadsTags.SCREEN),
            contentPadding = PaddingValues(bottom = LocalBottomChromePadding.current + LumenTheme.dimens.sectionGap),
        ) {
            item(key = "top") { Header(actions) }
            item(key = "storage") { StorageCard(state.storage, Modifier.padding(horizontal = SIDE)) }
            if (state.loaded && state.downloads.isEmpty) {
                item(key = "empty") {
                    EmptyState(
                        icon = LumenIcons.Download,
                        title = stringResource(R.string.downloads_empty_title),
                        body = stringResource(R.string.downloads_empty_body),
                        modifier = Modifier.padding(top = EMPTY_TOP).testTag(DownloadsTags.EMPTY),
                    )
                }
            }
            if (state.downloads.collections.isNotEmpty()) {
                item(key = "playlists_header") { SectionTitle(stringResource(R.string.downloads_playlists)) }
                items(state.downloads.collections, key = { "c:" + it.collection.key }) { item ->
                    SwipeToRemove(
                        label = removeLabel,
                        onRemove = { actions.onRemoveCollection(item) },
                        springsBack = true,
                        modifier = Modifier.animateItem(),
                    ) { CollectionRow(item, state.wifiOnly, actions) }
                }
            }
            if (state.downloads.songs.isNotEmpty()) {
                item(key = "songs_header") { SectionTitle(stringResource(R.string.downloads_songs)) }
                items(state.downloads.songs, key = { "s:" + it.track.key.value }) { song ->
                    SwipeToRemove(
                        label = removeLabel,
                        onRemove = { actions.onRemoveSong(song) },
                        modifier = Modifier.animateItem(),
                    ) { SongRow(song, state.wifiOnly, actions) }
                }
            }
        }
    }
}

@Composable
private fun Header(actions: DownloadsActions) {
    Column(Modifier.statusBarsPadding().padding(horizontal = SIDE)) {
        Row(Modifier.height(BAR_HEIGHT.withText()), verticalAlignment = Alignment.CenterVertically) {
            GlassIconButton(
                icon = LumenIcons.ChevronLeft,
                contentDescription = stringResource(R.string.cd_back),
                onClick = actions.onBack,
                size = BUBBLE,
                modifier = Modifier.testTag(DownloadsTags.BACK),
            )
            Spacer(Modifier.width(EYEBROW_GAP))
            EyebrowText(stringResource(R.string.downloads_eyebrow), Modifier.weight(1f))
            GlassIconButton(
                icon = LumenIcons.Tune,
                contentDescription = stringResource(R.string.cd_storage_settings),
                onClick = actions.onStorageSettings,
                size = BUBBLE,
                modifier = Modifier.testTag(DownloadsTags.SETTINGS),
            )
        }
        Text(
            stringResource(R.string.downloads_title),
            style =
                LumenTheme.typography.bigTitle.copy(
                    fontSize = TITLE_SIZE.sp,
                    lineHeight = TITLE_LINE.sp,
                    fontWeight = FontWeight.Bold,
                ),
            color = LumenTheme.colors.textPrimary,
            modifier = Modifier.padding(top = TITLE_TOP, bottom = TITLE_BOTTOM).semantics { heading() },
        )
    }
}

@Composable
private fun StorageCard(
    storage: StorageUsage,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    GlassSurface(
        modifier = modifier.fillMaxWidth().height(CARD_HEIGHT.withText()).testTag(DownloadsTags.STORAGE),
        shape = LumenTheme.shapes.lg,
        tone = GlassTone.Regular,
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(Modifier.padding(horizontal = CARD_PADDING), verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(storage.fraction, CHART_STROKE, Modifier.size(CHART)) {
                Icon(LumenIcons.HardDrive, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(CHART_ICON))
            }
            Spacer(Modifier.width(CHART_GAP))
            Column(Modifier.semantics(mergeDescendants = true) {}) {
                EyebrowText(stringResource(R.string.downloads_storage))
                Text(
                    ByteFormat.short(storage.usedBytes),
                    style =
                        LumenTheme.typography.bigTitle.copy(
                            fontSize = USED_SIZE.sp,
                            lineHeight = USED_LINE.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    color = colors.textPrimary,
                )
                if (storage.totalBytes > 0) {
                    Text(
                        stringResource(R.string.downloads_storage_total, ByteFormat.short(storage.totalBytes)),
                        style = LumenTheme.typography.body,
                        color = colors.textSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = LumenTheme.typography.sectionTitle.copy(fontSize = SECTION_SIZE.sp, fontWeight = FontWeight.Bold),
        color = LumenTheme.colors.textPrimary,
        modifier =
            Modifier
                .padding(horizontal = SIDE)
                .padding(top = SECTION_TOP, bottom = SECTION_BOTTOM)
                .semantics { heading() },
    )
}

@Composable
private fun CollectionRow(
    item: DownloadedCollection,
    wifiOnly: Boolean,
    actions: DownloadsActions,
) {
    val collection = item.collection
    val count = trackCountText(item.trackKeys.size)
    val status = if (item.trackKeys.isEmpty()) null else downloadStatusText(item.summary, wifiOnly)
    val complete = item.summary.phase == DownloadPhase.Complete
    val handoff = rememberArtworkHandoff(collection.artworkUrl, enabled = collection.kind != DownloadKind.Liked)
    GlassSurface(
        modifier =
            Modifier
                .padding(horizontal = SIDE, vertical = ROW_GAP / 2)
                .fillMaxWidth()
                .height(ROW_HEIGHT.withText())
                .bubblyClickable(onClick = handoff.opening { actions.onOpen(item) }, depth = BubbleDepth.Subtle)
                .testTag(DownloadsTags.COLLECTION),
        shape = LumenTheme.shapes.lg,
        tone = GlassTone.Regular,
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(Modifier.padding(start = ROW_START, end = ROW_END), verticalAlignment = Alignment.CenterVertically) {
            if (collection.kind == DownloadKind.Liked) {
                LikedHeartTile(Modifier.size(ROW_ART), LumenTheme.shapes.xs)
            } else {
                ArtworkImage(
                    collection.artworkUrl,
                    contentDescription = null,
                    modifier = handoff.modifier.size(ROW_ART),
                    shape = LumenTheme.shapes.xs,
                    placeholder = rememberArtworkPlaceholder(collection.key, null),
                )
            }
            Spacer(Modifier.width(ART_GAP))
            RowText(
                title = collection.title,
                subtitle = if (complete || status == null) listOfNotNull(count, status).joinToString(SEPARATOR) else status,
                modifier = Modifier.weight(1f),
            )
            if (item.summary.exists) {
                DownloadRing(item.summary, { actions.onCollectionRing(item) }, Modifier.testTag(DownloadsTags.RING))
            }
        }
    }
}

@Composable
private fun SongRow(
    song: DownloadedSong,
    wifiOnly: Boolean,
    actions: DownloadsActions,
) {
    val track = song.track
    val complete = song.summary.phase == DownloadPhase.Complete
    Row(
        Modifier
            .fillMaxWidth()
            .height(SONG_HEIGHT.withText())
            .bubblyClickable(onClick = { actions.onPlay(song) }, depth = BubbleDepth.Subtle)
            .padding(start = SIDE, end = SONG_END)
            .testTag(DownloadsTags.SONG),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ArtworkImage(
            track.artwork.thumbnail,
            contentDescription = null,
            modifier = Modifier.size(SONG_ART),
            shape = LumenTheme.shapes.xs,
            placeholder = rememberArtworkPlaceholder(track.key.value, track.genre),
        )
        Spacer(Modifier.width(ART_GAP))
        RowText(
            title = track.title,
            subtitle = if (complete || !song.summary.exists) track.artist.name else downloadStatusText(song.summary, wifiOnly),
            modifier = Modifier.weight(1f),
        )
        if (complete) {
            val label = downloadLabel(song.summary)
            Box(
                Modifier
                    .size(CHECK_TOUCH)
                    .bubblyClickable(onClick = { actions.onSongRing(song) }, onClickLabel = label)
                    .testTag(DownloadsTags.RING),
                contentAlignment = Alignment.Center,
            ) {
                Icon(LumenIcons.Check, contentDescription = label, tint = LumenTheme.colors.eyebrow, modifier = Modifier.size(CHECK))
            }
        } else if (song.summary.exists) {
            DownloadRing(song.summary, { actions.onSongRing(song) }, Modifier.testTag(DownloadsTags.RING))
        }
    }
}

@Composable
private fun RowText(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.Center) {
        Text(
            title,
            style = LumenTheme.typography.rowTitle.copy(fontSize = ROW_TITLE.sp, fontWeight = FontWeight.SemiBold),
            color = LumenTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            subtitle,
            style = LumenTheme.typography.body.copy(fontSize = ROW_SUBTITLE.sp),
            color = LumenTheme.colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private const val SEPARATOR = " · "
private const val TITLE_SIZE = 34
private const val TITLE_LINE = 40
private const val USED_SIZE = 32
private const val USED_LINE = 38
private const val SECTION_SIZE = 21
private const val ROW_TITLE = 16
private const val ROW_SUBTITLE = 13
private val SIDE = 21.dp
private val BAR_HEIGHT = 60.dp
private val BUBBLE = 36.dp
private val EYEBROW_GAP = 12.dp
private val TITLE_TOP = 4.dp
private val TITLE_BOTTOM = 16.dp
private val CARD_HEIGHT = 154.dp
private val CARD_PADDING = 26.dp
private val CHART = 96.dp
private val CHART_STROKE = 7.dp
private val CHART_ICON = 30.dp
private val CHART_GAP = 28.dp
private val SECTION_TOP = 24.dp
private val SECTION_BOTTOM = 8.dp
private val ROW_HEIGHT = 58.dp
private val ROW_GAP = 8.dp
private val ROW_START = 8.dp
private val ROW_END = 6.dp
private val ROW_ART = 43.dp
private val ART_GAP = 12.dp
private val SONG_HEIGHT = 52.dp
private val SONG_ART = 40.dp
private val SONG_END = 15.dp
private val CHECK = 22.dp
private val CHECK_TOUCH = 44.dp
private val EMPTY_TOP = 36.dp
