package com.lumen.music.core.designsystem.glass

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector

@Immutable
data class NavBarItem(
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
)
