package com.lumen.music.data.local.db

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.testutil.inMemoryDatabase
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class SchemaTest {
    private val schema =
        Json
            .parseToJsonElement(File("schemas/${LumenDatabase::class.java.name}/${LumenDatabase.VERSION}.json").readText())
            .jsonObject
            .getValue("database")
            .jsonObject

    @Test
    fun given_exportedSchema_when_comparedWithDatabase_then_identityHashMatches() {
        val db = inMemoryDatabase()
        val hash =
            db.openHelper.readableDatabase.query("SELECT identity_hash FROM room_master_table").use { cursor ->
                cursor.moveToFirst()
                cursor.getString(0)
            }
        db.close()

        assertThat(schema.getValue("version").jsonPrimitive.content).isEqualTo(LumenDatabase.VERSION.toString())
        assertThat(hash).isEqualTo(schema.getValue("identityHash").jsonPrimitive.content)
    }

    @Test
    fun given_exportedSchema_when_listingEntities_then_containsEveryTable() {
        val tables =
            schema.getValue("entities").jsonArray.map {
                it.jsonObject
                    .getValue("tableName")
                    .jsonPrimitive.content
            }

        assertThat(tables).containsExactly(
            "tracks",
            "liked_tracks",
            "playlists",
            "playlist_tracks",
            "followed_artists",
            "play_events",
            "search_history",
            "hidden_tracks",
            "download_meta",
            "download_collections",
            "download_collection_tracks",
            "notifications",
            "release_watches",
            "known_releases",
            "mix_cache",
            "saved_collections",
            "scrobble_queue",
            "track_aliases",
            "lyrics_overrides",
            "chart_cache",
            "import_jobs",
        )
    }
}
