package com.focusapp.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.focusapp.data.model.AppMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "focus_preferences")

class PreferencesRepository(private val context: Context) {

    private object PreferencesKeys {
        val FOCUS_MINUTES = intPreferencesKey("focus_minutes")
        val REST_MINUTES = intPreferencesKey("rest_minutes")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val BLOCKED_APPS_FOCUS = stringSetPreferencesKey("blocked_apps_focus")
        val BLOCKED_APPS_REST = stringSetPreferencesKey("blocked_apps_rest")
        val LAST_MODE = stringPreferencesKey("last_mode")
    }

    // Focus minutes
    suspend fun saveFocusMinutes(minutes: Int) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.FOCUS_MINUTES] = minutes
        }
    }

    fun getFocusMinutes(): Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.FOCUS_MINUTES] ?: 25
    }

    // Rest minutes
    suspend fun saveRestMinutes(minutes: Int) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.REST_MINUTES] = minutes
        }
    }

    fun getRestMinutes(): Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.REST_MINUTES] ?: 5
    }

    // Sound enabled
    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.SOUND_ENABLED] = enabled
        }
    }

    fun isSoundEnabled(): Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.SOUND_ENABLED] ?: true
    }

    // Blocked apps for Focus mode
    suspend fun saveBlockedAppsFocus(packageNames: Set<String>) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.BLOCKED_APPS_FOCUS] = packageNames
        }
    }

    fun getBlockedAppsFocus(): Flow<Set<String>> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.BLOCKED_APPS_FOCUS] ?: emptySet()
    }

    // Blocked apps for Rest mode
    suspend fun saveBlockedAppsRest(packageNames: Set<String>) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.BLOCKED_APPS_REST] = packageNames
        }
    }

    fun getBlockedAppsRest(): Flow<Set<String>> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.BLOCKED_APPS_REST] ?: emptySet()
    }

    // Last selected mode
    suspend fun saveLastMode(mode: AppMode) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.LAST_MODE] = mode.name
        }
    }

    fun getLastMode(): Flow<AppMode> = context.dataStore.data.map { preferences ->
        val modeName = preferences[PreferencesKeys.LAST_MODE] ?: AppMode.FOCUS.name
        AppMode.valueOf(modeName)
    }
}