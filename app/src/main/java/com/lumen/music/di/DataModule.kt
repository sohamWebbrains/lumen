package com.lumen.music.di

import android.content.Context
import androidx.room.Room
import com.lumen.music.BuildConfig
import com.lumen.music.data.local.CoverFiles
import com.lumen.music.data.local.DeveloperSettings
import com.lumen.music.data.local.PlaylistCoverStore
import com.lumen.music.data.local.db.LumenDatabase
import com.lumen.music.data.network.ConnectivityObserver
import com.lumen.music.data.repository.CatalogRepository
import com.lumen.music.data.repository.HistoryRepository
import com.lumen.music.data.repository.LibraryItemsRepository
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.data.repository.LyricsRepository
import com.lumen.music.data.repository.MixRepository
import com.lumen.music.data.repository.SavedCollectionRepository
import com.lumen.music.data.repository.SearchRepository
import com.lumen.music.data.source.MusicSource
import com.lumen.music.data.source.MusicSourceRegistry
import com.lumen.music.data.source.audius.AudiusApi
import com.lumen.music.data.source.audius.AudiusHostProvider
import com.lumen.music.data.source.audius.AudiusMusicSource
import com.lumen.music.data.source.jamendo.JamendoApi
import com.lumen.music.data.source.jamendo.JamendoMusicSource
import com.lumen.music.data.source.lrclib.LrclibLyricsProvider
import dagger.BindsOptionalOf
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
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
    fun provideRegistry(
        audius: AudiusMusicSource,
        jamendo: JamendoMusicSource,
        @FixtureSource fixture: Optional<MusicSource>,
        developerSettings: DeveloperSettings,
    ): MusicSourceRegistry =
        MusicSourceRegistry(
            remoteSources = listOf(audius, jamendo),
            fixtureSource = fixture.orElse(null)?.takeIf { BuildConfig.FIXTURE_MODE_AVAILABLE },
            fixtureMode = developerSettings.fixtureMode,
        )

    @Provides
    @Singleton
    fun provideCatalogRepository(
        registry: MusicSourceRegistry,
        database: LumenDatabase,
        connectivity: ConnectivityObserver,
        clock: Clock,
    ): CatalogRepository = CatalogRepository(registry, database.trackDao(), database.hiddenTrackDao(), connectivity, clock)

    @Provides
    @Singleton
    fun provideSearchRepository(
        registry: MusicSourceRegistry,
        database: LumenDatabase,
        connectivity: ConnectivityObserver,
        clock: Clock,
    ): SearchRepository = SearchRepository(registry, database.searchHistoryDao(), connectivity, clock)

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
    ): LyricsRepository = LyricsRepository(registry, lrclib, connectivity)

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
    fun provideDownloadMetaDao(database: LumenDatabase) = database.downloadMetaDao()
}
