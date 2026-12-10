package com.lumen.music.data.source.audius

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first

data class CachedAudiusHosts(
    val hosts: List<String>,
    val selected: String,
    val fetchedAtMs: Long,
)

interface AudiusHostStore {
    suspend fun read(): CachedAudiusHosts?

    suspend fun write(value: CachedAudiusHosts)
}

class DataStoreAudiusHostStore(
    private val dataStore: DataStore<Preferences>,
) : AudiusHostStore {
    override suspend fun read(): CachedAudiusHosts? {
        val prefs = dataStore.data.first()
        val hosts = prefs[HOSTS]?.split(SEPARATOR)?.filter { it.isNotBlank() }.orEmpty()
        val selected = prefs[SELECTED] ?: return null
        val fetchedAt = prefs[FETCHED_AT] ?: return null
        return CachedAudiusHosts(hosts.ifEmpty { listOf(selected) }, selected, fetchedAt)
    }

    override suspend fun write(value: CachedAudiusHosts) {
        dataStore.edit { prefs ->
            prefs[HOSTS] = value.hosts.joinToString(SEPARATOR)
            prefs[SELECTED] = value.selected
            prefs[FETCHED_AT] = value.fetchedAtMs
        }
    }

    private companion object {
        const val SEPARATOR = "\n"
        val HOSTS = stringPreferencesKey("audius_hosts")
        val SELECTED = stringPreferencesKey("audius_selected_host")
        val FETCHED_AT = longPreferencesKey("audius_hosts_fetched_at")
    }
}
