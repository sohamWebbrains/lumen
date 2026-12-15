package com.lumen.music.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.SourceBadge
import com.lumen.music.core.designsystem.glass.GlassChip
import com.lumen.music.core.designsystem.glass.GlassChipSize
import com.lumen.music.core.designsystem.glass.GlassIconButton
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.glass.GlassSwitch
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.LumenHaptic
import com.lumen.music.core.motion.animateDragLift
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.core.motion.dragLift
import com.lumen.music.core.motion.rememberHaptics
import com.lumen.music.core.ui.overlay.LocalOverlayController
import com.lumen.music.data.local.prefs.UserPreferences
import com.lumen.music.domain.model.SourceId
import com.lumen.music.feature.importer.openCustomTab
import com.lumen.music.feature.shell.LocalBottomChromePadding
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import java.util.Locale

object SourcesSettingsTags {
    const val SCREEN = "sources_settings"
    const val BACK = "sources_settings_back"
    const val HANDLE = "sources_settings_handle"
    const val SPOTIFY = "sources_settings_spotify"
    const val LASTFM = "sources_settings_lastfm"

    fun row(id: SourceId): String = "sources_settings_row_${id.name}"

    fun toggle(id: SourceId): String = "sources_settings_toggle_${id.name}"

    fun status(id: SourceId): String = "sources_settings_status_${id.name}"
}

data class SourcesSettingsActions(
    val onBack: () -> Unit = {},
    val onToggle: (SourceId, Boolean) -> Unit = { _, _ -> },
    val onMove: (SourceId, SourceId) -> Boolean = { _, _ -> false },
    val onDefaultSearch: (SourceId?) -> Unit = {},
    val onLanguage: (String) -> Unit = {},
    val onCountry: (String) -> Unit = {},
    val onMusicVideos: (Boolean) -> Unit = {},
    val onSmartReplace: (Boolean) -> Unit = {},
    val onScrobbling: (Boolean) -> Unit = {},
    val onSpotify: () -> Unit = {},
    val onLastFm: () -> Unit = {},
)

@Composable
fun SourcesSettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SourcesSettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val overlays = LocalOverlayController.current
    val keepOne = stringResource(R.string.sources_keep_one)
    val infoIcon = LumenIcons.Info
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { overlays.showToast(keepOne, infoIcon) }
    }
    val actions =
        SourcesSettingsActions(
            onBack = onBack,
            onToggle = viewModel::setEnabled,
            onMove = viewModel::move,
            onDefaultSearch = viewModel::setDefaultSearch,
            onLanguage = viewModel::toggleLanguage,
            onCountry = viewModel::setCountry,
            onMusicVideos = viewModel::setIncludeMusicVideos,
            onSmartReplace = viewModel::setSmartReplace,
            onScrobbling = viewModel::setScrobbling,
            onSpotify = {
                if (state.services.spotifyConnected) {
                    viewModel.disconnectSpotify()
                } else {
                    viewModel.spotifyAuthUrl()?.let {
                        openCustomTab(
                            context,
                            it,
                        )
                    }
                }
            },
            onLastFm = {
                if (state.services.lastFmConnected) {
                    viewModel.disconnectLastFm()
                } else {
                    viewModel.lastFmAuthUrl()?.let {
                        openCustomTab(
                            context,
                            it,
                        )
                    }
                }
            },
        )
    SourcesSettingsContent(state, actions, modifier)
}

@Composable
@Suppress("CyclomaticComplexMethod")
fun SourcesSettingsContent(
    state: SourcesSettingsState,
    actions: SourcesSettingsActions,
    modifier: Modifier = Modifier,
) {
    val dimens = LumenTheme.dimens
    val haptics = rememberHaptics()
    val listState = rememberLazyListState()
    val reorder =
        rememberReorderableLazyListState(listState) { from, to ->
            val a = SourceId.fromName(from.key.toString())
            val b = SourceId.fromName(to.key.toString())
            if (a != null && b != null && actions.onMove(a, b)) haptics.perform(LumenHaptic.SegmentTick)
        }
    val pad = Modifier.padding(horizontal = dimens.screenPadding)
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize().statusBarsPadding().testTag(SourcesSettingsTags.SCREEN),
        contentPadding = PaddingValues(bottom = LocalBottomChromePadding.current + dimens.sectionGap),
    ) {
        item(key = "header") {
            Row(pad.padding(top = HEADER_TOP, bottom = HEADER_BOTTOM), verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(
                    icon = LumenIcons.ChevronLeft,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = actions.onBack,
                    modifier = Modifier.testTag(SourcesSettingsTags.BACK),
                )
                Spacer(Modifier.width(HEADER_GAP))
                Text(
                    stringResource(R.string.sources_title),
                    style = LumenTheme.typography.bigTitle,
                    color = LumenTheme.colors.textPrimary,
                    modifier = Modifier.semantics { heading() },
                )
            }
        }
        item(key = "sources_label") { SectionLabel(stringResource(R.string.sources_priority), pad) }
        items(state.sources, key = { it.id.name }) { row ->
            ReorderableItem(reorder, key = row.id.name) { dragging ->
                val lift by animateDragLift(dragging)
                val shadow = LumenTheme.colors.glassShadow
                SourceRowItem(
                    row = row,
                    onToggle = { actions.onToggle(row.id, it) },
                    modifier = pad.padding(vertical = ROW_GAP).dragLift({ lift }, LumenTheme.shapes.lg, shadow),
                    handle = {
                        Box(
                            Modifier.size(HANDLE).draggableHandle().testTag(SourcesSettingsTags.HANDLE),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                LumenIcons.DragHandle,
                                contentDescription = stringResource(R.string.cd_reorder, row.id.displayName),
                                tint = LumenTheme.colors.textSecondary,
                            )
                        }
                    },
                )
            }
        }
        item(key = "search") {
            SectionLabel(stringResource(R.string.sources_default_search), pad)
            ChipRow(
                options = listOf<SourceId?>(null) + state.sources.filter { it.enabled }.map { it.id },
                selected = state.defaultSearchSource,
                label = { it?.displayName ?: stringResource(R.string.sources_all) },
                onSelect = actions.onDefaultSearch,
            )
        }
        item(key = "languages") {
            SectionLabel(stringResource(R.string.sources_saavn_languages), pad)
            LanguageChips(state.saavnLanguages, actions.onLanguage, pad)
        }
        item(key = "country") {
            SectionLabel(stringResource(R.string.sources_yt_country), pad)
            ChipRow(
                options = SourcesSettingsViewModel.Countries,
                selected = state.ytCountry,
                label = { code ->
                    if (code.isBlank()) {
                        stringResource(R.string.sources_auto)
                    } else {
                        Locale
                            .Builder()
                            .setRegion(code)
                            .build()
                            .displayCountry
                    }
                },
                onSelect = actions.onCountry,
            )
        }
        item(key = "switches") {
            SectionLabel(stringResource(R.string.sources_playback), pad)
            SwitchRow(
                stringResource(R.string.sources_music_videos),
                stringResource(R.string.sources_music_videos_body),
                state.includeMusicVideos,
                actions.onMusicVideos,
                pad,
            )
            SwitchRow(
                stringResource(R.string.sources_smart_replace),
                stringResource(R.string.sources_smart_replace_body),
                state.smartReplace,
                actions.onSmartReplace,
                pad,
            )
            SwitchRow(
                stringResource(R.string.sources_scrobbling),
                stringResource(R.string.sources_scrobbling_body),
                state.scrobbling,
                actions.onScrobbling,
                pad,
            )
        }
        item(key = "services") {
            SectionLabel(stringResource(R.string.sources_connected), pad)
            ServiceRow(
                name = stringResource(R.string.sources_spotify),
                status =
                    when {
                        !state.spotifyConfigured -> stringResource(R.string.sources_not_configured)
                        state.services.spotifyConnected -> state.services.spotifyUser ?: stringResource(R.string.sources_connected_state)
                        else -> stringResource(R.string.sources_not_connected)
                    },
                action =
                    when {
                        !state.spotifyConfigured -> null
                        state.services.spotifyConnected -> stringResource(R.string.sources_disconnect)
                        else -> stringResource(R.string.sources_connect)
                    },
                onAction = actions.onSpotify,
                tag = SourcesSettingsTags.SPOTIFY,
                modifier = pad,
            )
            ServiceRow(
                name = stringResource(R.string.sources_lastfm),
                status =
                    when {
                        !state.lastFmConfigured -> stringResource(R.string.sources_not_configured)
                        state.services.lastFmConnected -> lastFmStatus(state.services.lastFmUser.orEmpty(), state.queuedScrobbles)
                        else -> stringResource(R.string.sources_not_connected)
                    },
                action =
                    when {
                        !state.lastFmConfigured -> null
                        state.services.lastFmConnected -> stringResource(R.string.sources_disconnect)
                        else -> stringResource(R.string.sources_connect)
                    },
                onAction = actions.onLastFm,
                tag = SourcesSettingsTags.LASTFM,
                modifier = pad,
            )
        }
    }
}

@Composable
private fun lastFmStatus(
    user: String,
    queued: Int,
): String =
    if (queued == 0) {
        user
    } else {
        listOf(
            user,
            pluralStringResource(R.plurals.sources_scrobbles_queued, queued, queued),
        ).filter(String::isNotBlank).joinToString(" • ")
    }

@Composable
private fun SourceRowItem(
    row: SourceRow,
    onToggle: (Boolean) -> Unit,
    handle: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    GlassSurface(modifier.fillMaxWidth().testTag(SourcesSettingsTags.row(row.id)), shape = LumenTheme.shapes.lg, tone = GlassTone.Thin) {
        Row(Modifier.padding(horizontal = ROW_INSET, vertical = ROW_V), verticalAlignment = Alignment.CenterVertically) {
            handle()
            Spacer(Modifier.width(ROW_ITEM_GAP))
            SourceBadge(row.id)
            Spacer(Modifier.width(ROW_ITEM_GAP))
            Column(Modifier.weight(1f)) {
                Text(row.id.displayName, style = LumenTheme.typography.rowTitle, color = colors.textPrimary)
                Text(
                    stringResource(
                        when (row.statusLine()) {
                            SourceStatusLine.Off -> R.string.sources_status_off
                            SourceStatusLine.Unknown -> R.string.sources_status_unknown
                            SourceStatusLine.Working -> R.string.sources_status_working
                            SourceStatusLine.RegionBlocked -> R.string.sources_status_region
                            SourceStatusLine.Failing -> R.string.sources_status_failing
                        },
                    ),
                    style = LumenTheme.typography.caption,
                    color = colors.textSecondary,
                    modifier = Modifier.testTag(SourcesSettingsTags.status(row.id)),
                )
            }
            GlassSwitch(
                checked = row.enabled,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag(SourcesSettingsTags.toggle(row.id)),
                label = row.id.displayName,
            )
        }
    }
}

@Composable
private fun SectionLabel(
    text: String,
    modifier: Modifier,
) {
    Text(
        text,
        style = LumenTheme.typography.sectionTitle,
        color = LumenTheme.colors.textPrimary,
        modifier = modifier.padding(top = SECTION_TOP, bottom = SECTION_BOTTOM),
    )
}

@Composable
private fun <T> ChipRow(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = LumenTheme.dimens.screenPadding),
        horizontalArrangement = Arrangement.spacedBy(CHIP_GAP),
    ) {
        items(options, key = { it.toString() }) { option ->
            GlassChip(
                label = label(option),
                selected = option == selected,
                onSelectedChange = { onSelect(option) },
                showCheck = false,
                chipSize = GlassChipSize.Compact,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LanguageChips(
    selected: Set<String>,
    onToggle: (String) -> Unit,
    modifier: Modifier,
) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(CHIP_GAP), verticalArrangement = Arrangement.spacedBy(CHIP_ROW_GAP)) {
        UserPreferences.SaavnLanguages.forEach { language ->
            GlassChip(
                label = language.replaceFirstChar { it.titlecase(Locale.ROOT) },
                selected = language in selected,
                onSelectedChange = { onToggle(language) },
                chipSize = GlassChipSize.Compact,
            )
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    body: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier,
) {
    Row(modifier.fillMaxWidth().padding(vertical = SWITCH_V), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = LumenTheme.typography.rowTitle, color = LumenTheme.colors.textPrimary)
            Text(body, style = LumenTheme.typography.caption, color = LumenTheme.colors.textSecondary)
        }
        Spacer(Modifier.width(ROW_ITEM_GAP))
        GlassSwitch(checked = checked, onCheckedChange = onChange, label = title)
    }
}

@Composable
private fun ServiceRow(
    name: String,
    status: String,
    action: String?,
    onAction: () -> Unit,
    tag: String,
    modifier: Modifier,
) {
    Row(modifier.fillMaxWidth().padding(vertical = SWITCH_V).testTag(tag), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(name, style = LumenTheme.typography.rowTitle, color = LumenTheme.colors.textPrimary)
            Text(status, style = LumenTheme.typography.caption, color = LumenTheme.colors.textSecondary)
        }
        if (action != null) {
            Text(
                action,
                style = LumenTheme.typography.body.copy(fontWeight = FontWeight.SemiBold),
                color = LumenTheme.colors.eyebrow,
                modifier = Modifier.bubblyClickable(onClick = onAction, depth = BubbleDepth.Subtle).padding(ACTION_PAD),
            )
        }
    }
}

private val HEADER_TOP = 12.dp
private val HEADER_BOTTOM = 8.dp
private val HEADER_GAP = 12.dp
private val SECTION_TOP = 22.dp
private val SECTION_BOTTOM = 10.dp
private val ROW_GAP = 5.dp
private val ROW_INSET = 8.dp
private val ROW_V = 10.dp
private val ROW_ITEM_GAP = 10.dp
private val HANDLE = 36.dp
private val CHIP_GAP = 8.dp
private val CHIP_ROW_GAP = 14.dp
private val SWITCH_V = 10.dp
private val ACTION_PAD = 8.dp
