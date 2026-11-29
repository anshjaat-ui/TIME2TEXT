package com.time2text.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.time2text.app.domain.model.ThemePreference
import com.time2text.app.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.ZoneId

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "time2text_preferences"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val DEFAULT_TIMEZONE_ID = stringPreferencesKey("default_timezone_id")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
    }

    val preferencesFlow: Flow<UserPreferences> = context.userPreferencesDataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_PREFERENCE] ?: ThemePreference.LIGHT.name
        val theme = runCatching { ThemePreference.valueOf(themeStr) }
            .getOrDefault(ThemePreference.LIGHT)
        UserPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            defaultTimezoneId = prefs[Keys.DEFAULT_TIMEZONE_ID] ?: ZoneId.systemDefault().id,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            themePreference = theme
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun setDefaultTimezoneId(timezoneId: String) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_TIMEZONE_ID] = timezoneId
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.NOTIFICATIONS_ENABLED] = enabled
        }
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.THEME_PREFERENCE] = theme.name
        }
    }
}
