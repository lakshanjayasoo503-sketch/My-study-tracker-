package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "al_focus_prefs")

class SoundPreferencesRepository(private val context: Context) {
    private val soundEnabledKey = booleanPreferencesKey("sound_enabled")

    val soundEnabledFlow: Flow<Boolean> = context.dataStore.data
        .map { prefs -> prefs[soundEnabledKey] ?: true }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[soundEnabledKey] = enabled
        }
    }
}
