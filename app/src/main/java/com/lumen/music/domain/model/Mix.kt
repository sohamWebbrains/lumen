package com.lumen.music.domain.model

enum class MixKind(
    val idPrefix: String,
) {
    Daily("daily"),
    FreshFinds("fresh-finds"),
    NewForYou("new-for-you"),
    Throwback("throwback"),
    OnRepeat("on-repeat"),
    Similar("similar:"),
}

data class Mix(
    val id: String,
    val kind: MixKind,
    val number: Int,
    val genres: List<Genre>,
    val tracks: List<Track>,
) {
    val playlistKey: String get() = playlistKeyOf(id)

    val englishTitle: String get() = englishTitleOf(id)

    companion object {
        const val DAILY_COUNT = 4
        const val TRACKS_PER_MIX = 30
        const val MIN_TRACKS = 5
        private const val PLAYLIST_PREFIX = "mix:"

        fun dailyId(number: Int): String = "${MixKind.Daily.idPrefix}-$number"

        fun idOf(kind: MixKind): String = kind.idPrefix

        fun similarId(artist: String): String = MixKind.Similar.idPrefix + artist.trim()

        fun similarArtistOf(id: String): String = id.removePrefix(MixKind.Similar.idPrefix)

        fun kindOf(id: String): MixKind? =
            when {
                id.startsWith("${MixKind.Daily.idPrefix}-") -> MixKind.Daily
                id.startsWith(MixKind.Similar.idPrefix) && id.length > MixKind.Similar.idPrefix.length -> MixKind.Similar
                else -> MixKind.entries.firstOrNull { it.idPrefix == id }
            }

        fun numberOf(id: String): Int = id.substringAfterLast('-').toIntOrNull()?.takeIf { kindOf(id) == MixKind.Daily } ?: 0

        fun playlistKeyOf(id: String): String = ContentKey.of(SourceId.LOCAL, PLAYLIST_PREFIX + id)

        fun idFromPlaylistKey(key: String): String? =
            ContentKey
                .rawIdOf(key)
                .takeIf {
                    it.startsWith(PLAYLIST_PREFIX)
                }?.removePrefix(PLAYLIST_PREFIX)

        fun englishTitleOf(id: String): String =
            when (kindOf(id)) {
                MixKind.Daily -> "Daily Mix ${numberOf(id)}"
                MixKind.FreshFinds -> "Fresh Finds"
                MixKind.NewForYou -> "New for you"
                MixKind.Throwback -> "Throwback"
                MixKind.OnRepeat -> "On Repeat"
                MixKind.Similar -> "Similar to ${similarArtistOf(id)}"
                null -> id
            }
    }
}
