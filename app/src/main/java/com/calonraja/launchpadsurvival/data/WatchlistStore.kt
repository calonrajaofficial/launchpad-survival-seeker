package com.calonraja.launchpadsurvival.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Watchlist stored ON THE DEVICE (DataStore). No server, no account needed
 * to keep a watchlist; signing in with Seeker Connect (SIWS) links the
 * watchlist to the user's wallet for the Solana-integration proof.
 */
private val Context.watchlistDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "watchlist",
)

class WatchlistStore(private val context: Context) {
    private val key = stringSetPreferencesKey("watched_mints")

    val watchedMints: Flow<Set<String>> =
        context.watchlistDataStore.data.map { it[key] ?: emptySet() }

    suspend fun add(mint: String) {
        context.watchlistDataStore.edit { it[key] = (it[key] ?: emptySet()) + mint }
    }

    suspend fun remove(mint: String) {
        context.watchlistDataStore.edit { it[key] = (it[key] ?: emptySet()) - mint }
    }
}
