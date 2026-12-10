package com.lumen.music.playback

import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionCommands

@OptIn(UnstableApi::class)
object SessionButtons {
    const val ACTION_TOGGLE_LIKE = "com.lumen.music.TOGGLE_LIKE"
    const val ACTION_TOGGLE_SHUFFLE = "com.lumen.music.TOGGLE_SHUFFLE"

    val ToggleLike = SessionCommand(ACTION_TOGGLE_LIKE, Bundle.EMPTY)
    val ToggleShuffle = SessionCommand(ACTION_TOGGLE_SHUFFLE, Bundle.EMPTY)

    fun sessionCommands(base: SessionCommands): SessionCommands =
        base
            .buildUpon()
            .add(ToggleLike)
            .add(ToggleShuffle)
            .build()

    fun buttons(
        liked: Boolean,
        shuffle: Boolean,
    ): List<CommandButton> =
        listOf(
            CommandButton
                .Builder(if (liked) CommandButton.ICON_HEART_FILLED else CommandButton.ICON_HEART_UNFILLED)
                .setDisplayName(if (liked) "Remove like" else "Like")
                .setSessionCommand(ToggleLike)
                .setSlots(CommandButton.SLOT_FORWARD_SECONDARY, CommandButton.SLOT_OVERFLOW)
                .build(),
            CommandButton
                .Builder(if (shuffle) CommandButton.ICON_SHUFFLE_ON else CommandButton.ICON_SHUFFLE_OFF)
                .setDisplayName(if (shuffle) "Shuffle off" else "Shuffle on")
                .setSessionCommand(ToggleShuffle)
                .setSlots(CommandButton.SLOT_BACK_SECONDARY, CommandButton.SLOT_OVERFLOW)
                .build(),
        )
}
