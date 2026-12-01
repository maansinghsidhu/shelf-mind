package io.appfactory.shelfmind.data

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore(
    name = "shelfmind_settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

data class AppSettings(
    val alertsEnabled: Boolean = true,
    val alertHour: Int = DEFAULT_ALERT_HOUR,
    val leadDays: Int = DEFAULT_LEAD_DAYS,
    val dynamicColor: Boolean = false,
    val haptics: Boolean = true,
) {
    companion object {
        const val DEFAULT_ALERT_HOUR = 9
        const val DEFAULT_LEAD_DAYS = 2
    }
}

class SettingsRepository(private val context: Context) {
    private val alertsKey = booleanPreferencesKey("alerts_enabled")
    private val hourKey = intPreferencesKey("alert_hour")
    private val leadKey = intPreferencesKey("lead_days")
    private val dynamicKey = booleanPreferencesKey("dynamic_color")
    private val hapticsKey = booleanPreferencesKey("haptics")

    val settings: Flow<AppSettings> =
        context.settingsStore.data.map { p ->
            AppSettings(
                alertsEnabled = p[alertsKey] ?: true,
                alertHour = p[hourKey] ?: AppSettings.DEFAULT_ALERT_HOUR,
                leadDays = p[leadKey] ?: AppSettings.DEFAULT_LEAD_DAYS,
                dynamicColor = p[dynamicKey] ?: false,
                haptics = p[hapticsKey] ?: true,
            )
        }

    suspend fun setAlertsEnabled(value: Boolean) {
        context.settingsStore.edit { it[alertsKey] = value }
    }

    suspend fun setAlertHour(value: Int) {
        context.settingsStore.edit { it[hourKey] = value.coerceIn(0, MAX_HOUR) }
    }

    suspend fun setLeadDays(value: Int) {
        context.settingsStore.edit { it[leadKey] = value.coerceIn(0, MAX_LEAD) }
    }

    suspend fun setDynamicColor(value: Boolean) {
        context.settingsStore.edit { it[dynamicKey] = value }
    }

    suspend fun setHaptics(value: Boolean) {
        context.settingsStore.edit { it[hapticsKey] = value }
    }

    private companion object {
        const val MAX_HOUR = 23
        const val MAX_LEAD = 14
    }
}
