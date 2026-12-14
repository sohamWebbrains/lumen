package com.lumen.music.domain.model

enum class DownloadState {
    Queued,
    Downloading,
    Paused,
    Completed,
    Failed,
}

data class DownloadStatus(
    val state: DownloadState,
    val progress: Float = 0f,
    val bytes: Long = 0L,
)

enum class DownloadKind {
    Playlist,
    Album,
    Mix,
    Liked,
}

data class DownloadCollection(
    val key: String,
    val kind: DownloadKind,
    val title: String,
    val subtitle: String?,
    val artworkUrl: String?,
    val source: SourceId,
)

enum class DownloadPhase {
    None,
    Waiting,
    Downloading,
    Paused,
    Failed,
    Complete,
}

data class DownloadSummary(
    val phase: DownloadPhase = DownloadPhase.None,
    val progress: Float = 0f,
    val total: Int = 0,
    val failed: Int = 0,
) {
    val percent: Int get() = (progress * PERCENT).toInt().coerceIn(0, PERCENT)

    val active: Boolean get() = phase == DownloadPhase.Waiting || phase == DownloadPhase.Downloading

    val exists: Boolean get() = phase != DownloadPhase.None

    companion object {
        private const val PERCENT = 100
        val None = DownloadSummary()

        fun of(
            statuses: List<DownloadStatus?>,
            waitingForNetwork: Boolean,
        ): DownloadSummary {
            if (statuses.isEmpty()) return None
            val states = statuses.map { it?.state ?: DownloadState.Queued }
            val phase =
                when {
                    states.all { it == DownloadState.Completed } -> DownloadPhase.Complete
                    waitingForNetwork && states.any(::isPending) -> DownloadPhase.Waiting
                    states.any(::isPending) -> DownloadPhase.Downloading
                    states.any { it == DownloadState.Paused } -> DownloadPhase.Paused
                    else -> DownloadPhase.Failed
                }
            val progress =
                statuses.sumOf { if (it?.state == DownloadState.Completed) 1.0 else (it?.progress ?: 0f).toDouble() } / statuses.size
            return DownloadSummary(phase, progress.toFloat().coerceIn(0f, 1f), statuses.size, states.count { it == DownloadState.Failed })
        }

        private fun isPending(state: DownloadState): Boolean = state == DownloadState.Queued || state == DownloadState.Downloading
    }
}

data class DownloadedCollection(
    val collection: DownloadCollection,
    val trackKeys: List<String>,
    val summary: DownloadSummary,
)

data class DownloadedSong(
    val track: Track,
    val summary: DownloadSummary,
)

data class DownloadsSnapshot(
    val collections: List<DownloadedCollection> = emptyList(),
    val songs: List<DownloadedSong> = emptyList(),
) {
    val isEmpty: Boolean get() = collections.isEmpty() && songs.isEmpty()
}
