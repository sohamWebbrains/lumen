package com.lumen.music.feature.settings

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.glass.GlassChip
import com.lumen.music.core.designsystem.glass.GlassChipSize
import com.lumen.music.core.designsystem.glass.GlassIconButton
import com.lumen.music.core.designsystem.glass.GlassPill
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.glass.GlassSwitch
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.ui.overlay.LocalOverlayController
import com.lumen.music.data.local.prefs.UserPreferences
import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.domain.text.ByteFormat
import com.lumen.music.feature.shell.LocalBottomChromePadding

object AudioQualityStorageTags {
    const val SCREEN = "audio_quality_storage"
    const val BACK = "audio_quality_storage_back"
    const val WIFI_ONLY = "audio_quality_storage_wifi"
    const val CLEAR = "audio_quality_storage_clear"
    const val LIMIT_HINT = "audio_quality_storage_limit_hint"

    fun streaming(quality: AudioQuality) = "audio_quality_streaming_${quality.name}"

    fun download(quality: AudioQuality) = "audio_quality_download_${quality.name}"

    fun limit(megabytes: Int) = "audio_quality_limit_$megabytes"
}

data class AudioQualityStorageActions(
    val onBack: () -> Unit = {},
    val onStreaming: (AudioQuality) -> Unit = {},
    val onDownload: (AudioQuality) -> Unit = {},
    val onWifiOnly: (Boolean) -> Unit = {},
    val onCacheLimit: (Int) -> Unit = {},
    val onClear: () -> Unit = {},
)

@Composable
fun AudioQualityStorageScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AudioQualityStorageViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val overlays = LocalOverlayController.current
    val cleared = stringResource(R.string.storage_cleared)
    val icon = LumenIcons.CheckCircle
    LaunchedEffect(viewModel) { viewModel.clearedEvents.collect { overlays.showToast(cleared, icon) } }
    AudioQualityStorageContent(
        state = state,
        actions =
            AudioQualityStorageActions(
                onBack = onBack,
                onStreaming = viewModel::setStreaming,
                onDownload = viewModel::setDownload,
                onWifiOnly = viewModel::setWifiOnly,
                onCacheLimit = viewModel::setCacheLimit,
                onClear = viewModel::clearCache,
            ),
        modifier = modifier,
    )
}

@Composable
fun AudioQualityStorageContent(
    state: AudioQualityStorageState,
    actions: AudioQualityStorageActions,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    Column(
        modifier
            .fillMaxSize()
            .testTag(AudioQualityStorageTags.SCREEN)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = SIDE)
            .padding(bottom = LocalBottomChromePadding.current + LumenTheme.dimens.sectionGap),
    ) {
        Row(Modifier.height(BAR_HEIGHT), verticalAlignment = Alignment.CenterVertically) {
            GlassIconButton(
                icon = LumenIcons.ChevronLeft,
                contentDescription = stringResource(R.string.cd_back),
                onClick = actions.onBack,
                size = BUBBLE,
                modifier = Modifier.testTag(AudioQualityStorageTags.BACK),
            )
            Spacer(Modifier.width(EYEBROW_GAP))
            EyebrowText(stringResource(R.string.storage_eyebrow))
        }
        Text(
            stringResource(R.string.storage_title),
            style =
                LumenTheme.typography.bigTitle.copy(
                    fontSize = TITLE_SIZE.sp,
                    lineHeight = TITLE_LINE.sp,
                    fontWeight = FontWeight.Bold,
                ),
            color = colors.textPrimary,
            modifier = Modifier.padding(top = TITLE_TOP, bottom = TITLE_BOTTOM).semantics { heading() },
        )
        QualityCard(
            icon = LumenIcons.GraphicEq,
            title = stringResource(R.string.storage_streaming_quality),
            selected = state.streaming,
            note = stringResource(R.string.storage_audius_note),
            tag = AudioQualityStorageTags::streaming,
            onSelect = actions.onStreaming,
        )
        Spacer(Modifier.height(CARD_GAP))
        QualityCard(
            icon = LumenIcons.Download,
            title = stringResource(R.string.storage_download_quality),
            selected = state.download,
            note =
                stringResource(
                    if (state.download == AudioQuality.VeryHigh) R.string.storage_lossless_note else R.string.storage_audius_note,
                ),
            tag = AudioQualityStorageTags::download,
            onSelect = actions.onDownload,
        ) {
            Row(Modifier.fillMaxWidth().padding(top = SWITCH_TOP), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.storage_wifi_only),
                    style = LumenTheme.typography.body,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                GlassSwitch(state.wifiOnly, actions.onWifiOnly, Modifier.testTag(AudioQualityStorageTags.WIFI_ONLY))
            }
        }
        Text(
            stringResource(R.string.storage_section),
            style = LumenTheme.typography.sectionTitle.copy(fontSize = SECTION_SIZE.sp, fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
            modifier = Modifier.padding(top = SECTION_TOP, bottom = SECTION_BOTTOM).semantics { heading() },
        )
        CacheCard(state, actions)
    }
}

@Composable
private fun QualityCard(
    icon: ImageVector,
    title: String,
    selected: AudioQuality,
    note: String,
    tag: (AudioQuality) -> String,
    onSelect: (AudioQuality) -> Unit,
    extra: @Composable () -> Unit = {},
) {
    val colors = LumenTheme.colors
    GlassSurface(Modifier.fillMaxWidth(), shape = LumenTheme.shapes.lg, tone = GlassTone.Regular) {
        Column(Modifier.padding(CARD_PADDING)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = colors.eyebrow, modifier = Modifier.size(CARD_ICON))
                Spacer(Modifier.width(CARD_ICON_GAP))
                Text(
                    title,
                    style = LumenTheme.typography.rowTitle.copy(fontSize = CARD_TITLE.sp, fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )
            }
            Row(
                Modifier.padding(top = CHIPS_TOP).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(CHIP_GAP),
            ) {
                AudioQuality.entries.forEach { quality ->
                    GlassChip(
                        label = stringResource(quality.label),
                        selected = quality == selected,
                        onSelectedChange = { onSelect(quality) },
                        showCheck = false,
                        chipSize = GlassChipSize.Compact,
                        modifier = Modifier.testTag(tag(quality)),
                    )
                }
            }
            Text(
                note,
                style = LumenTheme.typography.caption,
                color = colors.textTertiary,
                modifier = Modifier.padding(top = NOTE_TOP),
            )
            extra()
        }
    }
}

@Composable
private fun CacheCard(
    state: AudioQualityStorageState,
    actions: AudioQualityStorageActions,
) {
    val colors = LumenTheme.colors
    GlassSurface(Modifier.fillMaxWidth(), shape = LumenTheme.shapes.lg, tone = GlassTone.Regular) {
        Column(Modifier.padding(CARD_PADDING)) {
            EyebrowText(stringResource(R.string.storage_audio_cache))
            Text(
                ByteFormat.short(state.cacheBytes),
                style =
                    LumenTheme.typography.bigTitle.copy(
                        fontSize = USED_SIZE.sp,
                        lineHeight = USED_LINE.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                color = colors.textPrimary,
                modifier = Modifier.padding(top = USED_TOP),
            )
            Text(
                stringResource(R.string.storage_cache_limit, ByteFormat.limit(state.activeLimitMb)),
                style = LumenTheme.typography.body,
                color = colors.textSecondary,
            )
            val limitBytes = state.activeLimitMb * BYTES_PER_MB
            CacheBar((state.cacheBytes / limitBytes).coerceIn(0f, 1f))
            Row(
                Modifier.padding(top = CHIPS_TOP).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(CHIP_GAP),
            ) {
                UserPreferences.CacheLimitsMb.forEach { megabytes ->
                    GlassChip(
                        label = ByteFormat.limit(megabytes),
                        selected = megabytes == state.cacheLimitMb,
                        onSelectedChange = { actions.onCacheLimit(megabytes) },
                        showCheck = false,
                        chipSize = GlassChipSize.Compact,
                        modifier = Modifier.testTag(AudioQualityStorageTags.limit(megabytes)),
                    )
                }
            }
            if (state.limitPending) {
                Text(
                    stringResource(R.string.storage_limit_hint),
                    style = LumenTheme.typography.caption,
                    color = colors.textTertiary,
                    modifier = Modifier.padding(top = NOTE_TOP).testTag(AudioQualityStorageTags.LIMIT_HINT),
                )
            }
            GlassPill(
                label = stringResource(R.string.storage_clear),
                onClick = actions.onClear,
                height = CLEAR_HEIGHT,
                modifier = Modifier.padding(top = CLEAR_TOP).testTag(AudioQualityStorageTags.CLEAR),
            )
        }
    }
}

@Composable
private fun CacheBar(fraction: Float) {
    val colors = LumenTheme.colors
    val gradient = colors.progressGradient
    val track = colors.trackInactive
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = BAR_TOP)
            .height(BAR)
            .clip(LumenTheme.shapes.pill)
            .drawBehind { drawRect(track) },
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction)
                .fillMaxHeight()
                .clip(LumenTheme.shapes.pill)
                .drawBehind { drawRect(gradient) },
        )
    }
}

val AudioQuality.label: Int
    get() =
        when (this) {
            AudioQuality.Low -> R.string.storage_quality_low
            AudioQuality.Normal -> R.string.storage_quality_normal
            AudioQuality.High -> R.string.storage_quality_high
            AudioQuality.VeryHigh -> R.string.storage_quality_very_high
        }

private const val BYTES_PER_MB = 1024f * 1024f
private const val TITLE_SIZE = 30
private const val TITLE_LINE = 38
private const val CARD_TITLE = 17
private const val SECTION_SIZE = 21
private const val USED_SIZE = 32
private const val USED_LINE = 38
private val SIDE = 21.dp
private val BAR_HEIGHT = 60.dp
private val BUBBLE = 36.dp
private val EYEBROW_GAP = 12.dp
private val TITLE_TOP = 4.dp
private val TITLE_BOTTOM = 18.dp
private val CARD_GAP = 12.dp
private val CARD_PADDING = 18.dp
private val CARD_ICON = 24.dp
private val CARD_ICON_GAP = 12.dp
private val CHIPS_TOP = 14.dp
private val CHIP_GAP = 8.dp
private val NOTE_TOP = 10.dp
private val SWITCH_TOP = 12.dp
private val SECTION_TOP = 26.dp
private val SECTION_BOTTOM = 10.dp
private val USED_TOP = 4.dp
private val BAR_TOP = 14.dp
private val BAR = 6.dp
private val CLEAR_TOP = 16.dp
private val CLEAR_HEIGHT = 38.dp
