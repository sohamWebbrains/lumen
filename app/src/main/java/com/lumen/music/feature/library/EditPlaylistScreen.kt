package com.lumen.music.feature.library

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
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
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.glass.BubbleButton
import com.lumen.music.core.designsystem.glass.GlassIconButton
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.glass.GlassTextField
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.core.motion.LumenHaptic
import com.lumen.music.core.motion.animateDragLift
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.core.motion.dragLift
import com.lumen.music.core.motion.rememberHaptics
import com.lumen.music.core.ui.overlay.LocalOverlayController
import com.lumen.music.domain.model.Track
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.ReorderableLazyListState
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun EditPlaylistScreen(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EditPlaylistViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val overlays = LocalOverlayController.current
    val currentDone by rememberUpdatedState(onDone)
    val savedText = stringResource(R.string.edit_playlist_saved)
    val coverFailed = stringResource(R.string.edit_playlist_cover_failed)
    val discardTitle = stringResource(R.string.edit_playlist_discard_title)
    val discardBody = stringResource(R.string.edit_playlist_discard_body)
    val discardLabel = stringResource(R.string.edit_playlist_discard)
    val keepLabel = stringResource(R.string.edit_playlist_keep)
    val errorIcon = LumenIcons.Error
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let(viewModel::setCover) }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                EditPlaylistEvent.Saved -> {
                    overlays.showToast(savedText)
                    currentDone()
                }

                EditPlaylistEvent.Discarded -> {
                    currentDone()
                }

                EditPlaylistEvent.CoverFailed -> {
                    overlays.showToast(coverFailed, errorIcon)
                }
            }
        }
    }
    val leave: () -> Unit = {
        if (viewModel.dirty) {
            overlays.showConfirm(discardTitle, discardBody, discardLabel, keepLabel) { viewModel.discard() }
        } else {
            currentDone()
        }
    }
    BackHandler(enabled = state is EditPlaylistLoad.Ready && !overlays.hasOverlay) { leave() }
    EditPlaylistContent(
        state = state,
        actions =
            EditPlaylistActions(
                onBack = leave,
                onSave = viewModel::save,
                onPickCover = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                onName = viewModel::setName,
                onDescription = viewModel::setDescription,
                onMove = viewModel::move,
                onMoveBy = viewModel::moveBy,
                onRemove = viewModel::remove,
            ),
        modifier = modifier,
    )
}

@Composable
fun EditPlaylistContent(
    state: EditPlaylistLoad,
    actions: EditPlaylistActions,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    val listState = rememberLazyListState()
    val reorder =
        rememberReorderableLazyListState(listState) { from, to ->
            if (actions.onMove(from.key.toString(), to.key.toString())) haptics.perform(LumenHaptic.SegmentTick)
        }
    Box(modifier.fillMaxSize().testTag(LibraryTags.EDIT)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().imePadding(),
            contentPadding = PaddingValues(bottom = LIST_BOTTOM),
        ) {
            item(key = "top") { EditTopBar(state, actions) }
            when (state) {
                EditPlaylistLoad.Loading -> {}

                EditPlaylistLoad.NotFound -> {
                    item(key = "missing") {
                        EmptyState(
                            icon = LumenIcons.MusicNote,
                            title = stringResource(R.string.detail_not_found_title),
                            body = stringResource(R.string.detail_not_found_body),
                            modifier = Modifier.padding(top = MISSING_TOP),
                        )
                    }
                }

                is EditPlaylistLoad.Ready -> {
                    editFields(state.draft, actions)
                    editTracks(state.draft.tracks, reorder, actions)
                }
            }
        }
    }
}

@Composable
private fun EditTopBar(
    state: EditPlaylistLoad,
    actions: EditPlaylistActions,
) {
    val colors = LumenTheme.colors
    Column(Modifier.statusBarsPadding().padding(horizontal = SIDE)) {
        Row(Modifier.height(BAR_HEIGHT.withText()), verticalAlignment = Alignment.CenterVertically) {
            GlassIconButton(
                icon = LumenIcons.ChevronLeft,
                contentDescription = stringResource(R.string.cd_back),
                onClick = actions.onBack,
                size = BACK,
                modifier = Modifier.testTag(LibraryTags.EDIT_BACK),
            )
            Spacer(Modifier.width(EYEBROW_GAP))
            EyebrowText(stringResource(R.string.liked_eyebrow), Modifier.weight(1f))
            BubbleButton(
                text = stringResource(R.string.edit_playlist_save),
                onClick = actions.onSave,
                enabled = (state as? EditPlaylistLoad.Ready)?.canSave == true,
                height = SAVE_HEIGHT,
                modifier = Modifier.testTag(LibraryTags.EDIT_SAVE),
            )
        }
        Text(
            stringResource(R.string.edit_playlist_title),
            style = LumenTheme.typography.bigTitle.copy(fontSize = TITLE_SIZE.sp, lineHeight = TITLE_LINE.sp, fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
            modifier = Modifier.padding(top = TITLE_TOP).semantics { heading() },
        )
    }
}

private fun LazyListScope.editFields(
    draft: PlaylistDraft,
    actions: EditPlaylistActions,
) {
    item(key = "cover") { CoverPicker(draft, actions.onPickCover) }
    item(key = "fields") {
        Column(Modifier.padding(horizontal = SIDE)) {
            EyebrowText(stringResource(R.string.edit_playlist_name), Modifier.padding(top = FIELDS_TOP, bottom = LABEL_GAP))
            GlassTextField(
                value = draft.name,
                onValueChange = actions.onName,
                placeholder = stringResource(R.string.create_playlist_hint),
                leadingIcon = null,
                shape = LumenTheme.shapes.lg,
                height = FIELD_HEIGHT,
                showClear = false,
                textStyle = LumenTheme.typography.body.copy(fontSize = FIELD_TEXT.sp),
                modifier = Modifier.testTag(LibraryTags.EDIT_NAME),
            )
            EyebrowText(stringResource(R.string.edit_playlist_description), Modifier.padding(top = LABEL_TOP, bottom = LABEL_GAP))
            GlassTextField(
                value = draft.description,
                onValueChange = actions.onDescription,
                placeholder = stringResource(R.string.edit_playlist_description_hint),
                leadingIcon = null,
                shape = LumenTheme.shapes.lg,
                height = DESCRIPTION_HEIGHT,
                showClear = false,
                singleLine = false,
                textStyle = LumenTheme.typography.body.copy(fontSize = FIELD_TEXT.sp),
                verticalAlignment = Alignment.Top,
                modifier = Modifier.testTag(LibraryTags.EDIT_DESCRIPTION),
            )
            Text(
                stringResource(R.string.edit_playlist_tracks),
                style = LumenTheme.typography.sectionTitle.copy(fontSize = SECTION_SIZE.sp, fontWeight = FontWeight.Bold),
                color = LumenTheme.colors.textPrimary,
                modifier = Modifier.padding(top = SECTION_TOP, bottom = SECTION_BOTTOM).semantics { heading() },
            )
            if (draft.tracks.isEmpty()) {
                Text(
                    stringResource(R.string.detail_empty_tracks),
                    style = LumenTheme.typography.body,
                    color = LumenTheme.colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun CoverPicker(
    draft: PlaylistDraft,
    onPick: () -> Unit,
) {
    val colors = LumenTheme.colors
    val label = stringResource(R.string.cd_change_cover)
    Column(Modifier.fillMaxWidth().padding(top = COVER_TOP), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.bubblyClickable(onClick = onPick, onClickLabel = label).testTag(LibraryTags.EDIT_COVER)) {
            GlassSurface(
                modifier = Modifier.size(COVER),
                shape = LumenTheme.shapes.xl,
                tone = GlassTone.Regular,
                contentAlignment = Alignment.Center,
            ) {
                val art =
                    draft.coverUri ?: draft.tracks
                        .firstOrNull()
                        ?.artwork
                        ?.best
                if (art != null) {
                    ArtworkImage(art, contentDescription = null, modifier = Modifier.fillMaxSize(), shape = LumenTheme.shapes.xl)
                } else {
                    Icon(LumenIcons.Album, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(DISC))
                }
            }
            GlassSurface(
                modifier = Modifier.align(Alignment.BottomEnd).offset(CAMERA_OFFSET, CAMERA_OFFSET).size(CAMERA),
                shape = LumenTheme.shapes.circle,
                tone = GlassTone.Accent,
                contentAlignment = Alignment.Center,
            ) {
                Icon(LumenIcons.PhotoCamera, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(CAMERA_ICON))
            }
        }
        Text(
            stringResource(R.string.edit_playlist_change_cover),
            style = LumenTheme.typography.body.copy(fontSize = CHANGE_TEXT.sp),
            color = colors.eyebrow,
            modifier =
                Modifier
                    .padding(
                        top = CHANGE_TOP,
                    ).bubblyClickable(onClick = onPick, role = Role.Button)
                    .padding(vertical = CHANGE_TOUCH),
        )
    }
}

private fun LazyListScope.editTracks(
    tracks: List<Track>,
    reorder: ReorderableLazyListState,
    actions: EditPlaylistActions,
) {
    items(tracks, key = { it.key.value }) { track ->
        ReorderableItem(reorder, key = track.key.value) { dragging ->
            val lift by animateDragLift(dragging)
            val shadow = LumenTheme.colors.glassShadow
            EditTrackRow(
                track = track,
                actions = actions,
                modifier = Modifier.dragLift({ lift }, LumenTheme.shapes.md, shadow),
                handle = {
                    Box(
                        Modifier
                            .size(HANDLE_TOUCH)
                            .draggableHandle()
                            .testTag(LibraryTags.EDIT_HANDLE),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            LumenIcons.DragHandle,
                            contentDescription = stringResource(R.string.cd_reorder, track.title),
                            tint = LumenTheme.colors.textSecondary,
                            modifier = Modifier.size(HANDLE_ICON),
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun EditTrackRow(
    track: Track,
    actions: EditPlaylistActions,
    modifier: Modifier,
    handle: @Composable () -> Unit,
) {
    val colors = LumenTheme.colors
    val removeLabel = stringResource(R.string.cd_remove_from_playlist, track.title)
    val upLabel = stringResource(R.string.cd_move_up)
    val downLabel = stringResource(R.string.cd_move_down)
    val key = track.key.value
    Row(
        modifier
            .fillMaxWidth()
            .height(TRACK_ROW.withText())
            .semantics {
                customActions =
                    listOf(
                        CustomAccessibilityAction(removeLabel) {
                            actions.onRemove(key)
                            true
                        },
                        CustomAccessibilityAction(upLabel) {
                            actions.onMoveBy(key, -1)
                            true
                        },
                        CustomAccessibilityAction(downLabel) {
                            actions.onMoveBy(key, 1)
                            true
                        },
                    )
            }.padding(start = SIDE, end = HANDLE_END)
            .testTag(LibraryTags.EDIT_TRACK),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
    ) {
        GlassSurface(
            modifier =
                Modifier
                    .size(REMOVE)
                    .bubblyClickable(onClick = { actions.onRemove(key) }, onClickLabel = removeLabel)
                    .testTag(LibraryTags.EDIT_REMOVE),
            shape = LumenTheme.shapes.circle,
            tone = GlassTone.Thin,
            shadow = false,
            contentAlignment = Alignment.Center,
        ) {
            Icon(LumenIcons.Remove, contentDescription = removeLabel, tint = colors.textPrimary, modifier = Modifier.size(REMOVE_ICON))
        }
        Spacer(Modifier.width(REMOVE_GAP))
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
        handle()
    }
}

private const val TITLE_SIZE = 40
private const val TITLE_LINE = 46
private const val FIELD_TEXT = 18
private const val SECTION_SIZE = 22
private const val TRACK_TITLE = 17
private const val TRACK_ARTIST = 14
private const val CHANGE_TEXT = 15
private val SIDE = 21.dp
private val BAR_HEIGHT = 64.dp
private val BACK = 36.dp
private val EYEBROW_GAP = 12.dp
private val SAVE_HEIGHT = 34.dp
private val TITLE_TOP = 10.dp
private val COVER_TOP = 24.dp
private val COVER = 128.dp
private val DISC = 36.dp
private val CAMERA = 34.dp
private val CAMERA_ICON = 18.dp
private val CAMERA_OFFSET = 4.dp
private val CHANGE_TOP = 4.dp
private val CHANGE_TOUCH = 7.dp
private val FIELDS_TOP = 26.dp
private val LABEL_TOP = 22.dp
private val LABEL_GAP = 10.dp
private val FIELD_HEIGHT = 48.dp
private val DESCRIPTION_HEIGHT = 64.dp
private val SECTION_TOP = 28.dp
private val SECTION_BOTTOM = 10.dp
private val TRACK_ROW = 54.dp
private val REMOVE = 24.dp
private val REMOVE_ICON = 14.dp
private val REMOVE_GAP = 11.dp
private val TRACK_ART = 35.dp
private val TRACK_GAP = 12.dp
private val HANDLE_END = 4.dp
private val HANDLE_TOUCH = 44.dp
private val HANDLE_ICON = 22.dp
private val LIST_BOTTOM = 32.dp
private val MISSING_TOP = 80.dp
