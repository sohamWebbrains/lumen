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

    private companion object {
        const val NAME = "migration-test.db"
    }
}
