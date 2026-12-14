@file:Suppress("MatchingDeclarationName")

package com.lumen.music.feature.settings

import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumen.music.R
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.ui.overlay.OverlayController
import com.lumen.music.feature.library.showConfirm
import com.lumen.music.feature.player.OptionRow

object SettingsSheetTags {
    const val NOTIFICATIONS = "settings_notifications_sheet"
    const val NEW_RELEASES = "settings_new_releases"
    const val SYSTEM = "settings_notifications_system"
    const val SYSTEM_OFF = "settings_notifications_system_off"
    const val PRIVACY = "settings_privacy_sheet"
    const val CLEAR_SEARCH = "settings_clear_search"
    const val CLEAR_PLAYS = "settings_clear_plays"
    const val EXPORT = "settings_export"
}

fun OverlayController.showNotificationSettings(viewModel: SettingsViewModel): Long =
    showSheet {
        val state by viewModel.state.collectAsStateWithLifecycle()
        val context = LocalContext.current
        var allowed by remember { mutableStateOf(true) }
        LifecycleResumeEffect(context) {
            allowed = NotificationManagerCompat.from(context).areNotificationsEnabled()
            onPauseOrDispose {}
        }
        NotificationSettingsContent(
            newReleases = state.newReleases,
            systemAllowed = allowed,
            onNewReleases = viewModel::setNewReleases,
            onSystemSettings = context::openNotificationSettings,
        )
    }

fun OverlayController.showPrivacy(
    viewModel: SettingsViewModel,
    resources: Resources,
    onExport: () -> Unit,
): Long =
    showSheet { sheet ->
        PrivacyContent(
            onClearSearch = {
                sheet.dismiss()
                showConfirm(
                    title = resources.getString(R.string.settings_clear_search),
                    body = resources.getString(R.string.settings_clear_search_body),
                    confirmLabel = resources.getString(R.string.settings_clear_confirm),
                    cancelLabel = resources.getString(R.string.action_cancel),
                    onConfirm = viewModel::clearSearchHistory,
                )
            },
            onClearPlays = {
                sheet.dismiss()
                showConfirm(
                    title = resources.getString(R.string.settings_clear_plays),
                    body = resources.getString(R.string.settings_clear_plays_body),
                    confirmLabel = resources.getString(R.string.settings_clear_confirm),
                    cancelLabel = resources.getString(R.string.action_cancel),
                    onConfirm = viewModel::clearPlayHistory,
                )
            },
            onExport = {
                sheet.dismiss()
                onExport()
            },
        )
    }

@Composable
fun NotificationSettingsContent(
    newReleases: Boolean,
    systemAllowed: Boolean,
    onNewReleases: (Boolean) -> Unit,
    onSystemSettings: () -> Unit,
) {
    val colors = LumenTheme.colors
    Column(Modifier.fillMaxWidth().padding(horizontal = SHEET_PADDING).testTag(SettingsSheetTags.NOTIFICATIONS)) {
        SheetTitle(stringResource(R.string.settings_notifications))
        SettingsToggle(
            stringResource(R.string.settings_new_releases),
            newReleases,
            onNewReleases,
            SettingsSheetTags.NEW_RELEASES,
            Modifier.padding(top = BODY_TOP),
        )
        Text(
            stringResource(R.string.settings_new_releases_body),
            style = LumenTheme.typography.caption,
            color = colors.textSecondary,
            modifier = Modifier.padding(top = NOTE_TOP),
        )
        if (!systemAllowed) {
            Text(
                stringResource(R.string.settings_notifications_off),
                style = LumenTheme.typography.caption,
                color = colors.danger,
                modifier = Modifier.padding(top = BODY_TOP).testTag(SettingsSheetTags.SYSTEM_OFF),
            )
        }
        Spacer(Modifier.height(NOTE_TOP))
        OptionRow(
            LumenIcons.Settings,
            stringResource(R.string.settings_notifications_system),
            SettingsSheetTags.SYSTEM,
            onSystemSettings,
        )
        Spacer(Modifier.height(SHEET_BOTTOM))
    }
}

@Composable
fun PrivacyContent(
    onClearSearch: () -> Unit,
    onClearPlays: () -> Unit,
    onExport: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = SHEET_PADDING).testTag(SettingsSheetTags.PRIVACY)) {
        SheetTitle(stringResource(R.string.settings_privacy))
        Text(
            stringResource(R.string.settings_privacy_body),
            style = LumenTheme.typography.caption,
            color = LumenTheme.colors.textSecondary,
            modifier = Modifier.padding(top = NOTE_TOP, bottom = NOTE_TOP),
        )
        OptionRow(LumenIcons.Search, stringResource(R.string.settings_clear_search), SettingsSheetTags.CLEAR_SEARCH, onClearSearch)
        OptionRow(LumenIcons.History, stringResource(R.string.settings_clear_plays), SettingsSheetTags.CLEAR_PLAYS, onClearPlays)
        OptionRow(LumenIcons.Download, stringResource(R.string.settings_export), SettingsSheetTags.EXPORT, onExport)
        Spacer(Modifier.height(SHEET_BOTTOM))
    }
}

@Composable
private fun SheetTitle(text: String) {
    Text(
        text,
        style = LumenTheme.typography.bigTitle.copy(fontSize = TITLE_SIZE.sp),
        color = LumenTheme.colors.textPrimary,
        modifier = Modifier.semantics { heading() },
    )
}

private fun Context.openNotificationSettings() {
    runCatching {
        startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

private const val TITLE_SIZE = 24
private val SHEET_PADDING = 22.dp
private val SHEET_BOTTOM = 12.dp
private val BODY_TOP = 16.dp
private val NOTE_TOP = 8.dp
