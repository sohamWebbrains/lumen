package com.lumen.music.di

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.DatabaseProvider
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.exoplayer.offline.DefaultDownloadIndex
import androidx.media3.exoplayer.offline.DownloadManager
import com.lumen.music.data.local.DeviceStorage
import com.lumen.music.data.local.StorageReader
import com.lumen.music.data.local.db.LumenDatabase
import com.lumen.music.data.local.db.toDomain
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.data.repository.ArtworkPrefetcher
import com.lumen.music.data.repository.CoilArtworkPrefetcher
import com.lumen.music.data.repository.DownloadRepository
import com.lumen.music.data.repository.DownloadSync
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.feature.shell.StartupTask
import com.lumen.music.playback.CatalogStreamResolver
import com.lumen.music.playback.DownloadCache
import com.lumen.music.playback.DownloadEngine
import com.lumen.music.playback.LumenDownloadService
import com.lumen.music.playback.Media3DownloadEngine
import com.lumen.music.playback.PlaybackCache
import com.lumen.music.playback.PlaybackDataSources
import com.lumen.music.playback.TrackDownloaderFactory
import dagger.Lazy
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.File
import java.time.Clock
import java.util.concurrent.Executors
import javax.inject.Singleton

@OptIn(UnstableApi::class)
@Module
@InstallIn(SingletonComponent::class)
@Suppress("TooManyFunctions")
object DownloadModule {
    @Provides
    @Singleton
    fun provideMediaDatabase(
        @ApplicationContext context: Context,
    ): DatabaseProvider = StandaloneDatabaseProvider(context)

    @Provides
    @Singleton
    fun provideDownloadCache(
        @ApplicationContext context: Context,
        database: DatabaseProvider,
    ): DownloadCache = DownloadCache(File(context.filesDir, DownloadCache.DIRECTORY), database)

    @Provides
    @Singleton
    fun provideDownloadManager(
        @ApplicationContext context: Context,
        database: DatabaseProvider,
        cache: DownloadCache,
        @BaseHttpClient base: OkHttpClient,
        resolver: CatalogStreamResolver,
        preferences: UserPreferencesRepository,
    ): DownloadManager {
        val sources = PlaybackDataSources.downloading(cache, base.newBuilder().cache(null).build(), NetworkModule.userAgent, resolver)
        val executor = Executors.newFixedThreadPool(Media3DownloadEngine.MAX_PARALLEL)
        return DownloadManager(context, DefaultDownloadIndex(database), TrackDownloaderFactory(sources, executor)).apply {
            maxParallelDownloads = Media3DownloadEngine.MAX_PARALLEL
            requirements = Media3DownloadEngine.requirementsFor(runBlocking { preferences.current().downloadWifiOnly })
        }
    }

    @Provides
    @Singleton
    fun provideArtworkPrefetcher(
        @ApplicationContext context: Context,
    ): ArtworkPrefetcher = CoilArtworkPrefetcher(context)

    @Provides
    @Singleton
    fun provideDownloadEngine(
        @ApplicationContext context: Context,
        manager: DownloadManager,
        database: LumenDatabase,
        artwork: ArtworkPrefetcher,
        @ApplicationScope appScope: CoroutineScope,
    ): DownloadEngine =
        Media3DownloadEngine(
            manager = manager,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
            startService = { LumenDownloadService.start(context) },
            onCompleted = { key ->
                appScope.launch {
                    database
                        .trackDao()
                        .get(key)
                        ?.toDomain()
                        ?.artwork
                        ?.let { art -> artwork.prefetch(listOfNotNull(art.thumbnail, art.medium, art.best).distinct()) }
                }
            },
        )

    @Provides
    @Singleton
    fun provideDownloadRepository(
        database: LumenDatabase,
        engine: DownloadEngine,
        preferences: UserPreferencesRepository,
        artwork: ArtworkPrefetcher,
        clock: Clock,
    ): DownloadRepository = DownloadRepository(database.downloadDao(), database.trackDao(), engine, preferences, artwork, clock)

    @Provides
    @Singleton
    fun provideDownloadSync(
        downloads: DownloadRepository,
        library: LibraryRepository,
        @ApplicationScope scope: CoroutineScope,
    ): DownloadSync = DownloadSync(downloads, library, scope)

    @Provides
    @Singleton
    fun provideDeviceStorage(
        @ApplicationContext context: Context,
        playback: PlaybackCache,
        downloads: DownloadCache,
    ): StorageReader = DeviceStorage(context, playback, downloads)

    @Provides
    @IntoSet
    fun provideDownloadStart(
        lazyDownloads: Lazy<DownloadRepository>,
        lazySync: Lazy<DownloadSync>,
        lazyEngine: Lazy<DownloadEngine>,
        preferences: UserPreferencesRepository,
        @ApplicationScope scope: CoroutineScope,
    ): StartupTask =
        StartupTask {
            scope.launch {
                val engine = withContext(Dispatchers.Main) { lazyEngine.get() }
                lazyDownloads.get().reconcile()
                lazySync.get().start()
                preferences.preferences
                    .map { it.downloadWifiOnly }
                    .distinctUntilChanged()
                    .collect(engine::setWifiOnly)
            }
        }
}
