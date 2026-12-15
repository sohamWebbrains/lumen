package com.lumen.music.core.designsystem.glass

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lumen.music.R
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.core.motion.bubblyClickable

@Suppress("DEPRECATION")
@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = LumenIcons.Search,
    shape: Shape = LumenTheme.shapes.pill,
    height: Dp = FIELD_HEIGHT,
    imeAction: ImeAction = ImeAction.Search,
    onImeAction: () -> Unit = {},
    showClear: Boolean = true,
    focusRequester: FocusRequester? = null,
    singleLine: Boolean = true,
    textStyle: TextStyle = LumenTheme.typography.body,
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
) {
    val colors = LumenTheme.colors
    val focus = focusRequester ?: remember { FocusRequester() }
    GlassSurface(
        modifier =
            modifier
                .fillMaxWidth()
                .height(height.withText())
                .pointerInput(focus) { detectTapGestures { focus.requestFocus() } },
        shape = shape,
        tone = GlassTone.Thin,
        shadow = false,
        contentAlignment = if (verticalAlignment == Alignment.Top) Alignment.TopStart else Alignment.CenterStart,
    ) {
        Row(
            modifier =
                Modifier
                    .padding(horizontal = FIELD_PADDING)
                    .then(if (verticalAlignment == Alignment.Top) Modifier.padding(vertical = FIELD_PADDING) else Modifier),
            verticalAlignment = verticalAlignment,
        ) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(ICON_SIZE))
                Spacer(Modifier.width(ICON_GAP))
            }
            Box(Modifier.weight(1f), contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart) {
                if (value.isEmpty()) {
                    Text(text = placeholder, style = textStyle, color = colors.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = singleLine,
                    textStyle = textStyle.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.accent),
                    keyboardOptions = KeyboardOptions(imeAction = imeAction, capitalization = capitalization),
                    keyboardActions = KeyboardActions(onAny = { onImeAction() }),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = placeholder }
                            .focusRequester(focus),
                )
            }
            if (showClear && value.isNotEmpty()) {
                Spacer(Modifier.width(ICON_GAP))
                Icon(
                    imageVector = LumenIcons.Close,
                    contentDescription = stringResource(R.string.cd_clear),
                    tint = colors.textSecondary,
                    modifier =
                        Modifier
                            .size(CLEAR_SIZE)
                            .bubblyClickable(onClick = { onValueChange("") }),
                )
            }
        }
    }
}

private val FIELD_HEIGHT = 48.dp
private val FIELD_PADDING = 16.dp
private val ICON_SIZE = 20.dp
private val CLEAR_SIZE = 22.dp
private val ICON_GAP = 10.dp
