package com.lumen.music.data.releases

import com.lumen.music.data.local.db.FollowedArtistEntity
import com.lumen.music.data.local.db.SavedCollectionEntity
import com.lumen.music.data.repository.CatalogRepository
import com.lumen.music.data.repository.UpdatesRepository
import com.lumen.music.data.source.MusicSourceRegistry
import com.lumen.music.domain.model.Album
import com.lumen.music.domain.model.CollectionKind
import com.lumen.music.domain.model.MusicUpdate
import com.lumen.music.domain.model.SourceId
import com.lumen.music.testutil.FakeConnectivity
import com.lumen.music.testutil.FakeMusicSource
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.inMemoryDatabase
import com.lumen.music.testutil.testAlbum
import com.lumen.music.testutil.testPlaylist
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.LocalDate

class ReleasesHarness {
    val db = inMemoryDatabase()
    val clock = MutableClock(Instant.parse("2026-12-14T10:00:00Z"))
    val connectivity = FakeConnectivity()
    val jamendo = FakeMusicSource(SourceId.JAMENDO)
    val audius = FakeMusicSource(SourceId.AUDIUS)
    val updates = UpdatesRepository(db.notificationDao())
    private val catalog =
        CatalogRepository(
            MusicSourceRegistry(listOf(audius, jamendo), null, MutableStateFlow(false)),
            db.trackDao(),
            db.hiddenTrackDao(),
            connectivity,
            clock,
        )
    val checker = NewReleasesChecker(db.followDao(), db.savedCollectionDao(), db.releaseDao(), catalog, connectivity, clock)

    suspend fun follow(
        name: String,
        source: SourceId = SourceId.JAMENDO,
    ) = db.followDao().follow(FollowedArtistEntity("${source.keyPrefix}:artist-$name", name, null, 1))

    suspend fun savePlaylist(id: String) =
        db.savedCollectionDao().upsert(
            SavedCollectionEntity("jamendo:$id", CollectionKind.Playlist.name, "Playlist $id", null, null, "JAMENDO", 1),
        )

    fun album(
        id: String,
        date: String?,
        artist: String = IONA,
    ): Album = testAlbum(SourceId.JAMENDO, id, artist = artist).copy(releaseDate = date?.let(LocalDate::parse))

    fun playlist(
        id: String,
        count: Int,
    ) = testPlaylist(SourceId.JAMENDO, id, owner = "Orris Fern").copy(tracks = List(count) { testTrack(SourceId.JAMENDO, "p$it") })

    suspend fun current(): List<MusicUpdate> = updates.updates.first()

    fun close() = db.close()

    companion object {
        const val IONA = "Iona Veyl"
    }
}
