package com.lumen.music.data.local.db

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LumenDatabaseMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), LumenDatabase::class.java)

    @Test
    fun given_versionOneMixCache_when_migratedToTwo_then_rowsKeptWithEmptyGenres() {
        helper.createDatabase(NAME, 1).apply {
            execSQL("INSERT INTO mix_cache (mixId, date, trackKeysJson, createdAt) VALUES ('daily-1', '2026-12-10', '[\"audius:a\"]', 1)")
            close()
        }

        val migrated = helper.runMigrationsAndValidate(NAME, 2, true)

        migrated.query("SELECT mixId, trackKeysJson, genreIds FROM mix_cache").use { cursor ->
            assertThat(cursor.moveToFirst()).isTrue()
            assertThat(cursor.getString(0)).isEqualTo("daily-1")
            assertThat(cursor.getString(1)).isEqualTo("[\"audius:a\"]")
            assertThat(cursor.getString(2)).isEmpty()
        }
        migrated.close()
    }

    @Test
    fun given_versionTwoDatabase_when_migratedToThree_then_savedCollectionsTableIsUsable() {
        helper.createDatabase(NAME, 2).apply {
            execSQL("INSERT INTO followed_artists (artistKey, name, avatarUrl, followedAt) VALUES ('audius:a', 'A', NULL, 1)")
            close()
        }

        val migrated = helper.runMigrationsAndValidate(NAME, 3, true)

        migrated.execSQL(
            "INSERT INTO saved_collections (`key`, kind, title, subtitle, artworkUrl, source, savedAt) " +
                "VALUES ('audius:p', 'Playlist', 'P', NULL, NULL, 'AUDIUS', 2)",
        )
        migrated.query("SELECT COUNT(*) FROM saved_collections").use { cursor ->
            assertThat(cursor.moveToFirst()).isTrue()
            assertThat(cursor.getInt(0)).isEqualTo(1)
        }
        migrated.query("SELECT name FROM followed_artists").use { cursor ->
            assertThat(cursor.moveToFirst()).isTrue()
            assertThat(cursor.getString(0)).isEqualTo("A")
        }
        migrated.close()
    }

    @Test
    fun given_versionThreeLibrary_when_migratedToFour_then_rowsKeptAndUnpinned() {
        helper.createDatabase(NAME, 3).apply {
            execSQL("INSERT INTO followed_artists (artistKey, name, avatarUrl, followedAt) VALUES ('audius:a', 'A', NULL, 1)")
            execSQL(
                "INSERT INTO saved_collections (`key`, kind, title, subtitle, artworkUrl, source, savedAt) " +
                    "VALUES ('audius:p', 'Playlist', 'P', NULL, NULL, 'AUDIUS', 2)",
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate(NAME, 4, true)

        migrated.query("SELECT name, pinned FROM followed_artists").use { cursor ->
            assertThat(cursor.moveToFirst()).isTrue()
            assertThat(cursor.getString(0)).isEqualTo("A")
            assertThat(cursor.getInt(1)).isEqualTo(0)
        }
        migrated.query("SELECT title, pinned FROM saved_collections").use { cursor ->
            assertThat(cursor.moveToFirst()).isTrue()
            assertThat(cursor.getString(0)).isEqualTo("P")
            assertThat(cursor.getInt(1)).isEqualTo(0)
        }
        migrated.close()
    }

    @Test
    fun given_versionFourLibrary_when_migratedToFive_then_rowsKeptAndSourceTablesUsable() {
        helper.createDatabase(NAME, 4).apply {
            execSQL("INSERT INTO followed_artists (artistKey, name, avatarUrl, followedAt, pinned) VALUES ('audius:a', 'A', NULL, 1, 1)")
            close()
        }

        val migrated = helper.runMigrationsAndValidate(NAME, 5, true)

        migrated.query("SELECT name, pinned FROM followed_artists").use { cursor ->
            assertThat(cursor.moveToFirst()).isTrue()
            assertThat(cursor.getString(0)).isEqualTo("A")
            assertThat(cursor.getInt(1)).isEqualTo(1)
        }
        migrated.execSQL(
            "INSERT INTO scrobble_queue (trackKey, artist, title, album, durationMs, startedAt, nowPlayingSent) " +
                "VALUES ('saavn:1', 'Artist', 'Song', NULL, 200000, 5, 1)",
        )
        migrated.execSQL(
            "INSERT INTO track_aliases (originalKey, replacementKey, score, createdAt) VALUES ('saavn:1', 'ytmusic:1', 0.9, 5)",
        )
        migrated.query("SELECT COUNT(*) FROM scrobble_queue").use { cursor ->
            cursor.moveToFirst()
            assertThat(cursor.getInt(0)).isEqualTo(1)
        }
        migrated.query("SELECT replacementKey FROM track_aliases").use { cursor ->
            cursor.moveToFirst()
            assertThat(cursor.getString(0)).isEqualTo("ytmusic:1")
        }
        migrated.close()
    }

    @Test
    fun given_versionFiveDownloads_when_migratedToSix_then_rowsKeptUnpinnedAndCollectionsUsable() {
        helper.createDatabase(NAME, 5).apply {
            execSQL("INSERT INTO download_meta (trackKey, requestedAt, quality) VALUES ('audius:a', 7, 'High')")
            close()
        }

        val migrated = helper.runMigrationsAndValidate(NAME, 6, true)

        migrated.query("SELECT trackKey, pinned FROM download_meta").use { cursor ->
            assertThat(cursor.moveToFirst()).isTrue()
            assertThat(cursor.getString(0)).isEqualTo("audius:a")
            assertThat(cursor.getInt(1)).isEqualTo(0)
        }
        migrated.execSQL(
            "INSERT INTO download_collections (`key`, kind, title, subtitle, artworkUrl, source, requestedAt) " +
                "VALUES ('audius:p', 'Playlist', 'P', NULL, NULL, 'AUDIUS', 8)",
        )
        migrated.execSQL("INSERT INTO download_collection_tracks (collectionKey, trackKey, position) VALUES ('audius:p', 'audius:a', 0)")
        migrated.query("SELECT COUNT(*) FROM download_collection_tracks").use { cursor ->
            cursor.moveToFirst()
            assertThat(cursor.getInt(0)).isEqualTo(1)
        }
        migrated.close()
    }

    @Test
    fun given_versionSixNotifications_when_migratedToSeven_then_rowsKeptAndReleaseTablesUsable() {
        helper.createDatabase(NAME, 6).apply {
            execSQL(
                "INSERT INTO notifications (type, title, body, artKey, targetRoute, createdAt, read) " +
                    "VALUES ('Album', 'Afterglow Index', 'Iona Veyl', NULL, 'album/audius:1', 9, 1)",
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate(NAME, 7, true)

        migrated.query("SELECT title, read, itemCount FROM notifications").use { cursor ->
            assertThat(cursor.moveToFirst()).isTrue()
            assertThat(cursor.getString(0)).isEqualTo("Afterglow Index")
            assertThat(cursor.getInt(1)).isEqualTo(1)
            assertThat(cursor.getInt(2)).isEqualTo(0)
        }
        migrated.execSQL("INSERT INTO release_watches (ownerKey, checkedAt) VALUES ('artist/audius:a', 5)")
        migrated.execSQL("INSERT INTO known_releases (ownerKey, itemKey) VALUES ('artist/audius:a', 'album/audius:1')")
        migrated.query("SELECT COUNT(*) FROM known_releases").use { cursor ->
            cursor.moveToFirst()
            assertThat(cursor.getInt(0)).isEqualTo(1)
        }
        migrated.close()
    }

    private companion object {
        const val NAME = "migration-test.db"
    }
}
