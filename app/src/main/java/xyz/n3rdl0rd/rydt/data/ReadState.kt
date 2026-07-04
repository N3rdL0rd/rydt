package xyz.n3rdl0rd.rydt.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.readStateDataStore by preferencesDataStore(name = "rydt_read_state")

/** Tracks the last-seen discourse post number per gameId, mirroring the desktop client's DiscourseInfo. */
class ReadState(private val context: Context) {
    private fun keyFor(gameId: String) = longPreferencesKey("last_read_$gameId")

    suspend fun lastRead(gameId: String): Long = context.readStateDataStore.data.first()[keyFor(gameId)] ?: 0L

    suspend fun markRead(gameId: String, postNumber: Long) {
        context.readStateDataStore.edit { it[keyFor(gameId)] = postNumber }
    }

    private val knownGamesKey = stringSetPreferencesKey("known_game_ids")

    suspend fun knownGameIds(): Set<String> = context.readStateDataStore.data.first()[knownGamesKey] ?: emptySet()

    suspend fun rememberGameIds(gameIds: Set<String>) {
        context.readStateDataStore.edit { it[knownGamesKey] = gameIds }
    }

    private fun notifiedTurnKeyFor(gameId: String) = longPreferencesKey("notified_turn_$gameId")

    suspend fun lastNotifiedTurn(gameId: String): Long =
        context.readStateDataStore.data.first()[notifiedTurnKeyFor(gameId)] ?: -1L

    suspend fun markTurnNotified(gameId: String, turnKey: Long) {
        context.readStateDataStore.edit { it[notifiedTurnKeyFor(gameId)] = turnKey }
    }
}
