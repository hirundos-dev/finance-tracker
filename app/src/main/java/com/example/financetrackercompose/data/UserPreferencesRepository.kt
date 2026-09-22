package com.example.financetrackercompose.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.financetrackercompose.ui.theme.LanguageMode
import com.example.financetrackercompose.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE_MODE = stringPreferencesKey("language_mode")
        val PRIVACY_HIDE_ENABLED = booleanPreferencesKey("privacy_hide_enabled")
        val PRIVACY_HINT_NEVER = booleanPreferencesKey("privacy_hint_never")
    }

    val themeMode: Flow<ThemeMode> = dataStore.data.map { preferences ->
        preferences[Keys.THEME_MODE]?.let { stored ->
            ThemeMode.entries.firstOrNull { it.name == stored }
        } ?: ThemeMode.SYSTEM
    }

    val languageMode: Flow<LanguageMode> = dataStore.data.map { preferences ->
        preferences[Keys.LANGUAGE_MODE]?.let { stored ->
            LanguageMode.entries.firstOrNull { it.name == stored }
        } ?: LanguageMode.SYSTEM
    }

    val privacyHideEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[Keys.PRIVACY_HIDE_ENABLED] ?: false
    }

    val privacyHintNever: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[Keys.PRIVACY_HINT_NEVER] ?: false
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { preferences ->
            preferences[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setLanguageMode(mode: LanguageMode) {
        dataStore.edit { preferences ->
            preferences[Keys.LANGUAGE_MODE] = mode.name
        }
    }

    suspend fun setPrivacyHideEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.PRIVACY_HIDE_ENABLED] = enabled
        }
    }

    suspend fun setPrivacyHintNever() {
        dataStore.edit { preferences ->
            preferences[Keys.PRIVACY_HINT_NEVER] = true
        }
    }
}
