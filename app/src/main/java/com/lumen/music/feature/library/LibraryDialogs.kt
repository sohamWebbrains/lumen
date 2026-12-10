package com.lumen.music.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumen.music.R
import com.lumen.music.core.designsystem.glass.BubbleButton
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.glass.GlassTextField
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.ui.overlay.OverlayController

fun OverlayController.showCreatePlaylist(onCreate: (String) -> Unit): Long =
    showDialog { scope ->
        CreatePlaylistContent(
            onCancel = scope::dismiss,
            onCreate = { name ->
                scope.dismiss()
                onCreate(name)
            },
        )
    }

fun OverlayController.showConfirm(
    title: String,
    body: String,
    confirmLabel: String,
    cancelLabel: String,
    onConfirm: () -> Unit,
): Long =
    showDialog { scope ->
        ConfirmContent(
            title = title,
            body = body,
            confirmLabel = confirmLabel,
            cancelLabel = cancelLabel,
            onCancel = scope::dismiss,
            onConfirm = {
                scope.dismiss()
                onConfirm()
            },
        )
    }

@Composable
fun ColumnScope.CreatePlaylistContent(
    onCancel: () -> Unit,
    onCreate: (String) -> Unit,
    initialName: String = "",
    autoFocus: Boolean = true,
) {
    var name by remember { mutableStateOf(initialName) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val canCreate = name.isNotBlank()
    val submit = {
        if (name.isNotBlank()) {
            keyboard?.hide()
            onCreate(name.trim())
        }
    }
    LaunchedEffect(autoFocus) {
        if (autoFocus) {
            focus.requestFocus()
            keyboard?.show()
        }
    }
    Box(Modifier.testTag(LibraryTags.CREATE_DIALOG)) {
        GlassSurface(
            modifier = Modifier.size(PLUS_BUBBLE),
            shape = LumenTheme.shapes.circle,
            tone = GlassTone.Accent,
            contentAlignment = Alignment.Center,
        ) {
            Icon(LumenIcons.Add, contentDescription = null, tint = LumenTheme.colors.onAccent, modifier = Modifier.size(PLUS_ICON))
        }
    }
    Spacer(Modifier.height(TITLE_TOP))
    DialogTitle(stringResource(R.string.create_playlist_title))
    Spacer(Modifier.height(FIELD_TOP))
    GlassTextField(
        value = name,
        onValueChange = { name = it.take(NAME_LIMIT) },
        placeholder = stringResource(R.string.create_playlist_hint),
        leadingIcon = null,
        shape = LumenTheme.shapes.md,
        height = FIELD_HEIGHT,
        imeAction = ImeAction.Done,
        onImeAction = submit,
        showClear = false,
        focusRequester = focus,
        textStyle = LumenTheme.typography.body.copy(fontSize = FIELD_TEXT.sp),
        capitalization = KeyboardCapitalization.Words,
        modifier = Modifier.testTag(LibraryTags.CREATE_FIELD),
    )
    Spacer(Modifier.height(BUTTONS_TOP))
    DialogButtons(
        cancelLabel = stringResource(R.string.action_cancel),
        confirmLabel = stringResource(R.string.create_playlist_create),
        confirmEnabled = canCreate,
        onCancel = onCancel,
        onConfirm = submit,
        confirmTag = LibraryTags.CREATE_CONFIRM,
    )
}

@Composable
fun ColumnScope.ConfirmContent(
    title: String,
    body: String,
    confirmLabel: String,
    cancelLabel: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    Box(Modifier.testTag(LibraryTags.CONFIRM_DIALOG)) { DialogTitle(title) }
    Spacer(Modifier.height(BODY_TOP))
    Text(body, style = LumenTheme.typography.body, color = LumenTheme.colors.textSecondary)
    Spacer(Modifier.height(BUTTONS_TOP))
    DialogButtons(cancelLabel, confirmLabel, true, onCancel, onConfirm, LibraryTags.CONFIRM)
}

@Composable
private fun DialogTitle(text: String) {
    Text(
        text,
        style = LumenTheme.typography.sectionTitle.copy(fontSize = TITLE_SIZE.sp, lineHeight = TITLE_LINE.sp, fontWeight = FontWeight.Bold),
        color = LumenTheme.colors.textPrimary,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun DialogButtons(
    cancelLabel: String,
    confirmLabel: String,
    confirmEnabled: Boolean,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    confirmTag: String,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(BUTTON_GAP)) {
        BubbleButton(
            text = cancelLabel,
            onClick = onCancel,
            modifier = Modifier.weight(1f).testTag(LibraryTags.CANCEL),
            height = BUTTON_HEIGHT,
            tone = GlassTone.Regular,
        )
        BubbleButton(
            text = confirmLabel,
            onClick = onConfirm,
            enabled = confirmEnabled,
            modifier = Modifier.weight(1f).testTag(confirmTag),
            height = BUTTON_HEIGHT,
        )
    }
}

private const val NAME_LIMIT = 100
private const val TITLE_SIZE = 22
private const val TITLE_LINE = 28
private const val FIELD_TEXT = 18
private val PLUS_BUBBLE = 46.dp
private val PLUS_ICON = 24.dp
private val TITLE_TOP = 18.dp
private val FIELD_TOP = 20.dp
private val FIELD_HEIGHT = 56.dp
private val BODY_TOP = 10.dp
private val BUTTONS_TOP = 24.dp
private val BUTTON_GAP = 12.dp
private val BUTTON_HEIGHT = 46.dp
