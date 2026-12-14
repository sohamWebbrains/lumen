@file:Suppress("MatchingDeclarationName")

package com.lumen.music.feature.importer

import android.content.Context
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumen.music.R
import com.lumen.music.core.designsystem.glass.BubbleButton
import com.lumen.music.core.designsystem.glass.GlassTextField
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.core.ui.overlay.OverlayController
import com.lumen.music.data.importer.ImportReadiness
import com.lumen.music.domain.model.ExternalPlaylistSummary
import com.lumen.music.domain.model.ImportProgress
import com.lumen.music.domain.model.ImportState

object ImportTags {
    const val CHOICE = "import_choice"
    const val CHOICE_NEW = "import_choice_new"
    const val CHOICE_IMPORT = "import_choice_import"
    const val SHEET = "import_sheet"
    const val FIELD = "import_field"
    const val START = "import_start"
    const val CONNECT = "import_connect_spotify"
    const val STATUS = "import_status"
    const val SUMMARY = "import_summary"
    const val UNMATCHED = "import_unmatched"
    const val OPEN = "import_open"
    const val SETTINGS = "import_settings"
    const val MY_PLAYLISTS = "import_my_playlists"

    fun myPlaylist(id: String): String = "import_my_playlist_$id"
}

fun OverlayController.showCreateChoice(
    onNew: () -> Unit,
    onImport: () -> Unit,
): Long =
    showSheet { scope ->
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = SHEET_PADDING)
                .padding(bottom = SHEET_BOTTOM)
                .testTag(ImportTags.CHOICE),
        ) {
            SheetTitle(stringResource(R.string.create_choice_title))
            ChoiceRow(LumenIcons.Add, stringResource(R.string.create_choice_new), ImportTags.CHOICE_NEW) {
                scope.dismiss()
                onNew()
            }
            ChoiceRow(LumenIcons.Link, stringResource(R.string.create_choice_import), ImportTags.CHOICE_IMPORT) {
                scope.dismiss()
                onImport()
            }
        }
    }

fun OverlayController.showImport(
    viewModel: ImportViewModel,
    onOpenPlaylist: (String) -> Unit,
    onSettings: () -> Unit,
): Long {
    viewModel.reset()
    return showSheet { scope ->
        val state by viewModel.state.collectAsStateWithLifecycle()
        val context = LocalContext.current
        ImportContent(
            state = state,
            onLink = viewModel::setLink,
            onStart = viewModel::start,
            onConnect = { viewModel.spotifyAuthUrl()?.let { openCustomTab(context, it) } },
            onPick = viewModel::pick,
            onOpenPlaylist = { id ->
                scope.dismiss()
                onOpenPlaylist(id)
            },
            onSettings = {
                scope.dismiss()
                onSettings()
            },
        )
    }
}

fun openCustomTab(
    context: Context,
    url: String,
) {
    runCatching {
        CustomTabsIntent
            .Builder()
            .setShowTitle(true)
            .build()
            .launchUrl(context, url.toUri())
    }
}

@Composable
fun ImportContent(
    state: ImportUiState,
    onLink: (String) -> Unit,
    onStart: () -> Unit,
    onConnect: () -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
    onPick: (ExternalPlaylistSummary) -> Unit = {},
) {
    val colors = LumenTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = SHEET_PADDING)
            .padding(bottom = SHEET_BOTTOM)
            .testTag(ImportTags.SHEET),
    ) {
        SheetTitle(stringResource(R.string.import_title))
        Text(stringResource(R.string.import_body), style = LumenTheme.typography.body, color = colors.textSecondary)
        Spacer(Modifier.height(FIELD_TOP))
        val progress = state.progress
        if (progress == null) {
            GlassTextField(
                value = state.link,
                onValueChange = onLink,
                placeholder = stringResource(R.string.import_hint),
                leadingIcon = LumenIcons.Link,
                shape = LumenTheme.shapes.md,
                imeAction = ImeAction.Go,
                onImeAction = onStart,
                modifier = Modifier.fillMaxWidth().testTag(ImportTags.FIELD),
            )
            Spacer(Modifier.height(STATUS_TOP))
            ReadinessLine(state)
            Spacer(Modifier.height(BUTTON_TOP))
            if (state.readiness == ImportReadiness.SpotifyNeedsConnect) {
                BubbleButton(
                    text = stringResource(R.string.import_connect_spotify),
                    onClick = onConnect,
                    leadingIcon = LumenIcons.Link,
                    modifier = Modifier.fillMaxWidth().testTag(ImportTags.CONNECT),
                )
            } else {
                BubbleButton(
                    text = stringResource(if (state.starting) R.string.import_starting else R.string.import_start),
                    onClick = onStart,
                    enabled = state.canImport,
                    modifier = Modifier.fillMaxWidth().testTag(ImportTags.START),
                )
            }
            if (state.spotifyPlaylists.isNotEmpty()) {
                Spacer(Modifier.height(SETTINGS_TOP))
                SpotifyPlaylists(state.spotifyPlaylists, enabled = !state.starting, onPick = onPick)
            }
        } else {
            ProgressBlock(progress, onOpenPlaylist)
        }
        Spacer(Modifier.height(SETTINGS_TOP))
        Text(
            stringResource(R.string.import_source_settings),
            style = LumenTheme.typography.body.copy(fontWeight = FontWeight.SemiBold),
            color = colors.eyebrow,
            modifier =
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .bubblyClickable(onClick = onSettings, depth = BubbleDepth.Subtle, role = Role.Button)
                    .padding(PILL_PADDING)
                    .testTag(ImportTags.SETTINGS),
        )
    }
}

@Composable
private fun SpotifyPlaylists(
    playlists: List<ExternalPlaylistSummary>,
    enabled: Boolean,
    onPick: (ExternalPlaylistSummary) -> Unit,
) {
    val colors = LumenTheme.colors
    Text(stringResource(R.string.import_your_spotify), style = LumenTheme.typography.body, color = colors.textSecondary)
    LazyColumn(Modifier.heightIn(max = UNMATCHED_MAX).testTag(ImportTags.MY_PLAYLISTS)) {
        itemsIndexed(playlists, key = { _, item -> item.id }) { _, item ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .bubblyClickable(enabled = enabled, onClick = { onPick(item) }, depth = BubbleDepth.Subtle, role = Role.Button)
                    .padding(vertical = UNMATCHED_GAP)
                    .testTag(ImportTags.myPlaylist(item.id)),
            ) {
                Text(
                    item.title,
                    style = LumenTheme.typography.bodyStrong,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    pluralStringResource(R.plurals.import_playlist_songs, item.trackCount, item.trackCount),
                    style = LumenTheme.typography.caption,
                    color = colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun ReadinessLine(state: ImportUiState) {
    val message =
        when {
            state.failedToStart -> R.string.import_failed_start
            state.link.isBlank() -> null
            state.readiness == ImportReadiness.Unsupported -> R.string.import_unsupported
            state.readiness == ImportReadiness.SpotifyNotConfigured -> R.string.import_spotify_not_configured
            state.readiness == ImportReadiness.SpotifyNeedsConnect -> R.string.import_spotify_connect_body
            else -> null
        } ?: return
    Text(
        stringResource(message),
        style = LumenTheme.typography.body,
        color = LumenTheme.colors.textSecondary,
        modifier = Modifier.testTag(ImportTags.STATUS),
    )
}

@Composable
private fun ProgressBlock(
    progress: ImportProgress,
    onOpenPlaylist: (String) -> Unit,
) {
    val colors = LumenTheme.colors
    progress.title?.takeIf { it.isNotBlank() }?.let {
        Text(it, style = LumenTheme.typography.rowTitle, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(STATUS_TOP))
    }
    when (progress.state) {
        ImportState.Queued, ImportState.Running -> {
            Text(
                if (progress.total > 0) {
                    pluralStringResource(R.plurals.import_progress, progress.total, progress.processed, progress.total)
                } else {
                    stringResource(R.string.import_reading)
                },
                style = LumenTheme.typography.body,
                color = colors.textSecondary,
                modifier = Modifier.testTag(ImportTags.STATUS),
            )
            Spacer(Modifier.height(STATUS_TOP))
            if (progress.total > 0) {
                LinearProgressIndicator(
                    progress = { progress.processed.toFloat() / progress.total },
                    color = colors.accent,
                    trackColor = colors.trackInactive,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                LinearProgressIndicator(color = colors.accent, trackColor = colors.trackInactive, modifier = Modifier.fillMaxWidth())
            }
        }

        ImportState.Done -> {
            Text(
                pluralStringResource(R.plurals.import_summary, progress.total, progress.matched, progress.total),
                style = LumenTheme.typography.sectionTitle,
                color = colors.textPrimary,
                modifier = Modifier.testTag(ImportTags.SUMMARY),
            )
            if (progress.unmatched.isNotEmpty()) {
                Spacer(Modifier.height(STATUS_TOP))
                Text(stringResource(R.string.import_unmatched_title), style = LumenTheme.typography.body, color = colors.textSecondary)
                LazyColumn(Modifier.heightIn(max = UNMATCHED_MAX).testTag(ImportTags.UNMATCHED)) {
                    itemsIndexed(progress.unmatched) { _, item ->
                        Column(Modifier.padding(vertical = UNMATCHED_GAP)) {
                            Text(
                                item.title,
                                style = LumenTheme.typography.bodyStrong,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                item.artist,
                                style = LumenTheme.typography.caption,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            progress.playlistId?.let { id ->
                Spacer(Modifier.height(BUTTON_TOP))
                BubbleButton(
                    text = stringResource(R.string.import_open),
                    onClick = { onOpenPlaylist(id) },
                    modifier = Modifier.fillMaxWidth().testTag(ImportTags.OPEN),
                )
            }
        }

        ImportState.Failed -> {
            Text(
                stringResource(R.string.import_failed),
                style = LumenTheme.typography.body,
                color = colors.textSecondary,
                modifier = Modifier.testTag(ImportTags.STATUS),
            )
        }
    }
}

@Composable
private fun SheetTitle(text: String) {
    Text(
        text,
        style = LumenTheme.typography.sectionTitle,
        color = LumenTheme.colors.textPrimary,
        modifier = Modifier.padding(top = TITLE_TOP, bottom = TITLE_BOTTOM),
    )
}

@Composable
private fun ChoiceRow(
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(ROW_HEIGHT)
            .bubblyClickable(onClick = onClick, depth = BubbleDepth.Subtle, role = Role.Button)
            .padding(horizontal = ROW_INSET)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = LumenTheme.colors.eyebrow, modifier = Modifier.size(ICON))
        Spacer(Modifier.width(ICON_GAP))
        Text(label, style = LumenTheme.typography.rowTitle.copy(fontWeight = FontWeight.Medium), color = LumenTheme.colors.textPrimary)
    }
}

private val SHEET_PADDING = 22.dp
private val SHEET_BOTTOM = 12.dp
private val TITLE_TOP = 6.dp
private val TITLE_BOTTOM = 8.dp
private val FIELD_TOP = 16.dp
private val STATUS_TOP = 10.dp
private val BUTTON_TOP = 14.dp
private val SETTINGS_TOP = 10.dp
private val PILL_PADDING = 8.dp
private val UNMATCHED_MAX = 260.dp
private val UNMATCHED_GAP = 6.dp
private val ROW_HEIGHT = 52.dp
private val ROW_INSET = 6.dp
private val ICON = 22.dp
private val ICON_GAP = 18.dp
