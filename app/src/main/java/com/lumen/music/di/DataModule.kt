package com.lumen.music.di

import android.content.Context
import androidx.room.Room
import com.lumen.music.BuildConfig
import com.lumen.music.data.local.CoverFiles
import com.lumen.music.data.local.DeveloperSettings
import com.lumen.music.data.local.PlaylistCoverStore
import com.lumen.music.data.local.db.LumenDatabase
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.data.network.ConnectivityObserver
import com.lumen.music.data.releases.NewReleasesChecker
import com.lumen.music.data.repository.ArtistAvatars
import com.lumen.music.data.repository.CatalogRepository
import com.lumen.music.data.repository.ChartsRepository
import com.lumen.music.data.repository.FileHomeSnapshotStore
import com.lumen.music.data.repository.HistoryRepository
import com.lumen.music.data.repository.HomeSnapshotStore
import com.lumen.music.data.repository.LibraryItemsRepository
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.data.repository.LyricsRepository
import com.lumen.music.data.repository.MixRepository
import com.lumen.music.data.repository.PlayStatsRepository
import com.lumen.music.data.repository.SavedCollectionRepository
import com.lumen.music.data.repository.SearchRepository
import com.lumen.music.data.repository.UpdatesRepository
import com.lumen.music.data.source.MusicSource
import com.lumen.music.data.source.MusicSourceRegistry
import com.lumen.music.data.source.SourceHealth
import com.lumen.music.data.source.SourcePreferences
import com.lumen.music.data.source.audius.AudiusApi
import com.lumen.music.data.source.audius.AudiusHostProvider
import com.lumen.music.data.source.audius.AudiusMusicSource
import com.lumen.music.data.source.jamendo.JamendoApi
import com.lumen.music.data.source.jamendo.JamendoMusicSource
import com.lumen.music.data.source.lrclib.LrclibLyricsProvider
import com.lumen.music.data.source.saavn.SaavnApi
import com.lumen.music.data.source.saavn.SaavnMusicSource
import com.lumen.music.data.source.youtube.YouTubeExtractor
import com.lumen.music.data.source.youtube.YouTubeStreamResolver
import com.lumen.music.data.source.ytmusic.InnerTubeClient
import com.lumen.music.data.source.ytmusic.YtMusicMusicSource
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.usecase.TrackMatcher
import dagger.BindsOptionalOf
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import java.io.File
import java.time.Clock
import java.util.Optional
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
interface OptionalSourceModule {
    @BindsOptionalOf
    @FixtureSource
    fun optionalFixtureSource(): MusicSource
}

@Module
@InstallIn(SingletonComponent::class)
@Suppress("TooManyFunctions")
object DataModule {
    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
    ): LumenDatabase = Room.databaseBuilder(context, LumenDatabase::class.java, LumenDatabase.NAME).build()

    @Provides
    @Singleton
    fun provideAudiusSource(
        api: AudiusApi,
        hostProvider: AudiusHostProvider,
        clock: Clock,
    ): AudiusMusicSource = AudiusMusicSource(api, hostProvider, BuildConfig.AUDIUS_APP_NAME, clock)

    @Provides
    @Singleton
    fun provideJamendoSource(
        api: JamendoApi,
        clock: Clock,
    ): JamendoMusicSource = JamendoMusicSource(api, clock)

    @Provides
    @Singleton
    fun provideSourcePreferences(
        preferences: UserPreferencesRepository,
        @ApplicationScope scope: CoroutineScope,
    ): SourcePreferences = SourcePreferences(preferences, scope, runBlocking { preferences.current() })

    @Provides
    @Singleton
    fun provideHomeSnapshots(
        @ApplicationContext context: Context,
        clock: Clock,
    ): HomeSnapshotStore = FileHomeSnapshotStore(File(context.cacheDir, FileHomeSnapshotStore.FILE_NAME), clock)

    @Provides
    @Singleton
    fun provideSourceHealth(clock: Clock): SourceHealth = SourceHealth(clock)

    @Provides
    @Singleton
    fun provideSaavnSource(api: SaavnApi): SaavnMusicSource = SaavnMusicSource(api)

    @Provides
    @Singleton
    fun provideYouTubeStreamResolver(extractor: YouTubeExtractor): YouTubeStreamResolver = YouTubeStreamResolver(extractor)

    @Provides
    @Singleton
    fun provideYtMusicSource(
        client: InnerTubeClient,
        streams: YouTubeStreamResolver,
        sourcePreferences: SourcePreferences,
    ): YtMusicMusicSource =
        YtMusicMusicSource(
            client = client,
            streams = streams,
            includeMusicVideos = { sourcePreferences.includeMusicVideos },
            country = { sourcePreferences.ytCountry() },
        )

    @Provides
    @Singleton
    fun provideRegistry(
        audius: AudiusMusicSource,
        jamendo: JamendoMusicSource,
        saavn: SaavnMusicSource,
        ytMusic: YtMusicMusicSource,
        @FixtureSource fixture: Optional<MusicSource>,
        developerSettings: DeveloperSettings,
        sourcePreferences: SourcePreferences,
    ): MusicSourceRegistry =
        MusicSourceRegistry(
            remoteSources = listOf(audius, jamendo, saavn, ytMusic),
            fixtureSource = fixture.orElse(null)?.takeIf { BuildConfig.FIXTURE_MODE_AVAILABLE },
            fixtureMode = developerSettings.fixtureMode,
            config = sourcePreferences.config,
        )

    @Provides
    @Singleton
    fun provideCatalogRepository(
        registry: MusicSourceRegistry,
        database: LumenDatabase,
        connectivity: ConnectivityObserver,
        clock: Clock,
        health: SourceHealth,
    ): CatalogRepository = CatalogRepository(registry, database.trackDao(), database.hiddenTrackDao(), connectivity, clock, health)

    @Provides
    @Singleton
    fun provideChartsRepository(
        catalog: CatalogRepository,
        database: LumenDatabase,
        clock: Clock,
        sourcePreferences: SourcePreferences,
    ): ChartsRepository = ChartsRepository(catalog, database.chartCacheDao(), clock) { sourcePreferences.ytCountry() }

    @Provides
    @Singleton
    fun provideTrackMatcher(
        catalog: CatalogRepository,
        sourcePreferences: SourcePreferences,
    ): TrackMatcher =
        TrackMatcher(
            search = catalog::searchTracks,
            sources = { sourcePreferences.config.value.order(SourceId.Remote) { it } },
        )

    @Provides
    @Singleton
    fun provideSearchRepository(
        registry: MusicSourceRegistry,
        database: LumenDatabase,
        connectivity: ConnectivityObserver,
        clock: Clock,
        sourcePreferences: SourcePreferences,
    ): SearchRepository =
        SearchRepository(registry, database.searchHistoryDao(), connectivity, clock) { sourcePreferences.defaultSearchSource }

    @Provides
    @Singleton
    fun provideLibraryRepository(
        database: LumenDatabase,
        clock: Clock,
    ): LibraryRepository =
        LibraryRepository(
            trackDao = database.trackDao(),
            likeDao = database.likeDao(),
            playlistDao = database.playlistDao(),
            followDao = database.followDao(),
            hiddenTrackDao = database.hiddenTrackDao(),
            clock = clock,
        )

    @Provides
    @Singleton
    fun provideHistoryRepository(
        database: LumenDatabase,
        clock: Clock,
    ): HistoryRepository = HistoryRepository(database.trackDao(), database.playEventDao(), clock)

    @Provides
    @Singleton
    fun provideLyricsRepository(
        registry: MusicSourceRegistry,
        lrclib: LrclibLyricsProvider,
        connectivity: ConnectivityObserver,
        database: LumenDatabase,
    ): LyricsRepository = LyricsRepository(registry, lrclib, connectivity, database.lyricsOverrideDao())

    @Provides
    @Singleton
    fun provideMixRepository(
        database: LumenDatabase,
        clock: Clock,
    ): MixRepository = MixRepository(database.mixCacheDao(), database.trackDao(), clock)

    @Provides
    @Singleton
    fun provideSavedCollectionRepository(
        database: LumenDatabase,
        clock: Clock,
    ): SavedCollectionRepository = SavedCollectionRepository(database.savedCollectionDao(), clock)

    @Provides
    @Singleton
    fun provideCoverFiles(
        @ApplicationContext context: Context,
    ): CoverFiles = PlaylistCoverStore(context, Dispatchers.IO)

    @Provides
    @Singleton
    fun provideLibraryItemsRepository(
        database: LumenDatabase,
        covers: CoverFiles,
    ): LibraryItemsRepository = LibraryItemsRepository(database.libraryDao(), covers)

    @Provides
    fun provideNotificationDao(database: LumenDatabase) = database.notificationDao()

    @Provides
    @Singleton
    fun providePlayStatsRepository(database: LumenDatabase): PlayStatsRepository =
        PlayStatsRepository(database.trackDao(), database.playEventDao())

    @Provides
    @Singleton
    fun provideUpdatesRepository(database: LumenDatabase): UpdatesRepository = UpdatesRepository(database.notificationDao())

    @Provides
    @Singleton
    fun provideNewReleasesChecker(
        database: LumenDatabase,
        catalog: CatalogRepository,
        connectivity: ConnectivityObserver,
        clock: Clock,
    ): NewReleasesChecker =
        NewReleasesChecker(
            follows = database.followDao(),
            saved = database.savedCollectionDao(),
            releases = database.releaseDao(),
            catalog = catalog,
            connectivity = connectivity,
            clock = clock,
        )

    @Provides
    @Singleton
    fun provideArtistAvatars(
        catalog: CatalogRepository,
        connectivity: ConnectivityObserver,
    ): ArtistAvatars = ArtistAvatars(catalog, connectivity)

    @Provides
    fun provideScrobbleDao(database: LumenDatabase) = database.scrobbleDao()

    @Provides
    fun provideTrackAliasDao(database: LumenDatabase) = database.trackAliasDao()

    @Provides
    fun provideLyricsOverrideDao(database: LumenDatabase) = database.lyricsOverrideDao()

    @Provides
    fun provideChartCacheDao(database: LumenDatabase) = database.chartCacheDao()

    @Provides
    fun provideImportJobDao(database: LumenDatabase) = database.importJobDao()
}
