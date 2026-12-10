package com.lumen.music.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.lumen.music.domain.model.CollectionKind
import com.lumen.music.domain.model.SavedCollection
import com.lumen.music.domain.model.SourceId
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.inMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SavedCollectionRepositoryTest {
    private val db = inMemoryDatabase()
    private val clock = MutableClock()
    private val repository = SavedCollectionRepository(db.savedCollectionDao(), clock)

    private val playlist = SavedCollection("audius:p1", CollectionKind.Playlist, "Afterglow Index", "Orris Fern", null, SourceId.AUDIUS)
    private val album =
        SavedCollection("jamendo:a1", CollectionKind.Album, "The Amber Fold", "Iona Veyl", "https://img/a1", SourceId.JAMENDO)

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun given_collection_when_toggled_then_isSavedFollows() =
        runTest {
            repository.isSaved(playlist.key).test {
                assertThat(awaitItem()).isFalse()
                repository.setSaved(playlist, true)
                assertThat(awaitItem()).isTrue()
                repository.setSaved(playlist, false)
                assertThat(awaitItem()).isFalse()
            }
        }

    @Test
    fun given_twoSaves_when_observingAll_then_newestFirstWithKindsAndSources() =
        runTest {
            repository.save(playlist)
            clock.advanceMillis(1)
            repository.save(album)

            val saved = repository.saved.first()

            assertThat(saved.map { it.key }).containsExactly(album.key, playlist.key).inOrder()
            assertThat(saved.first().kind).isEqualTo(CollectionKind.Album)
            assertThat(saved.first().source).isEqualTo(SourceId.JAMENDO)
            assertThat(saved.last().subtitle).isEqualTo("Orris Fern")
        }
}
