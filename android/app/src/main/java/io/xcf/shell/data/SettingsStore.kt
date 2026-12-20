package io.xcf.shell.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<androidx.datastore.preferences.core.Preferences> by preferencesDataStore("xcf_settings")

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

class SettingsStore(private val context: Context) {
    private val dataStore = context.applicationContext.settingsDataStore

    val themeMode: Flow<ThemeMode> = dataStore.data.map { preferences ->
        runCatching {
            ThemeMode.valueOf(preferences[KEY_THEME] ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM)
    }

    val showJank: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[KEY_JANK] ?: false
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[KEY_THEME] = mode.name }
    }

    suspend fun setShowJank(enabled: Boolean) {
        dataStore.edit { it[KEY_JANK] = enabled }
    }

    companion object {
        private val KEY_THEME = stringPreferencesKey("theme_mode")
        private val KEY_JANK = booleanPreferencesKey("show_jank")
    }
}
