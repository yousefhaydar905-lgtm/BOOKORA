package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.bookoraDataStore: DataStore<Preferences> by preferencesDataStore(name = "bookora_prefs")

enum class ReaderThemeMode {
    PAPER, SEPIA, NIGHT
}

data class AppSettings(
    val currentUserId: String? = null,
    val hasSeenOnboarding: Boolean = false,
    val readerTheme: ReaderThemeMode = ReaderThemeMode.PAPER,
    val readerVerticalScroll: Boolean = false,
    val useDarkAppTheme: Boolean = true
)

class UserPreferences(private val context: Context) {
    private object Keys {
        val CURRENT_USER_ID = stringPreferencesKey("current_user_id")
        val HAS_SEEN_ONBOARDING = booleanPreferencesKey("has_seen_onboarding")
        val READER_THEME = stringPreferencesKey("reader_theme")
        val READER_VERTICAL = booleanPreferencesKey("reader_vertical")
        val DARK_APP_THEME = booleanPreferencesKey("dark_app_theme")
    }

    val settingsFlow: Flow<AppSettings> = context.bookoraDataStore.data.map { prefs ->
        val themeStr = prefs[Keys.READER_THEME] ?: ReaderThemeMode.PAPER.name
        val readerTheme = ReaderThemeMode.entries.firstOrNull { it.name == themeStr }
            ?: ReaderThemeMode.PAPER
        AppSettings(
            currentUserId = prefs[Keys.CURRENT_USER_ID],
            hasSeenOnboarding = prefs[Keys.HAS_SEEN_ONBOARDING] ?: false,
            readerTheme = readerTheme,
            readerVerticalScroll = prefs[Keys.READER_VERTICAL] ?: false,
            useDarkAppTheme = prefs[Keys.DARK_APP_THEME] ?: true
        )
    }

    suspend fun setCurrentUserId(userId: String?) {
        context.bookoraDataStore.edit { prefs ->
            if (userId.isNullOrBlank()) {
                prefs.remove(Keys.CURRENT_USER_ID)
            } else {
                prefs[Keys.CURRENT_USER_ID] = userId
            }
        }
    }

    suspend fun setHasSeenOnboarding(seen: Boolean) {
        context.bookoraDataStore.edit { prefs ->
            prefs[Keys.HAS_SEEN_ONBOARDING] = seen
        }
    }

    suspend fun setReaderTheme(mode: ReaderThemeMode) {
        context.bookoraDataStore.edit { prefs ->
            prefs[Keys.READER_THEME] = mode.name
        }
    }

    suspend fun setReaderVerticalScroll(vertical: Boolean) {
        context.bookoraDataStore.edit { prefs ->
            prefs[Keys.READER_VERTICAL] = vertical
        }
    }

    suspend fun setUseDarkAppTheme(dark: Boolean) {
        context.bookoraDataStore.edit { prefs ->
            prefs[Keys.DARK_APP_THEME] = dark
        }
    }
}
