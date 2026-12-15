package com.lumen.music.feature.library

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.ArtworkImage
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.glass.BubbleButton
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.glass.GlassTextField
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.core.motion.BubblyIndication
import com.lumen.music.domain.model.LocalPlaylistSummary

@Composable
fun ColumnScope.AddToPlaylistSheet(
    playlists: List<LocalPlaylistSummary>?,
    containing: Set<String>,
    picker: PlaylistPicker,
    onToggle: (LocalPlaylistSummary) -> Unit,
    onNewPlaylist: () -> Unit,
    onDone: () -> Unit,
) {
    val colors = LumenTheme.colors
    val side = Modifier.padding(horizontal = SIDE)
    Text(
        stringResource(R.string.add_to_playlist_title),
        style = LumenTheme.typography.bigTitle.copy(fontSize = TITLE_SIZE.sp, lineHeight = TITLE_LINE.sp, fontWeight = FontWeight.Bold),
        color = colors.textPrimary,
        modifier = side.padding(top = TITLE_TOP).testTag(LibraryTags.ADD_SHEET),
    )
    Spacer(Modifier.height(NEW_TOP))
    BubbleButton(
        text = stringResource(R.string.add_to_playlist_new),
        onClick = onNewPlaylist,
        leadingIcon = LumenIcons.Add,
        height = BUTTON_HEIGHT,
        modifier = side.fillMaxWidth().testTag(LibraryTags.ADD_NEW),
    )
    Spacer(Modifier.height(SEARCH_TOP))
    GlassTextField(
        value = picker.query,
        onValueChange = { picker.query = it },
        placeholder = stringResource(R.string.add_to_playlist_search),
        height = BUTTON_HEIGHT,
        modifier = side.testTag(LibraryTags.ADD_SEARCH),
    )
    val visible = playlists?.let(picker::visible).orEmpty()
    LazyColumn(
        modifier = Modifier.weight(1f, fill = false).fillMaxWidth(),
        contentPadding = PaddingValues(top = LIST_TOP, bottom = LIST_BOTTOM),
    ) {
        if (playlists != null && visible.isEmpty()) {
            item(key = "none") {
                Text(
                    if (playlists.isEmpty()) {
                        stringResource(R.string.add_to_playlist_none)
                    } else {
                        stringResource(R.string.add_to_playlist_no_match, picker.query.trim())
                    },
                    style = LumenTheme.typography.body,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(horizontal = SIDE, vertical = EMPTY_VERTICAL),
                )
            }
        }
        items(visible, key = { it.id }) { playlist ->
            PickRow(playlist, picker.stateOf(playlist.id, containing), onClick = { onToggle(playlist) })
        }
    }
    BubbleButton(
        text = stringResource(R.string.add_to_playlist_done),
        onClick = onDone,
        height = DONE_HEIGHT,
        modifier = side.fillMaxWidth().testTag(LibraryTags.ADD_DONE),
    )
}

@Composable
private fun PickRow(
    playlist: LocalPlaylistSummary,
    state: PickState,
    onClick: () -> Unit,
) {
    val colors = LumenTheme.colors
    val description =
        when (state) {
            PickState.Selected -> stringResource(R.string.cd_playlist_selected, playlist.title)
            PickState.AlreadyIn -> stringResource(R.string.cd_playlist_contains, playlist.title)
            PickState.None -> stringResource(R.string.cd_playlist_not_selected, playlist.title)
        }
    Row(
        Modifier
            .fillMaxWidth()
            .height(ROW_HEIGHT.withText())
            .toggleable(
                value = state != PickState.None,
                interactionSource = null,
                indication = BubblyIndication.Subtle,
                role = Role.Checkbox,
                onValueChange = { onClick() },
            ).semantics { contentDescription = description }
            .padding(horizontal = SIDE)
            .testTag(LibraryTags.addRow(playlist.id)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ArtworkImage(
            playlist.artwork.thumbnail,
            contentDescription = null,
            modifier = Modifier.size(ART),
            shape = LumenTheme.shapes.sm,
            placeholder = rememberArtworkPlaceholder(playlist.id, null),
        )
        Spacer(Modifier.width(ART_GAP))
        Column(Modifier.weight(1f)) {
            Text(
                playlist.title,
                style = LumenTheme.typography.rowTitle.copy(fontSize = ROW_TITLE.sp),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                pluralStringResource(R.plurals.detail_track_count, playlist.trackCount, playlist.trackCount),
                style = LumenTheme.typography.body,
                color = colors.textSecondary,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(ART_GAP))
        CheckBubble(state)
    }
}

@Composable
fun CheckBubble(
    state: PickState,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    val shown by animateFloatAsState(if (state == PickState.None) 0f else 1f, LumenTheme.motion.bubble(), label = "checkScale")
    val resting = if (state == PickState.Selected) Modifier else Modifier.border(1.dp, colors.outline, LumenTheme.shapes.circle)
    Box(modifier.size(CHECK), contentAlignment = Alignment.Center) {
        GlassSurface(
            modifier = Modifier.size(CHECK).then(resting),
            shape = LumenTheme.shapes.circle,
            tone = if (state == PickState.Selected) GlassTone.Accent else GlassTone.Thin,
            shadow = false,
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                LumenIcons.Check,
                contentDescription = null,
                tint = if (state == PickState.Selected) colors.onAccent else colors.textSecondary,
                modifier =
                    Modifier.size(CHECK_ICON).graphicsLayer {
                        scaleX = shown
                        scaleY = shown
                        alpha = shown.coerceIn(0f, 1f)
                    },
            )
        }
    }
}

private const val TITLE_SIZE = 30
private const val TITLE_LINE = 36
private const val ROW_TITLE = 18
private val SIDE = 22.dp
private val TITLE_TOP = 4.dp
private val NEW_TOP = 18.dp
private val SEARCH_TOP = 14.dp
private val BUTTON_HEIGHT = 50.dp
private val DONE_HEIGHT = 54.dp
private val LIST_TOP = 14.dp
private val LIST_BOTTOM = 14.dp
private val EMPTY_VERTICAL = 18.dp
private val ROW_HEIGHT = 70.dp
private val ART = 52.dp
private val ART_GAP = 14.dp
private val CHECK = 30.dp
private val CHECK_ICON = 18.dp
