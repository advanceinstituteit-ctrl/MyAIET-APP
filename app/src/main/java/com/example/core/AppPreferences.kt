package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.aietDataStore by preferencesDataStore(name = "aiet_preferences")

data class UserPrefs(
    val darkMode: Boolean = false,
    val language: String = "en",
    val onboardingCompleted: Boolean = false,
    val notificationsEnabled: Boolean = true
)

class AppPreferences(private val context: Context) {
    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    }

    val prefsFlow: Flow<UserPrefs> = context.aietDataStore.data.map { prefs ->
        UserPrefs(
            darkMode = prefs[Keys.DARK_MODE] ?: false,
            language = prefs[Keys.LANGUAGE] ?: "en",
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.aietDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setLanguage(code: String) {
        val safeCode = if (code == "hi") "hi" else "en"
        context.aietDataStore.edit { it[Keys.LANGUAGE] = safeCode }
    }

    suspend fun setOnboardingCompleted(done: Boolean) {
        context.aietDataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.aietDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }
}
