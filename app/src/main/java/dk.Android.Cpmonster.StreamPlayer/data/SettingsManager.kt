package dk.Android.Cpmonster.StreamPlayer.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsManager(private val context: Context) {

    companion object {
        val PREF_LAST_STATION_ID = intPreferencesKey("last_station_id")
        val PREF_LAST_TAB_INDEX = intPreferencesKey("last_tab_index")
    }

    val lastStationId: Flow<Int?> = context.dataStore.data.map { preferences ->
        preferences[PREF_LAST_STATION_ID]
    }

    val lastTabIndex: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[PREF_LAST_TAB_INDEX] ?: 0
    }

    suspend fun saveLastStationId(id: Int) {
        context.dataStore.edit { preferences ->
            preferences[PREF_LAST_STATION_ID] = id
        }
    }

    suspend fun saveLastTabIndex(index: Int) {
        context.dataStore.edit { preferences ->
            preferences[PREF_LAST_TAB_INDEX] = index
        }
    }
}
