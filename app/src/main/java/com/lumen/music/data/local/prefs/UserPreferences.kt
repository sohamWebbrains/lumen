package com.lumen.music.data.local.prefs

import com.lumen.music.core.designsystem.theme.ThemeMode
import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.domain.model.LibrarySort

enum class EqPreset {
    Flat,
    BassBoost,
    Vocal,
    Electronic,
    Acoustic,
    Chill,
    Custom,
}

data class UserPreferences(
    val onboardingDone: Boolean = false,
    val selectedGenres: Set<String> = emptySet(),
    val selectedArtistKeys: Set<String> = emptySet(),
    val profileName: String = "",
    val profileAvatarUri: String? = null,
    val themeMode: ThemeMode = ThemeMode.Dark,
    val glassIntensity: Float = DEFAULT_GLASS_INTENSITY,
    val dynamicColor: Boolean = true,
    val reduceMotion: Boolean = false,
    val crossfadeEnabled: Boolean = false,
    val crossfadeSeconds: Int = DEFAULT_CROSSFADE_SECONDS,
    val gapless: Boolean = true,
    val normalizeVolume: Boolean = false,
    val autoplaySimilar: Boolean = true,
    val showLyrics: Boolean = true,
    val monoAudio: Boolean = false,
    val streamQuality: AudioQuality = AudioQuality.High,
    val downloadQuality: AudioQuality = AudioQuality.High,
    val cacheLimitMb: Int = DEFAULT_CACHE_LIMIT_MB,
    val eqEnabled: Boolean = false,
    val eqPreset: EqPreset = EqPreset.Flat,
    val eqBands: List<Float> = FlatBands,
    val bassDb: Float = 0f,
    val trebleDb: Float = 0f,
    val notifyNewReleases: Boolean = true,
    val librarySort: LibrarySort = LibrarySort.Recents,
    val libraryGrid: Boolean = false,
) {
    companion object {
        const val DEFAULT_GLASS_INTENSITY = 0.6f
        const val DEFAULT_CROSSFADE_SECONDS = 6
        const val MIN_CROSSFADE_SECONDS = 1
        const val MAX_CROSSFADE_SECONDS = 12
        const val DEFAULT_CACHE_LIMIT_MB = 1024
        const val EQ_BAND_COUNT = 5
        val FlatBands: List<Float> = List(EQ_BAND_COUNT) { 0f }
    }
}
