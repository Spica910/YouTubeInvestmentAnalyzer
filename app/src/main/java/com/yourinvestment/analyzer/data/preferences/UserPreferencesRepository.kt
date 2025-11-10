package com.yourinvestment.analyzer.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

class UserPreferencesRepository(
    private val dataStore: DataStore<Preferences>
) {
    private object PreferencesKeys {
        val NOTIFICATION_ENABLED = booleanPreferencesKey("notification_enabled")
        val SYNC_INTERVAL = intPreferencesKey("sync_interval")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val AUTO_ANALYZE = booleanPreferencesKey("auto_analyze")
        val MARKET_UPDATE_INTERVAL = intPreferencesKey("market_update_interval")
        val DEFAULT_PORTFOLIO = stringPreferencesKey("default_portfolio")
        val EXPORT_FORMAT = stringPreferencesKey("export_format")
        val DATA_RETENTION_DAYS = intPreferencesKey("data_retention_days")
        val MINIMUM_CONFIDENCE = floatPreferencesKey("minimum_confidence")
        val SHOW_CLICKBAIT_WARNINGS = booleanPreferencesKey("show_clickbait_warnings")
        val SYSTEM_PROMPT = stringPreferencesKey("system_prompt")
    }

    val userPreferences: Flow<UserPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            UserPreferences(
                notificationsEnabled = preferences[PreferencesKeys.NOTIFICATION_ENABLED] ?: true,
                dailyReportEnabled = preferences[PreferencesKeys.AUTO_ANALYZE] ?: true,
                autoAnalysisEnabled = preferences[PreferencesKeys.AUTO_ANALYZE] ?: true,
                darkModeEnabled = preferences[PreferencesKeys.THEME_MODE] == "dark",
                dataRetentionDays = preferences[PreferencesKeys.DATA_RETENTION_DAYS] ?: 30,
                minimumConfidence = preferences[PreferencesKeys.MINIMUM_CONFIDENCE] ?: 0.5f,
                showClickbaitWarnings = preferences[PreferencesKeys.SHOW_CLICKBAIT_WARNINGS] ?: true,
                systemPrompt = preferences[PreferencesKeys.SYSTEM_PROMPT] ?: ""
            )
        }

    suspend fun updateNotificationEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.NOTIFICATION_ENABLED] = enabled
        }
    }

    suspend fun updateSyncInterval(hours: Int) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.SYNC_INTERVAL] = hours
        }
    }

    suspend fun updateThemeMode(mode: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.THEME_MODE] = mode
        }
    }

    suspend fun updateLanguage(language: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.LANGUAGE] = language
        }
    }

    suspend fun updateAutoAnalyze(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.AUTO_ANALYZE] = enabled
        }
    }

    suspend fun updateMarketUpdateInterval(minutes: Int) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.MARKET_UPDATE_INTERVAL] = minutes
        }
    }

    suspend fun updateDefaultPortfolio(portfolioId: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.DEFAULT_PORTFOLIO] = portfolioId
        }
    }

    suspend fun updateExportFormat(format: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.EXPORT_FORMAT] = format
        }
    }

    suspend fun updateDataRetentionDays(days: Int) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.DATA_RETENTION_DAYS] = days
        }
    }

    suspend fun updateMinimumConfidence(confidence: Float) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.MINIMUM_CONFIDENCE] = confidence
        }
    }

    suspend fun updateShowClickbaitWarnings(show: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.SHOW_CLICKBAIT_WARNINGS] = show
        }
    }

    suspend fun updateSystemPrompt(prompt: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.SYSTEM_PROMPT] = prompt
        }
    }

    suspend fun clearPreferences() {
        dataStore.edit { preferences ->
            preferences.clear()
        }
    }
}