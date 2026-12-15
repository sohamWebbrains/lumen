package com.lumen.music.core.designsystem.glass

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.core.motion.BubblyIndication
import com.lumen.music.core.motion.LumenHaptic
import com.lumen.music.core.motion.rememberHaptics

@Composable
fun GlassPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = PILL_HEIGHT,
    onLongClick: (() -> Unit)? = null,
    longClickLabel: String? = null,
) {
    val haptics = rememberHaptics()
    val longPress: (() -> Unit)? =
        onLongClick?.let { action ->
            {
                haptics.perform(LumenHaptic.Confirm)
                action()
            }
        }
    val actions =
        if (onLongClick != null && longClickLabel != null) {
            Modifier.semantics {
                customActions =
                    listOf(
                        CustomAccessibilityAction(longClickLabel) {
                            onLongClick()
                            true
                        },
                    )
            }
        } else {
            Modifier
        }
    GlassSurface(
        modifier =
            modifier
                .height(height.withText())
                .combinedClickable(
                    interactionSource = null,
                    indication = BubblyIndication.Regular,
                    role = Role.Button,
                    onLongClick = longPress,
                    onClick = onClick,
                ).then(actions),
        shape = LumenTheme.shapes.pill,
        tone = GlassTone.Thin,
        shadow = false,
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = LumenTheme.typography.body.copy(fontSize = PILL_TEXT.sp),
            color = LumenTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = PILL_PADDING),
        )
    }
}

private val PILL_HEIGHT = 30.dp
private val PILL_PADDING = 13.dp
private const val PILL_TEXT = 15
