package com.lumen.music.data.local.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.lumen.music.core.designsystem.theme.ThemeMode
import com.lumen.music.domain.audio.EqMath
import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.domain.model.SourceId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

class UserPreferencesRepository(
    private val dataStore: DataStore<Preferences>,
) {
    val preferences: Flow<UserPreferences> =
        dataStore.data
            .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
            .map(::read)
            .distinctUntilChanged()

    suspend fun current(): UserPreferences = preferences.first()

    suspend fun update(transform: (UserPreferences) -> UserPreferences): UserPreferences =
        read(dataStore.edit { prefs -> write(prefs, transform(read(prefs))) })

    suspend fun completeOnboarding(
        genres: Set<String>,
        artistKeys: Set<String>,
    ) = update { it.copy(onboardingDone = true, selectedGenres = genres, selectedArtistKeys = artistKeys) }

    private fun read(prefs: Preferences): UserPreferences {
        val defaults = UserPreferences()
        return UserPreferences(
            onboardingDone = prefs.or(Keys.ONBOARDING_DONE, defaults.onboardingDone),
            selectedGenres = prefs.or(Keys.SELECTED_GENRES, defaults.selectedGenres),
            selectedArtistKeys = prefs.or(Keys.SELECTED_ARTISTS, defaults.selectedArtistKeys),
            profileName = prefs.or(Keys.PROFILE_NAME, defaults.profileName),
            profileAvatarUri = prefs[Keys.PROFILE_AVATAR],
            themeMode = enumOr(prefs[Keys.THEME_MODE], defaults.themeMode),
            glassIntensity = prefs.or(Keys.GLASS_INTENSITY, defaults.glassIntensity).coerceIn(0f, 1f),
            dynamicColor = prefs.or(Keys.DYNAMIC_COLOR, defaults.dynamicColor),
            reduceMotion = prefs.or(Keys.REDUCE_MOTION, defaults.reduceMotion),
            crossfadeEnabled = prefs.or(Keys.CROSSFADE_ENABLED, defaults.crossfadeEnabled),
            crossfadeSeconds =
                prefs
                    .or(Keys.CROSSFADE_SECONDS, defaults.crossfadeSeconds)
                    .coerceIn(UserPreferences.MIN_CROSSFADE_SECONDS, UserPreferences.MAX_CROSSFADE_SECONDS),
            gapless = prefs.or(Keys.GAPLESS, defaults.gapless),
            normalizeVolume = prefs.or(Keys.NORMALIZE_VOLUME, defaults.normalizeVolume),
            autoplaySimilar = prefs.or(Keys.AUTOPLAY_SIMILAR, defaults.autoplaySimilar),
            showLyrics = prefs.or(Keys.SHOW_LYRICS, defaults.showLyrics),
            monoAudio = prefs.or(Keys.MONO_AUDIO, defaults.monoAudio),
            streamQuality = enumOr(prefs[Keys.STREAM_QUALITY], defaults.streamQuality),
            downloadQuality = enumOr(prefs[Keys.DOWNLOAD_QUALITY], defaults.downloadQuality),
            downloadWifiOnly = prefs.or(Keys.DOWNLOAD_WIFI_ONLY, defaults.downloadWifiOnly),
            cacheLimitMb = prefs.or(Keys.CACHE_LIMIT_MB, defaults.cacheLimitMb),
            eqEnabled = prefs.or(Keys.EQ_ENABLED, defaults.eqEnabled),
            eqPreset = enumOr(prefs[Keys.EQ_PRESET], defaults.eqPreset),
            eqBands = decodeBands(prefs[Keys.EQ_BANDS]) ?: defaults.eqBands,
            bassDb = prefs.or(Keys.BASS_DB, defaults.bassDb),
            trebleDb = prefs.or(Keys.TREBLE_DB, defaults.trebleDb),
            notifyNewReleases = prefs.or(Keys.NOTIFY_NEW_RELEASES, defaults.notifyNewReleases),
            librarySort = enumOr(prefs[Keys.LIBRARY_SORT], defaults.librarySort),
            libraryGrid = prefs.or(Keys.LIBRARY_GRID, defaults.libraryGrid),
            enabledSources = prefs[Keys.ENABLED_SOURCES]?.mapNotNull(SourceId::fromName)?.toSet() ?: defaults.enabledSources,
            sourcePriority = decodeSources(prefs[Keys.SOURCE_PRIORITY]) ?: defaults.sourcePriority,
            defaultSearchSource = SourceId.fromName(prefs[Keys.DEFAULT_SEARCH_SOURCE]),
            saavnLanguages = prefs.or(Keys.SAAVN_LANGUAGES, defaults.saavnLanguages),
            ytMusicCountry = prefs.or(Keys.YT_COUNTRY, defaults.ytMusicCountry),
            ytVisitorData = prefs[Keys.YT_VISITOR_DATA],
            includeMusicVideos = prefs.or(Keys.INCLUDE_MUSIC_VIDEOS, defaults.includeMusicVideos),
            scrobblingEnabled = prefs.or(Keys.SCROBBLING_ENABLED, defaults.scrobblingEnabled),
            smartReplaceEnabled = prefs.or(Keys.SMART_REPLACE_ENABLED, defaults.smartReplaceEnabled),
        )
    }

    private fun write(
        prefs: MutablePreferences,
        value: UserPreferences,
    ) {
        prefs[Keys.ONBOARDING_DONE] = value.onboardingDone
        prefs[Keys.SELECTED_GENRES] = value.selectedGenres
        prefs[Keys.SELECTED_ARTISTS] = value.selectedArtistKeys
        prefs[Keys.PROFILE_NAME] = value.profileName
        val avatar = value.profileAvatarUri
        if (avatar == null) prefs.remove(Keys.PROFILE_AVATAR) else prefs[Keys.PROFILE_AVATAR] = avatar
        prefs[Keys.THEME_MODE] = value.themeMode.name
        prefs[Keys.GLASS_INTENSITY] = value.glassIntensity.coerceIn(0f, 1f)
        prefs[Keys.DYNAMIC_COLOR] = value.dynamicColor
        prefs[Keys.REDUCE_MOTION] = value.reduceMotion
        prefs[Keys.CROSSFADE_ENABLED] = value.crossfadeEnabled
        prefs[Keys.CROSSFADE_SECONDS] =
            value.crossfadeSeconds.coerceIn(UserPreferences.MIN_CROSSFADE_SECONDS, UserPreferences.MAX_CROSSFADE_SECONDS)
        prefs[Keys.GAPLESS] = value.gapless
        prefs[Keys.NORMALIZE_VOLUME] = value.normalizeVolume
        prefs[Keys.AUTOPLAY_SIMILAR] = value.autoplaySimilar
        prefs[Keys.SHOW_LYRICS] = value.showLyrics
        prefs[Keys.MONO_AUDIO] = value.monoAudio
        prefs[Keys.STREAM_QUALITY] = value.streamQuality.name
        prefs[Keys.DOWNLOAD_QUALITY] = value.downloadQuality.name
        prefs[Keys.DOWNLOAD_WIFI_ONLY] = value.downloadWifiOnly
        prefs[Keys.CACHE_LIMIT_MB] = value.cacheLimitMb
        prefs[Keys.EQ_ENABLED] = value.eqEnabled
        prefs[Keys.EQ_PRESET] = value.eqPreset.name
        prefs[Keys.EQ_BANDS] = value.eqBands.joinToString(BAND_SEPARATOR)
        prefs[Keys.BASS_DB] = value.bassDb
        prefs[Keys.TREBLE_DB] = value.trebleDb
        prefs[Keys.NOTIFY_NEW_RELEASES] = value.notifyNewReleases
        prefs[Keys.LIBRARY_SORT] = value.librarySort.name
        prefs[Keys.LIBRARY_GRID] = value.libraryGrid
        prefs[Keys.ENABLED_SOURCES] = value.enabledSources.map { it.name }.toSet()
        prefs[Keys.SOURCE_PRIORITY] = value.sourcePriority.joinToString(SOURCE_SEPARATOR) { it.name }
        val searchSource = value.defaultSearchSource
        if (searchSource == null) prefs.remove(Keys.DEFAULT_SEARCH_SOURCE) else prefs[Keys.DEFAULT_SEARCH_SOURCE] = searchSource.name
        prefs[Keys.SAAVN_LANGUAGES] = value.saavnLanguages
        prefs[Keys.YT_COUNTRY] = value.ytMusicCountry
        val visitor = value.ytVisitorData
        if (visitor.isNullOrBlank()) prefs.remove(Keys.YT_VISITOR_DATA) else prefs[Keys.YT_VISITOR_DATA] = visitor
        prefs[Keys.INCLUDE_MUSIC_VIDEOS] = value.includeMusicVideos
        prefs[Keys.SCROBBLING_ENABLED] = value.scrobblingEnabled
        prefs[Keys.SMART_REPLACE_ENABLED] = value.smartReplaceEnabled
    }

    private fun decodeSources(raw: String?): List<SourceId>? {
        if (raw.isNullOrBlank()) return null
        return raw.split(SOURCE_SEPARATOR).mapNotNull(SourceId::fromName).takeIf { it.isNotEmpty() }
    }

    private fun <T> Preferences.or(
        key: Preferences.Key<T>,
        fallback: T,
    ): T = this[key] ?: fallback

    private fun decodeBands(raw: String?): List<Float>? {
        if (raw.isNullOrBlank()) return null
        val bands = raw.split(BAND_SEPARATOR).mapNotNull { it.toFloatOrNull() }
        return bands.takeIf { it.size == EqMath.BandFrequencies.size }
    }

    private inline fun <reified T : Enum<T>> enumOr(
        raw: String?,
        fallback: T,
    ): T = enumValues<T>().firstOrNull { it.name == raw } ?: fallback

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboardingDone")
        val SELECTED_GENRES = stringSetPreferencesKey("selectedGenres")
        val SELECTED_ARTISTS = stringSetPreferencesKey("selectedArtistKeys")
        val PROFILE_NAME = stringPreferencesKey("profileName")
        val PROFILE_AVATAR = stringPreferencesKey("profileAvatarUri")
        val THEME_MODE = stringPreferencesKey("themeMode")
        val GLASS_INTENSITY = floatPreferencesKey("glassIntensity")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamicColor")
        val REDUCE_MOTION = booleanPreferencesKey("reduceMotion")
        val CROSSFADE_ENABLED = booleanPreferencesKey("crossfadeEnabled")
        val CROSSFADE_SECONDS = intPreferencesKey("crossfadeSeconds")
        val GAPLESS = booleanPreferencesKey("gapless")
        val NORMALIZE_VOLUME = booleanPreferencesKey("normalizeVolume")
        val AUTOPLAY_SIMILAR = booleanPreferencesKey("autoplaySimilar")
        val SHOW_LYRICS = booleanPreferencesKey("showLyrics")
        val MONO_AUDIO = booleanPreferencesKey("monoAudio")
        val STREAM_QUALITY = stringPreferencesKey("streamQuality")
        val DOWNLOAD_QUALITY = stringPreferencesKey("downloadQuality")
        val DOWNLOAD_WIFI_ONLY = booleanPreferencesKey("downloadWifiOnly")
        val CACHE_LIMIT_MB = intPreferencesKey("cacheLimitMb")
        val EQ_ENABLED = booleanPreferencesKey("eqEnabled")
        val EQ_PRESET = stringPreferencesKey("eqPreset")
        val EQ_BANDS = stringPreferencesKey("eqBands")
        val BASS_DB = floatPreferencesKey("bassDb")
        val TREBLE_DB = floatPreferencesKey("trebleDb")
        val NOTIFY_NEW_RELEASES = booleanPreferencesKey("notifyNewReleases")
        val LIBRARY_SORT = stringPreferencesKey("librarySort")
        val LIBRARY_GRID = booleanPreferencesKey("libraryGrid")
        val ENABLED_SOURCES = stringSetPreferencesKey("enabledSources")
        val SOURCE_PRIORITY = stringPreferencesKey("sourcePriority")
        val DEFAULT_SEARCH_SOURCE = stringPreferencesKey("defaultSearchSource")
        val SAAVN_LANGUAGES = stringSetPreferencesKey("saavnLanguages")
        val YT_COUNTRY = stringPreferencesKey("ytMusicCountry")
        val YT_VISITOR_DATA = stringPreferencesKey("ytVisitorData")
        val INCLUDE_MUSIC_VIDEOS = booleanPreferencesKey("includeMusicVideos")
        val SCROBBLING_ENABLED = booleanPreferencesKey("scrobblingEnabled")
        val SMART_REPLACE_ENABLED = booleanPreferencesKey("smartReplaceEnabled")
    }

    private companion object {
        const val BAND_SEPARATOR = ","
        const val SOURCE_SEPARATOR = ","
    }
}
