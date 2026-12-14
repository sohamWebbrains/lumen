package com.lumen.music.di

import android.content.Context
import com.lumen.music.data.network.ConnectivityObserver
import com.lumen.music.data.releases.NewReleasesWorker
import com.lumen.music.data.source.MusicSourceRegistry
import com.lumen.music.data.source.SourceGuard
import com.lumen.music.data.source.SourceHealth
import com.lumen.music.data.source.SourcePreferences
import com.lumen.music.data.source.audius.AudiusHostProvider
import com.lumen.music.feature.shell.StartupTask
import com.lumen.music.playback.LastQueueRestorer
import com.lumen.music.playback.LastQueueStore
import com.lumen.music.playback.LibraryBrowseTree
import com.lumen.music.playback.PlayerController
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import kotlinx.coroutines.CoroutineScope
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object StartupModule {
    @Provides
    @Singleton
    fun provideLastQueueRestorer(
        store: LastQueueStore,
        controller: PlayerController,
        browseTree: LibraryBrowseTree,
    ): LastQueueRestorer = LastQueueRestorer(store, controller) { keys -> browseTree.tracks(keys) }

    @Provides
    @IntoSet
    fun provideAudiusWarmUp(
        hostProvider: AudiusHostProvider,
        registry: MusicSourceRegistry,
        connectivity: ConnectivityObserver,
    ): StartupTask =
        StartupTask {
            if (!registry.fixtureActive && connectivity.isOnline.value) hostProvider.currentHost()
        }

    @Provides
    @Singleton
    fun provideSourceGuard(
        health: SourceHealth,
        preferences: SourcePreferences,
        @ApplicationScope scope: CoroutineScope,
    ): SourceGuard = SourceGuard(health, preferences, scope)

    @Provides
    @IntoSet
    fun provideSourceGuardStart(guard: SourceGuard): StartupTask = StartupTask { guard.start() }

    @Provides
    @IntoSet
    fun provideQueueRestore(restorer: LastQueueRestorer): StartupTask = StartupTask { restorer.restore() }

    @Provides
    @IntoSet
    fun provideNewReleasesSchedule(
        @ApplicationContext context: Context,
    ): StartupTask = StartupTask { NewReleasesWorker.schedule(context) }
}
