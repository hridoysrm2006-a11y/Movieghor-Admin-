package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.adminPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "movieghor_admin_prefs"
)

data class AdminLocalPreferences(
    val showRevenueKpis: Boolean = true,
    val showCharts: Boolean = true,
    val showRecentActivity: Boolean = true,
    val showSystemHealth: Boolean = true,
    val compactMode: Boolean = false,
    val preferredLanguage: String = "English",
    val savedFilters: Set<String> = emptySet(),
    val alertsEnabled: Boolean = true
)

class PreferencesRepository(private val context: Context) {
    private val dataStore = context.applicationContext.adminPrefsDataStore

    private object Keys {
        val SHOW_REVENUE_KPIS = booleanPreferencesKey("show_kpis")
        val SHOW_CHARTS = booleanPreferencesKey("show_charts")
        val SHOW_RECENT_ACTIVITY = booleanPreferencesKey("show_recent_activity")
        val SHOW_SYSTEM_HEALTH = booleanPreferencesKey("show_system_health")
        val COMPACT_MODE = booleanPreferencesKey("compact_mode")
        val PREFERRED_LANGUAGE = stringPreferencesKey("preferred_language")
        val SAVED_FILTERS = stringSetPreferencesKey("saved_filters")
        val ALERTS_ENABLED = booleanPreferencesKey("alerts_enabled")
    }

    val preferencesFlow: Flow<AdminLocalPreferences> = dataStore.data.map { prefs ->
        AdminLocalPreferences(
            showRevenueKpis = prefs[Keys.SHOW_REVENUE_KPIS] ?: true,
            showCharts = prefs[Keys.SHOW_CHARTS] ?: true,
            showRecentActivity = prefs[Keys.SHOW_RECENT_ACTIVITY] ?: true,
            showSystemHealth = prefs[Keys.SHOW_SYSTEM_HEALTH] ?: true,
            compactMode = prefs[Keys.COMPACT_MODE] ?: false,
            preferredLanguage = prefs[Keys.PREFERRED_LANGUAGE] ?: "English",
            savedFilters = prefs[Keys.SAVED_FILTERS] ?: emptySet(),
            alertsEnabled = prefs[Keys.ALERTS_ENABLED] ?: true
        )
    }

    suspend fun updateWidgetVisibility(
        showKpis: Boolean,
        showCharts: Boolean,
        showRecentActivity: Boolean,
        showSystemHealth: Boolean
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.SHOW_REVENUE_KPIS] = showKpis
            prefs[Keys.SHOW_CHARTS] = showCharts
            prefs[Keys.SHOW_RECENT_ACTIVITY] = showRecentActivity
            prefs[Keys.SHOW_SYSTEM_HEALTH] = showSystemHealth
        }
    }

    suspend fun updateCompactMode(compact: Boolean) {
        dataStore.edit { it[Keys.COMPACT_MODE] = compact }
    }

    suspend fun updateLanguage(language: String) {
        dataStore.edit { it[Keys.PREFERRED_LANGUAGE] = language }
    }

    suspend fun updateAlertsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.ALERTS_ENABLED] = enabled }
    }

    suspend fun saveFilterPreset(preset: String) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.SAVED_FILTERS] ?: emptySet()
            prefs[Keys.SAVED_FILTERS] = current + preset
        }
    }

    suspend fun removeFilterPreset(preset: String) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.SAVED_FILTERS] ?: emptySet()
            prefs[Keys.SAVED_FILTERS] = current - preset
        }
    }
}
