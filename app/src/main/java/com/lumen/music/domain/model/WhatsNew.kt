package com.lumen.music.domain.model

enum class UpdateKind {
    Album,
    Single,
    Playlist,
}

enum class UpdateTargetKind(
    val prefix: String,
) {
    Album("album"),
    Artist("artist"),
    Playlist("playlist"),
}

data class UpdateTarget(
    val kind: UpdateTargetKind,
    val key: String,
) {
    val encoded: String get() = "${kind.prefix}$SEPARATOR$key"

    companion object {
        private const val SEPARATOR = "/"

        fun decode(raw: String?): UpdateTarget? {
            val prefix = raw?.substringBefore(SEPARATOR, "")
            val kind = UpdateTargetKind.entries.firstOrNull { it.prefix == prefix } ?: return null
            val key = raw?.substringAfter(SEPARATOR).orEmpty()
            return if (key.isEmpty()) null else UpdateTarget(kind, key)
        }
    }
}

data class MusicUpdate(
    val id: Long,
    val kind: UpdateKind,
    val title: String,
    val person: String,
    val artworkUrl: String?,
    val target: UpdateTarget?,
    val trackCount: Int,
    val createdAt: Long,
    val read: Boolean,
)
