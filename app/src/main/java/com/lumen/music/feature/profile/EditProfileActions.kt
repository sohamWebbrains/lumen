package com.lumen.music.feature.profile

data class EditProfileActions(
    val onPickPhoto: () -> Unit = {},
    val onRemovePhoto: () -> Unit = {},
    val onName: (String) -> Unit = {},
    val onSave: () -> Unit = {},
)
