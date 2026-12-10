package com.wearos.arcanedungeon.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.wearos.arcanedungeon.domain.model.SaveState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.saveDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "arcane_dungeon_save",
)

/**
 * Abstraction for reading and atomically persisting player [SaveState].
 */
interface SaveStore {
    val saveFlow: Flow<SaveState>
    suspend fun save(state: SaveState)
}

/**
 * Persists and streams player progression in Preferences DataStore using atomic JSON writes.
 */
class SaveRepository(
    private val context: Context,
    private val validCharacterIds: Set<String>,
) : SaveStore {
    override val saveFlow: Flow<SaveState> = context.saveDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            SaveStateCodec.decodeOrDefault(
                raw = preferences[SAVE_JSON_KEY],
                validCharacterIds = validCharacterIds,
            )
        }

    override suspend fun save(state: SaveState) {
        val encoded = SaveStateCodec.encode(state)
        context.saveDataStore.edit { preferences ->
            preferences[SAVE_JSON_KEY] = encoded
        }
    }

    private companion object {
        val SAVE_JSON_KEY = stringPreferencesKey("save_json")
    }
}
