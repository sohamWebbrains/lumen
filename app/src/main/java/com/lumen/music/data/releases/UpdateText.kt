package com.lumen.music.data.releases

import android.content.res.Resources
import com.lumen.music.R
import com.lumen.music.domain.model.MusicUpdate
import com.lumen.music.domain.model.UpdateKind

fun MusicUpdate.eyebrow(resources: Resources): String =
    resources.getString(if (kind == UpdateKind.Playlist) R.string.updates_playlist_update else R.string.updates_new_release)

fun MusicUpdate.description(resources: Resources): String =
    when (kind) {
        UpdateKind.Album -> {
            resources.getString(R.string.updates_album_released, person)
        }

        UpdateKind.Single -> {
            resources.getString(R.string.updates_single_released, person)
        }

        UpdateKind.Playlist -> {
            if (person.isBlank()) {
                resources.getQuantityString(R.plurals.updates_tracks_added, trackCount, trackCount)
            } else {
                resources.getQuantityString(R.plurals.updates_tracks_added_by, trackCount, trackCount, person)
            }
        }
    }
