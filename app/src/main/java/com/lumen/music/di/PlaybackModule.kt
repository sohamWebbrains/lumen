package com.lumen.music.di

import android.content.Context
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.DatabaseProvider
import androidx.media3.datasource.DataSource
import com.lumen.music.R
import com.lumen.music.data.local.db.LumenDatabase
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.data.repository.CatalogRepository
import com.lumen.music.data.repository.GenreCatalog
import com.lumen.music.data.repository.HistoryRepository
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.data.repository.MixRepository
import com.lumen.music.data.source.SourcePreferences
import com.lumen.music.domain.usecase.SimilarMusic
import com.lumen.music.domain.usecase.SimilarMusicUseCase
import com.lumen.music.domain.usecase.TrackMatcher
import com.lumen.music.domain.usecase.TrackRadio
import com.lumen.music.playback.AudioOutputs
import com.lumen.music.playback.CatalogStreamResolver
import com.lumen.music.playback.DownloadCache
import com.lumen.music.playback.LastQueueStore
import com.lumen.music.playback.LibraryBrowseTree
import com.lumen.music.playback.MediaControllerConnector
import com.lumen.music.playback.PlaybackCache
import com.lumen.music.playback.PlaybackDataSources
import com.lumen.music.playback.PlaybackEvents
import com.lumen.music.playback.PlayerController
import com.lumen.music.playback.PlayerFactory
import com.lumen.music.playback.SharedPrefsLastQueueStore
import com.lumen.music.playback.SleepTimer
import com.lumen.music.playback.SmartReplaceResolver
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import java.io.File
import java.time.Clock
import javax.inject.Singleton

@OptIn(UnstableApi::class)
@Module
@InstallIn(SingletonComponent::class)
object PlaybackModule {
    @Provides
    @Singleton
    fun providePlaybackCache(
        @ApplicationContext context: Context,
        preferences: UserPreferencesRepository,
        database: DatabaseProvider,
    ): PlaybackCache =
        PlaybackCache(File(context.cacheDir, PlaybackCache.DIRECTORY), database) { runBlocking { preferences.current().cacheLimitMb } }

    @Provides
    @Singleton
    fun provideSmartReplace(
        database: LumenDatabase,
        catalog: CatalogRepository,
        matcher: TrackMatcher,
        sourcePreferences: SourcePreferences,
        events: PlaybackEvents,
        clock: Clock,
    ): SmartReplaceResolver =
        SmartReplaceResolver(
            aliases = database.trackAliasDao(),
            catalog = catalog,
            matcher = matcher,
            enabled = { sourcePreferences.preferences.value.smartReplaceEnabled },
            events = events,
            clock = clock,
        )

    @Provides
    @Singleton
    fun provideStreamResolver(
        catalog: CatalogRepository,
        preferences: UserPreferencesRepository,
        clock: Clock,
        smartReplace: SmartReplaceResolver,
    ): CatalogStreamResolver = CatalogStreamResolver(catalog, preferences, clock, smartReplace = smartReplace)

    @Provides
    @Singleton
    fun provideMediaDataSourceFactory(
        cache: PlaybackCache,
        downloads: DownloadCache,
        @BaseHttpClient base: OkHttpClient,
        resolver: CatalogStreamResolver,
        preferences: UserPreferencesRepository,
    ): DataSource.Factory =
        PlaybackDataSources.offlineFirst(
            downloads = downloads,
            streaming =
                PlaybackDataSources.chain(
                    cache = cache.cache,
                    callFactory = base.newBuilder().cache(null).build(),
                    userAgent = NetworkModule.userAgent,
                    resolver = resolver,
                ),
            quality = { runBlocking { preferences.current().streamQuality } },
        )

    @Provides
    @Singleton
    fun providePlayerFactory(
        @ApplicationContext context: Context,
        dataSourceFactory: DataSource.Factory,
    ): PlayerFactory = PlayerFactory(context, dataSourceFactory)

    @Provides
    @Singleton
    fun provideSimilarMusic(
        radio: TrackRadio,
        catalog: CatalogRepository,
    ): SimilarMusic =
        SimilarMusicUseCase(
            radio = radio::from,
            artistTracks = { catalog.artistTracks(it.artist.key).items },
            genreTracks = { seed ->
                GenreCatalog
                    .matchGenre(seed.genre)
                    ?.let { catalog.trendingByGenre(it).items.shuffled() }
                    .orEmpty()
            },
            isEnabled = { catalog.isEnabled(it.source) },
            withoutHidden = catalog::withoutHidden,
        )

    @Provides
    @Singleton
    fun provideLastQueueStore(
        @ApplicationContext context: Context,
    ): LastQueueStore = SharedPrefsLastQueueStore(context)

    @Provides
    @Singleton
    fun provideBrowseTree(
        history: HistoryRepository,
        library: LibraryRepository,
        mixes: MixRepository,
        database: LumenDatabase,
    ): LibraryBrowseTree = LibraryBrowseTree(history, library, mixes, database.trackDao())

    @Provides
    @Singleton
    fun providePlayerController(
        @ApplicationContext context: Context,
        events: PlaybackEvents,
    ): PlayerController =
        PlayerController(
            connector = MediaControllerConnector(context),
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
            playbackEvents = events,
        )

    @Provides
    @Singleton
    fun provideSleepTimer(): SleepTimer =
        SleepTimer(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
            now = SystemClock::elapsedRealtime,
        )

    @Provides
    @Singleton
    fun provideAudioOutputs(
        @ApplicationContext context: Context,
    ): AudioOutputs = AudioOutputs(context, context.getString(R.string.output_this_phone))
}
