package com.lumen.music.feature.detail

import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.lifecycle.SavedStateHandle
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.test.utils.FakeMediaSourceFactory
import androidx.media3.test.utils.TestExoPlayerBuilder
import androidx.test.core.app.ApplicationProvider
import com.lumen.music.data.local.prefs.UserPreferences
import com.lumen.music.data.repository.CatalogRepository
import com.lumen.music.data.repository.GenreCatalog
import com.lumen.music.data.repository.HistoryRepository
import com.lumen.music.data.repository.LibraryItemsRepository
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.data.repository.MixRepository
import com.lumen.music.data.repository.SavedCollectionRepository
import com.lumen.music.data.source.MusicSourceRegistry
import com.lumen.music.domain.model.ContentKey
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.usecase.BuildMixesUseCase
import com.lumen.music.playback.MediaItemFactory
import com.lumen.music.playback.PlaybackContext
import com.lumen.music.playback.PlaybackEvents
import com.lumen.music.playback.PlayerController
import com.lumen.music.testutil.FakeConnectivity
import com.lumen.music.testutil.FakeCoverFiles
import com.lumen.music.testutil.FakeDownloadEngine
import com.lumen.music.testutil.FakeMusicSource
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.inMemoryDatabase
import com.lumen.music.testutil.testDownloads
import com.lumen.music.testutil.testPreferences
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.android.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestDispatcher
import org.robolectric.Shadows.shadowOf

@OptIn(UnstableApi::class)
class DetailHarness(
    dispatcher: TestDispatcher? = null,
) {
    val db = if (dispatcher == null) inMemoryDatabase() else inMemoryDatabase(dispatcher)
    val clock = MutableClock()
    val connectivity = FakeConnectivity()
    val audius = FakeMusicSource(SourceId.AUDIUS)
    val jamendo = FakeMusicSource(SourceId.JAMENDO)
    val exoPlayer: ExoPlayer =
        TestExoPlayerBuilder(ApplicationProvider.getApplicationContext())
            .setMediaSourceFactory(FakeMediaSourceFactory())
            .build()
    private val mainLooperScope = CoroutineScope(SupervisorJob() + Handler(Looper.getMainLooper()).asCoroutineDispatcher())
    val catalog =
        CatalogRepository(
            MusicSourceRegistry(listOf(audius, jamendo), null, MutableStateFlow(false)),
            db.trackDao(),
            db.hiddenTrackDao(),
            connectivity,
            clock,
        )
    val library = LibraryRepository(db.trackDao(), db.likeDao(), db.playlistDao(), db.followDao(), db.hiddenTrackDao(), clock)
    val collections = SavedCollectionRepository(db.savedCollectionDao(), clock)
    val covers = FakeCoverFiles()
    val libraryItems = LibraryItemsRepository(db.libraryDao(), covers)
    val mixes =
        BuildMixesUseCase(
            catalog,
            HistoryRepository(db.trackDao(), db.playEventDao(), clock),
            library,
            MixRepository(db.mixCacheDao(), db.trackDao(), clock),
            testPreferences(UserPreferences(selectedGenres = setOf("lofi"))),
            GenreCatalog(),
            connectivity,
            clock,
        )
    val player = PlayerController({ exoPlayer }, mainLooperScope, PlaybackEvents())
    val downloadEngine = FakeDownloadEngine()
    val downloads = testDownloads(db, downloadEngine, clock)
    val playlistLoader = PlaylistDetailLoader(catalog, library, mixes, downloads)

    fun route(key: String) = SavedStateHandle(mapOf("key" to key))

    fun idleMain() = shadowOf(Looper.getMainLooper()).idle()

    fun currentContext(): PlaybackContext? = MediaItemFactory.context(exoPlayer.currentMediaItem)

    fun queueIds(): List<String> = List(exoPlayer.mediaItemCount) { exoPlayer.getMediaItemAt(it).mediaId }

    fun close() {
        mainLooperScope.cancel()
        exoPlayer.release()
        db.close()
    }

    companion object {
        fun lofi(
            source: SourceId,
            id: String,
            artist: String = "Iona Veyl",
            durationMs: Long = 180_000,
        ): Track = testTrack(source, id, title = "Lo-fi $id", artist = artist, genre = "Lo-fi", durationMs = durationMs)

        fun artistKey(
            source: SourceId,
            name: String,
        ): String = ContentKey.of(source, "artist-$name")
    }
}
