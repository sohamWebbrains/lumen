package com.lumen.music.core.designsystem.glass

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lumen.music.R
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.bubblyClickable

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
) {
    val colors = LumenTheme.colors
    val typography = LumenTheme.typography
    GlassSurface(
        modifier =
            modifier
                .fillMaxWidth()
                .height(height),
        shape = shape,
        tone = GlassTone.Thin,
        shadow = false,
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = FIELD_PADDING),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(ICON_SIZE))
                Spacer(Modifier.width(ICON_GAP))
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(text = placeholder, style = typography.body, color = colors.textTertiary, maxLines = 1)
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = typography.body.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.accent),
                    keyboardOptions = KeyboardOptions(imeAction = imeAction),
                    keyboardActions = KeyboardActions(onAny = { onImeAction() }),
                    modifier = Modifier.fillMaxWidth(),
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
