package com.lumen.music.core.designsystem.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

@Immutable
data class LumenShapes(
    val xs: Shape = RoundedCornerShape(12.dp),
    val sm: Shape = RoundedCornerShape(16.dp),
    val md: Shape = RoundedCornerShape(22.dp),
    val lg: Shape = RoundedCornerShape(24.dp),
    val xl: Shape = RoundedCornerShape(32.dp),
    val sheet: Shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    val pill: Shape = RoundedCornerShape(percent = 50),
    val circle: Shape = CircleShape,
)
