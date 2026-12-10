package com.lumen.music.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class ArtPalette(
    val deep: Color,
    val mid: Color,
    val light: Color,
)

object GenrePalette {
    private val Violet = ArtPalette(Color(0xFF1E0B3A), Color(0xFF7B3FC4), Color(0xFFE2B8FF))
    private val Ember = ArtPalette(Color(0xFF2A0C05), Color(0xFFD9622B), Color(0xFFFFD2A1))
    private val Ocean = ArtPalette(Color(0xFF050F33), Color(0xFF2357D9), Color(0xFF8FE3FF))
    private val Moss = ArtPalette(Color(0xFF0D1A06), Color(0xFF6E9A2A), Color(0xFFF1E08A))
    private val Glacier = ArtPalette(Color(0xFF03181F), Color(0xFF2AA3B8), Color(0xFFC8FBFF))
    private val Fuchsia = ArtPalette(Color(0xFF26051C), Color(0xFFC2307A), Color(0xFFFFB3D9))
    private val Amber = ArtPalette(Color(0xFF261103), Color(0xFFE08A1E), Color(0xFFFFE0A3))
    private val Indigo = ArtPalette(Color(0xFF0B0A33), Color(0xFF4F45E0), Color(0xFFB8C8FF))
    private val Rose = ArtPalette(Color(0xFF2A0812), Color(0xFFD9506E), Color(0xFFFFC2CF))
    private val Teal = ArtPalette(Color(0xFF041A1A), Color(0xFF1E9C8A), Color(0xFFB5FFE9))
    private val Lavender = ArtPalette(Color(0xFF17112E), Color(0xFF8E7CE6), Color(0xFFE6E0FF))
    private val Plum = ArtPalette(Color(0xFF1C0826), Color(0xFF9B3FB0), Color(0xFFF2C2FF))

    private val ByGenre =
        mapOf(
            "ambient" to Violet,
            "lofi" to Plum,
            "indie" to Ember,
            "acoustic" to Amber,
            "electronic" to Ocean,
            "house" to Indigo,
            "jazz" to Moss,
            "world" to Moss,
            "hiphop" to Fuchsia,
            "rnb" to Rose,
            "cinematic" to Teal,
            "chill" to Lavender,
        )

    val FreshFinds: ArtPalette = Glacier
    val NewForYou: ArtPalette = Fuchsia
    val Throwback: ArtPalette = Amber
    val OnRepeat: ArtPalette = Indigo
    val Default: ArtPalette = Violet

    fun forGenre(id: String?): ArtPalette = ByGenre[id] ?: Default

    private val All: List<ArtPalette> = listOf(Violet, Ember, Ocean, Moss, Glacier, Fuchsia, Amber, Indigo, Rose, Teal, Lavender, Plum)

    fun forSeed(seed: String): ArtPalette = All[Math.floorMod(seed.hashCode(), All.size)]

    fun forTrackGenre(genre: String?): ArtPalette? {
        val needle = genre?.lowercase()?.filter { it.isLetter() }?.takeIf { it.isNotEmpty() } ?: return null
        val match = TrackGenreAliases.entries.firstOrNull { (alias, _) -> needle.startsWith(alias) }?.value ?: return null
        return ByGenre[match]
    }

    private val TrackGenreAliases: Map<String, String> =
        mapOf(
            "lofi" to "lofi",
            "ambient" to "ambient",
            "electronic" to "electronic",
            "electro" to "electronic",
            "house" to "house",
            "indie" to "indie",
            "acoustic" to "acoustic",
            "jazz" to "jazz",
            "world" to "world",
            "hiphop" to "hiphop",
            "rnb" to "rnb",
            "soundtrack" to "cinematic",
            "cinematic" to "cinematic",
            "chill" to "chill",
            "lounge" to "chill",
        )
}
