package com.agusbrunero.routinetracker.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class UserPreferences(
    val useDarkMode: Boolean = false,
    val hasThemePreference: Boolean = false,
    val name: String = "",
    val language: String = "en",
    val firstDayOfWeek: Int = 1, // 1 = Monday, 7 = Sunday
    val notificationsEnabled: Boolean = true
)

@Singleton
class UserPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private object PreferencesKeys {
        val NAME = stringPreferencesKey("name")
        val LANGUAGE = stringPreferencesKey("language")
        val USE_DARK_MODE = booleanPreferencesKey("use_dark_mode")
        val FIRST_DAY_OF_WEEK = intPreferencesKey("first_day_of_week")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    }

    val userPreferencesFlow: Flow<UserPreferences> = dataStore.data.map { preferences ->
        UserPreferences(
            useDarkMode = preferences[PreferencesKeys.USE_DARK_MODE] ?: false,
            hasThemePreference = preferences[PreferencesKeys.USE_DARK_MODE] != null,
            name = preferences[PreferencesKeys.NAME].orEmpty(),
            language = preferences[PreferencesKeys.LANGUAGE] ?: "en",
            firstDayOfWeek = preferences[PreferencesKeys.FIRST_DAY_OF_WEEK] ?: 1,
            notificationsEnabled = preferences[PreferencesKeys.NOTIFICATIONS_ENABLED] ?: true
        )
    }

    suspend fun setName(name: String) {
        dataStore.edit { it[PreferencesKeys.NAME] = name.trim() }
    }

    suspend fun setLanguage(language: String) {
        require(language in setOf("en", "es"))
        dataStore.edit { it[PreferencesKeys.LANGUAGE] = language }
    }

    suspend fun setUseDarkMode(useDarkMode: Boolean?) {
        dataStore.edit { preferences ->
            if (useDarkMode == null) preferences.remove(PreferencesKeys.USE_DARK_MODE)
            else preferences[PreferencesKeys.USE_DARK_MODE] = useDarkMode
        }
    }

    suspend fun setFirstDayOfWeek(firstDayOfWeek: Int) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.FIRST_DAY_OF_WEEK] = firstDayOfWeek
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.NOTIFICATIONS_ENABLED] = enabled
        }
    }
}
