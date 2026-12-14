package com.lumen.music.feature.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.glass.BubbleButton
import com.lumen.music.core.designsystem.glass.GlassPill
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.glass.GlassTextField
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.core.ui.overlay.OverlayController

fun OverlayController.showEditProfile(viewModel: ProfileViewModel): Long {
    viewModel.startEdit()
    return showSheet { scope ->
        val draft by viewModel.draft.collectAsStateWithLifecycle()
        var shown by remember { mutableStateOf(draft) }
        draft?.let { shown = it }
        val picker =
            rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let(viewModel::setPhoto) }
        DisposableEffect(viewModel) { onDispose { viewModel.discard() } }
        shown?.let { current ->
            EditProfileContent(
                draft = current,
                actions =
                    EditProfileActions(
                        onPickPhoto = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        onRemovePhoto = viewModel::removePhoto,
                        onName = viewModel::setName,
                        onSave = {
                            viewModel.save()
                            scope.dismiss()
                        },
                    ),
            )
        }
    }
}

@Composable
fun EditProfileContent(
    draft: ProfileDraft,
    actions: EditProfileActions,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    val keyboard = LocalSoftwareKeyboardController.current
    val changePhoto = stringResource(R.string.edit_profile_change_photo)
    val save = {
        keyboard?.hide()
        actions.onSave()
    }
    Column(
        modifier.fillMaxWidth().padding(horizontal = SHEET_PADDING).testTag(ProfileTags.EDIT_SHEET),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.edit_profile_title),
            style = LumenTheme.typography.bigTitle.copy(fontSize = TITLE_SIZE.sp),
            color = colors.textPrimary,
            modifier = Modifier.fillMaxWidth().semantics { heading() },
        )
        Spacer(Modifier.height(AVATAR_TOP))
        Box(Modifier.bubblyClickable(onClick = actions.onPickPhoto, onClickLabel = changePhoto).testTag(ProfileTags.EDIT_PHOTO)) {
            ProfileAvatar(draft.avatarUri, draft.name, EDIT_AVATAR, contentDescription = changePhoto)
            GlassSurface(
                modifier = Modifier.align(Alignment.BottomEnd).size(CAMERA),
                shape = LumenTheme.shapes.circle,
                tone = GlassTone.Accent,
                contentAlignment = Alignment.Center,
            ) {
                Icon(LumenIcons.PhotoCamera, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(CAMERA_ICON))
            }
        }
        Spacer(Modifier.height(PILLS_TOP))
        Row(horizontalArrangement = Arrangement.spacedBy(PILL_GAP)) {
            GlassPill(changePhoto, actions.onPickPhoto, height = PILL_HEIGHT)
            if (draft.avatarUri != null) {
                GlassPill(
                    stringResource(R.string.edit_profile_remove_photo),
                    actions.onRemovePhoto,
                    Modifier.testTag(ProfileTags.EDIT_REMOVE),
                    height = PILL_HEIGHT,
                )
            }
        }
        Spacer(Modifier.height(FIELD_TOP))
        EyebrowText(stringResource(R.string.edit_profile_name), Modifier.fillMaxWidth())
        Spacer(Modifier.height(LABEL_GAP))
        GlassTextField(
            value = draft.name,
            onValueChange = actions.onName,
            placeholder = stringResource(R.string.edit_profile_name_hint),
            leadingIcon = null,
            shape = LumenTheme.shapes.md,
            height = FIELD_HEIGHT,
            imeAction = ImeAction.Done,
            onImeAction = save,
            capitalization = KeyboardCapitalization.Words,
            textStyle = LumenTheme.typography.body.copy(fontSize = FIELD_TEXT.sp),
            modifier = Modifier.testTag(ProfileTags.EDIT_NAME),
        )
        Spacer(Modifier.height(SAVE_TOP))
        BubbleButton(
            text = stringResource(R.string.edit_profile_save),
            onClick = save,
            modifier = Modifier.fillMaxWidth().testTag(ProfileTags.EDIT_SAVE),
        )
    }
}

private const val TITLE_SIZE = 28
private const val FIELD_TEXT = 18
private val SHEET_PADDING = 22.dp
private val AVATAR_TOP = 20.dp
private val EDIT_AVATAR = 112.dp
private val CAMERA = 36.dp
private val CAMERA_ICON = 18.dp
private val PILLS_TOP = 16.dp
private val PILL_GAP = 10.dp
private val PILL_HEIGHT = 36.dp
private val FIELD_TOP = 22.dp
private val LABEL_GAP = 8.dp
private val FIELD_HEIGHT = 56.dp
private val SAVE_TOP = 22.dp
