package com.lumen.music.di

import android.content.Context
import android.os.SystemClock
import com.lumen.music.BuildConfig
import com.lumen.music.data.account.AccountLinker
import com.lumen.music.data.account.CredentialsStore
import com.lumen.music.data.account.TinkSecretCipher
import com.lumen.music.data.account.lastfm.LastFmClient
import com.lumen.music.data.account.lastfm.ScrobbleFlushWorker
import com.lumen.music.data.account.lastfm.ScrobbleTracker
import com.lumen.music.data.account.spotify.SpotifyClient
import com.lumen.music.data.account.spotify.SpotifyLinks
import com.lumen.music.data.importer.ImportLibrary
import com.lumen.music.data.importer.ImportRepository
import com.lumen.music.data.importer.PlaylistImportWorker
import com.lumen.music.data.importer.PlaylistImporter
import com.lumen.music.data.local.db.LumenDatabase
import com.lumen.music.data.network.RateLimitInterceptor
import com.lumen.music.data.repository.CatalogRepository
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.data.source.SourcePreferences
import com.lumen.music.data.source.lrclib.UserAgentInterceptor
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.usecase.SimilarArtistsProvider
import com.lumen.music.domain.usecase.TrackMatcher
import com.lumen.music.domain.usecase.TrackRadio
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.time.Clock
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AccountHttpClient

@Module
@InstallIn(SingletonComponent::class)
object AccountModule {
    @Provides
    @Singleton
    fun provideCredentialsStore(
        @ApplicationContext context: Context,
    ): CredentialsStore =
        CredentialsStore(
            prefs = context.getSharedPreferences(CredentialsStore.PREFS_NAME, Context.MODE_PRIVATE),
            cipher = TinkSecretCipher(context),
        )

    @Provides
    @Singleton
    @AccountHttpClient
    fun provideAccountClient(
        @BaseHttpClient base: OkHttpClient,
    ): OkHttpClient =
        base
            .newBuilder()
            .cache(null)
            .addInterceptor(UserAgentInterceptor(NetworkModule.userAgent))
            .addInterceptor(RateLimitInterceptor())
            .build()

    @Provides
    @Singleton
    fun provideSpotifyClient(
        @AccountHttpClient client: OkHttpClient,
        credentials: CredentialsStore,
        clock: Clock,
    ): SpotifyClient = SpotifyClient(client, credentials, BuildConfig.SPOTIFY_CLIENT_ID, BuildConfig.SPOTIFY_CLIENT_SECRET, clock)

    @Provides
    @Singleton
    fun provideLastFmClient(
        @AccountHttpClient client: OkHttpClient,
        credentials: CredentialsStore,
    ): LastFmClient = LastFmClient(client, credentials, BuildConfig.LASTFM_API_KEY, BuildConfig.LASTFM_SHARED_SECRET)

    @Provides
    @Singleton
    fun provideAccountLinker(
        spotify: SpotifyClient,
        lastFm: LastFmClient,
        credentials: CredentialsStore,
        @ApplicationScope scope: CoroutineScope,
    ): AccountLinker = AccountLinker(spotify, lastFm, credentials, scope)

    @Provides
    @Singleton
    fun provideImportLibrary(library: LibraryRepository): ImportLibrary =
        object : ImportLibrary {
            override suspend fun createPlaylist(
                title: String,
                description: String?,
            ): String = library.createPlaylist(title, description)

            override suspend fun add(
                playlistId: String,
                tracks: List<Track>,
            ) {
                library.addToPlaylist(playlistId, tracks)
            }
        }

    @Provides
    @Singleton
    fun providePlaylistImporter(
        database: LumenDatabase,
        importLibrary: ImportLibrary,
        spotify: SpotifyClient,
        catalog: CatalogRepository,
        matcher: TrackMatcher,
        clock: Clock,
    ): PlaylistImporter =
        PlaylistImporter(
            jobs = database.importJobDao(),
            library = importLibrary,
            external = { url -> SpotifyLinks.parse(url)?.let { spotify.playlist(it) } },
            native = catalog::importPlaylist,
            canImportNative = catalog::canImport,
            match = { target -> matcher.match(target) },
            clock = clock,
        )

    @Provides
    @Singleton
    fun provideImportRepository(
        @ApplicationContext context: Context,
        importer: PlaylistImporter,
        database: LumenDatabase,
        spotify: SpotifyClient,
        credentials: CredentialsStore,
    ): ImportRepository =
        ImportRepository(
            importer = importer,
            jobs = database.importJobDao(),
            spotify = spotify,
            spotifyConnected = { credentials.status.value.spotifyConnected },
            spotifyAppAccess = BuildConfig.SPOTIFY_CLIENT_SECRET.isNotBlank(),
            schedule = { id -> PlaylistImportWorker.enqueue(context, id) },
        )

    @Provides
    @Singleton
    fun provideSimilarArtists(lastFm: LastFmClient): SimilarArtistsProvider =
        SimilarArtistsProvider { artist -> lastFm.similarArtists(artist) }

    @Provides
    @Singleton
    fun provideTrackRadio(
        catalog: CatalogRepository,
        lastFm: LastFmClient,
        matcher: TrackMatcher,
    ): TrackRadio =
        TrackRadio(
            sourceRadio = catalog::radio,
            similarTracks = { artist, title -> lastFm.similarTracks(artist, title) },
            matcher = matcher,
            withoutHidden = catalog::withoutHidden,
        )

    @Provides
    @Singleton
    fun provideScrobbleTracker(
        @ApplicationContext context: Context,
        database: LumenDatabase,
        credentials: CredentialsStore,
        lastFm: LastFmClient,
        sourcePreferences: SourcePreferences,
        clock: Clock,
        @ApplicationScope scope: CoroutineScope,
    ): ScrobbleTracker =
        ScrobbleTracker(
            dao = database.scrobbleDao(),
            active = {
                lastFm.isConfigured && credentials.status.value.lastFmConnected &&
                    sourcePreferences.preferences.value.scrobblingEnabled
            },
            wallClock = clock::millis,
            elapsed = SystemClock::elapsedRealtime,
            onNowPlaying = { track ->
                scope.launch {
                    runCatching { lastFm.updateNowPlaying(track.artist.name, track.title, track.album?.title, track.durationMs) }
                }
            },
            onQueued = { ScrobbleFlushWorker.schedule(context) },
        )
}
