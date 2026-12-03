package io.appfactory.shelfmind.data

import android.content.Context
import androidx.annotation.StringRes
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.shelfmind.R
import io.appfactory.shelfmind.domain.model.StorageZone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore(
    name = "shelfmind_settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    ;

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            SYSTEM -> R.string.theme_system
            LIGHT -> R.string.theme_light
            DARK -> R.string.theme_dark
        }
}

data class AppSettings(
    val alertsEnabled: Boolean = true,
    val alertHour: Int = DEFAULT_ALERT_HOUR,
    val leadDays: Int = DEFAULT_LEAD_DAYS,
    val dynamicColor: Boolean = false,
    val haptics: Boolean = true,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val defaultZone: StorageZone = StorageZone.FRIDGE,
) {
    companion object {
        const val DEFAULT_ALERT_HOUR = 9
        const val DEFAULT_LEAD_DAYS = 2
    }
}

data class CloudSettingsPatch(
    val alertsEnabled: Boolean? = null,
    val alertHour: Int? = null,
    val leadDays: Int? = null,
    val dynamicColor: Boolean? = null,
    val haptics: Boolean? = null,
    val themeMode: AppThemeMode? = null,
    val defaultZone: StorageZone? = null,
)

class SettingsRepository(private val context: Context) {
    private val alertsKey = booleanPreferencesKey("alerts_enabled")
    private val hourKey = intPreferencesKey("alert_hour")
    private val leadKey = intPreferencesKey("lead_days")
    private val dynamicKey = booleanPreferencesKey("dynamic_color")
    private val hapticsKey = booleanPreferencesKey("haptics")
    private val themeKey = stringPreferencesKey("theme_mode")
    private val zoneKey = stringPreferencesKey("default_zone")

    val settings: Flow<AppSettings> =
        context.settingsStore.data.map { p ->
            AppSettings(
                alertsEnabled = p[alertsKey] ?: true,
                alertHour = p[hourKey] ?: AppSettings.DEFAULT_ALERT_HOUR,
                leadDays = p[leadKey] ?: AppSettings.DEFAULT_LEAD_DAYS,
                dynamicColor = p[dynamicKey] ?: false,
                haptics = p[hapticsKey] ?: true,
                themeMode = p[themeKey]?.let { raw -> runCatching { AppThemeMode.valueOf(raw) }.getOrNull() }
                    ?: AppThemeMode.SYSTEM,
                defaultZone = p[zoneKey]?.let { raw -> runCatching { StorageZone.valueOf(raw) }.getOrNull() }
                    ?: StorageZone.FRIDGE,
            )
        }

    suspend fun snapshot(): AppSettings = settings.first()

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

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.settingsStore.edit { it[themeKey] = mode.name }
    }

    suspend fun setDefaultZone(zone: StorageZone) {
        context.settingsStore.edit { it[zoneKey] = zone.name }
    }

    suspend fun applyCloudSettings(patch: CloudSettingsPatch) {
        context.settingsStore.edit { prefs ->
            patch.alertsEnabled?.let { prefs[alertsKey] = it }
            patch.alertHour?.let { prefs[hourKey] = it.coerceIn(0, MAX_HOUR) }
            patch.leadDays?.let { prefs[leadKey] = it.coerceIn(0, MAX_LEAD) }
            patch.dynamicColor?.let { prefs[dynamicKey] = it }
            patch.haptics?.let { prefs[hapticsKey] = it }
            patch.themeMode?.let { prefs[themeKey] = it.name }
            patch.defaultZone?.let { prefs[zoneKey] = it.name }
        }
    }

    private companion object {
        const val MAX_HOUR = 23
        const val MAX_LEAD = 14
    }
}
