package com.lumen.music.feature.settings

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.glass.GlassCard
import com.lumen.music.core.designsystem.glass.GlassChip
import com.lumen.music.core.designsystem.glass.GlassChipSize
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.glass.JellySlider
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.ThemeMode
import com.lumen.music.core.ui.overlay.LocalOverlayController
import com.lumen.music.feature.profile.ProfileAvatar
import com.lumen.music.feature.profile.ProfileViewModel
import com.lumen.music.feature.profile.showEditProfile
import kotlin.math.roundToInt

object SettingsTags {
    const val SCREEN = "settings"
    const val ACCOUNT = "settings_account"
    const val PLAYBACK = "settings_playback"
    const val EQUALIZER = "settings_equalizer"
    const val AUDIO_QUALITY = "settings_audio_quality"
    const val STORAGE = "settings_storage"
    const val SOURCES = "settings_sources"
    const val GLASS = "settings_glass"
    const val DYNAMIC_COLOR = "settings_dynamic_color"
    const val REDUCE_MOTION = "settings_reduce_motion"
    const val NOTIFICATIONS = "settings_notifications"
    const val PRIVACY = "settings_privacy"
    const val ABOUT = "settings_about"

    fun theme(mode: ThemeMode) = "settings_theme_${mode.name}"
}

data class SettingsLinks(
    val onBack: () -> Unit = {},
    val onPlayback: () -> Unit = {},
    val onEqualizer: () -> Unit = {},
    val onAudioQuality: () -> Unit = {},
    val onStorage: () -> Unit = {},
    val onSources: () -> Unit = {},
    val onAbout: () -> Unit = {},
)

data class SettingsActions(
    val onAccount: () -> Unit = {},
    val onTheme: (ThemeMode) -> Unit = {},
    val onGlassIntensity: (Float) -> Unit = {},
    val onDynamicColor: (Boolean) -> Unit = {},
    val onReduceMotion: (Boolean) -> Unit = {},
    val onNotifications: () -> Unit = {},
    val onPrivacy: () -> Unit = {},
)

@Composable
fun SettingsScreen(
    links: SettingsLinks,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
    profileViewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val profile by profileViewModel.state.collectAsStateWithLifecycle()
    val overlays = LocalOverlayController.current
    val resources = LocalResources.current
    val exportTo =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(EXPORT_TYPE)) { uri -> uri?.let(viewModel::export) }
    SettingsEventToasts(viewModel)
    SettingsContent(
        state = state,
        links = links,
        actions =
            SettingsActions(
                onAccount = { if (profile.loaded) overlays.showEditProfile(profileViewModel) },
                onTheme = viewModel::setThemeMode,
                onGlassIntensity = viewModel::setGlassIntensity,
                onDynamicColor = viewModel::setDynamicColor,
                onReduceMotion = viewModel::setReduceMotion,
                onNotifications = { overlays.showNotificationSettings(viewModel) },
                onPrivacy = {
                    overlays.showPrivacy(viewModel, resources) {
                        try {
                            exportTo.launch(resources.getString(R.string.settings_export_file, viewModel.today))
                        } catch (_: ActivityNotFoundException) {
                            overlays.showToast(resources.getString(R.string.settings_export_failed))
                        }
                    }
                },
            ),
        modifier = modifier,
    )
}

@Composable
private fun SettingsEventToasts(viewModel: SettingsViewModel) {
    val overlays = LocalOverlayController.current
    val resources = LocalResources.current
    val done = LumenIcons.CheckCircle
    val failed = LumenIcons.Error
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            val (text, icon) =
                when (event) {
                    SettingsEvent.SearchCleared -> R.string.settings_clear_search_done to done
                    SettingsEvent.PlaysCleared -> R.string.settings_clear_plays_done to done
                    SettingsEvent.ClearFailed -> R.string.settings_clear_failed to failed
                    SettingsEvent.Exported -> R.string.settings_export_done to done
                    SettingsEvent.ExportFailed -> R.string.settings_export_failed to failed
                }
            overlays.showToast(resources.getString(text), icon)
        }
    }
}

@Composable
fun SettingsContent(
    state: SettingsState,
    links: SettingsLinks,
    actions: SettingsActions,
    modifier: Modifier = Modifier,
) {
    SettingsPage(
        eyebrow = stringResource(R.string.settings_eyebrow),
        title = stringResource(R.string.settings_title),
        onBack = links.onBack,
        modifier = modifier.testTag(SettingsTags.SCREEN),
    ) {
        AccountCard(state, actions.onAccount)
        Spacer(Modifier.height(SettingsCardGap))
        SettingsGroup {
            SettingsLink(
                LumenIcons.PlayArrowFilled,
                stringResource(R.string.settings_playback),
                links.onPlayback,
                Modifier.testTag(SettingsTags.PLAYBACK),
            )
            SettingsLink(
                LumenIcons.Equalizer,
                stringResource(R.string.settings_equalizer),
                links.onEqualizer,
                Modifier.testTag(SettingsTags.EQUALIZER),
            )
            SettingsLink(
                LumenIcons.Tune,
                stringResource(R.string.settings_audio_quality),
                links.onAudioQuality,
                Modifier.testTag(SettingsTags.AUDIO_QUALITY),
            )
            SettingsLink(
                LumenIcons.HardDrive,
                stringResource(R.string.settings_storage),
                links.onStorage,
                Modifier.testTag(SettingsTags.STORAGE),
            )
            SettingsLink(
                LumenIcons.Link,
                stringResource(R.string.settings_sources),
                links.onSources,
                Modifier.testTag(SettingsTags.SOURCES),
            )
        }
        Spacer(Modifier.height(SettingsCardGap))
        AppearanceCard(state, actions)
        Spacer(Modifier.height(SettingsCardGap))
        SettingsGroup {
            SettingsLink(
                LumenIcons.Notifications,
                stringResource(R.string.settings_notifications),
                actions.onNotifications,
                Modifier.testTag(SettingsTags.NOTIFICATIONS),
            )
            SettingsLink(
                LumenIcons.Shield,
                stringResource(R.string.settings_privacy),
                actions.onPrivacy,
                Modifier.testTag(SettingsTags.PRIVACY),
            )
            SettingsLink(LumenIcons.Info, stringResource(R.string.settings_about), links.onAbout, Modifier.testTag(SettingsTags.ABOUT))
        }
    }
}

@Composable
private fun AccountCard(
    state: SettingsState,
    onClick: () -> Unit,
) {
    val colors = LumenTheme.colors
    GlassCard(Modifier.fillMaxWidth().testTag(SettingsTags.ACCOUNT), onClick = onClick) {
        Row(Modifier.padding(ACCOUNT_PADDING), verticalAlignment = Alignment.CenterVertically) {
            ProfileAvatar(state.avatarUri, state.name, AVATAR, contentDescription = null)
            Spacer(Modifier.width(AVATAR_GAP))
            Column(Modifier.weight(1f)) {
                EyebrowText(stringResource(R.string.settings_account))
                Text(
                    state.name.ifBlank { if (state.loaded) stringResource(R.string.settings_account_unnamed) else "" },
                    style = LumenTheme.typography.rowTitle.copy(fontSize = NAME_SIZE.sp, fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(stringResource(R.string.settings_account_note), style = LumenTheme.typography.caption, color = colors.textSecondary)
            }
            Icon(LumenIcons.ChevronRight, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(CHEVRON))
        }
    }
}

@Composable
private fun AppearanceCard(
    state: SettingsState,
    actions: SettingsActions,
) {
    val colors = LumenTheme.colors
    val glassLabel = stringResource(R.string.settings_glass)
    GlassSurface(Modifier.fillMaxWidth(), shape = LumenTheme.shapes.lg, tone = GlassTone.Regular) {
        Column(Modifier.padding(CARD_PADDING)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(LumenIcons.LightMode, contentDescription = null, tint = colors.eyebrow, modifier = Modifier.size(CARD_ICON))
                Spacer(Modifier.width(CARD_ICON_GAP))
                Text(
                    stringResource(R.string.settings_appearance),
                    style = LumenTheme.typography.rowTitle.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    modifier = Modifier.semantics { heading() },
                )
            }
            Row(Modifier.padding(top = CHIPS_TOP), horizontalArrangement = Arrangement.spacedBy(CHIP_GAP)) {
                ThemeChoices.forEach { (mode, label) ->
                    GlassChip(
                        label = stringResource(label),
                        selected = state.themeMode == mode,
                        onSelectedChange = { actions.onTheme(mode) },
                        showCheck = false,
                        chipSize = GlassChipSize.Compact,
                        modifier = Modifier.testTag(SettingsTags.theme(mode)),
                    )
                }
            }
            Row(Modifier.padding(top = GLASS_TOP), verticalAlignment = Alignment.CenterVertically) {
                Text(glassLabel, style = LumenTheme.typography.body, color = colors.textPrimary, modifier = Modifier.weight(1f))
                Text(
                    stringResource(R.string.settings_percent, (state.glassIntensity * PERCENT).roundToInt()),
                    style = LumenTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.eyebrow,
                )
            }
            JellySlider(
                value = state.glassIntensity,
                onValueChange = actions.onGlassIntensity,
                steps = GLASS_STEPS,
                modifier = Modifier.testTag(SettingsTags.GLASS).semantics { contentDescription = glassLabel },
            )
            SettingsToggle(
                stringResource(R.string.settings_dynamic_color),
                state.dynamicColor,
                actions.onDynamicColor,
                SettingsTags.DYNAMIC_COLOR,
                Modifier.padding(top = AFTER_SLIDER),
            )
            SettingsToggle(
                stringResource(R.string.settings_reduce_motion),
                state.reduceMotion,
                actions.onReduceMotion,
                SettingsTags.REDUCE_MOTION,
                Modifier.padding(top = TOGGLE_TOP),
            )
        }
    }
}

private val ThemeChoices =
    listOf(
        ThemeMode.Dark to R.string.settings_theme_dark,
        ThemeMode.Light to R.string.settings_theme_light,
        ThemeMode.System to R.string.settings_theme_auto,
    )
private const val EXPORT_TYPE = "application/json"
private const val PERCENT = 100
private const val GLASS_STEPS = 19
private const val NAME_SIZE = 17
private val ACCOUNT_PADDING = 12.dp
private val AVATAR = 49.dp
private val AVATAR_GAP = 14.dp
private val CHEVRON = 18.dp
private val CARD_PADDING = 16.dp
private val CARD_ICON = 20.dp
private val CARD_ICON_GAP = 12.dp
private val CHIPS_TOP = 12.dp
private val CHIP_GAP = 8.dp
private val GLASS_TOP = 18.dp
private val TOGGLE_TOP = 2.dp
private val AFTER_SLIDER = 12.dp
