package io.github.chaniug.bingdaily.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "bing_daily_settings"
)

enum class WallpaperTarget(val prefValue: String) {
    BOTH("both"),
    SYSTEM("system"),
    LOCK("lock");

    companion object {
        fun fromPref(value: String?): WallpaperTarget =
            entries.firstOrNull { it.prefValue == value } ?: SYSTEM
    }
}

data class AppSettings(
    val autoChangeEnabled: Boolean = false,
    val hour: Int = 7,
    val minute: Int = 0,
    val target: WallpaperTarget = WallpaperTarget.SYSTEM,
    val wifiOnly: Boolean = false,
    val randomMode: Boolean = false,
    val verticalBias: Float = 0.5f,
    val lastAppliedKey: String = "",
    val lastAppliedDate: String = "",
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val AUTO_ENABLED = booleanPreferencesKey("auto_enabled")
        val HOUR = intPreferencesKey("hour")
        val MINUTE = intPreferencesKey("minute")
        val TARGET = stringPreferencesKey("target")
        val WIFI_ONLY = booleanPreferencesKey("wifi_only")
        val RANDOM_MODE = booleanPreferencesKey("random_mode")
        val VERTICAL_BIAS = floatPreferencesKey("vertical_bias")
        val LAST_KEY = stringPreferencesKey("last_applied_key")
        val LAST_DATE = stringPreferencesKey("last_applied_date")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            autoChangeEnabled = prefs[Keys.AUTO_ENABLED] ?: false,
            hour = prefs[Keys.HOUR] ?: 7,
            minute = prefs[Keys.MINUTE] ?: 0,
            target = WallpaperTarget.fromPref(prefs[Keys.TARGET]),
            wifiOnly = prefs[Keys.WIFI_ONLY] ?: false,
            randomMode = prefs[Keys.RANDOM_MODE] ?: false,
            verticalBias = prefs[Keys.VERTICAL_BIAS] ?: 0.5f,
            lastAppliedKey = prefs[Keys.LAST_KEY] ?: "",
            lastAppliedDate = prefs[Keys.LAST_DATE] ?: "",
        )
    }

    suspend fun current(): AppSettings = settingsFlow.first()

    suspend fun setAutoEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_ENABLED] = enabled }
    }

    suspend fun setSchedule(hour: Int, minute: Int) {
        context.settingsDataStore.edit {
            it[Keys.HOUR] = hour
            it[Keys.MINUTE] = minute
        }
    }

    suspend fun setTarget(target: WallpaperTarget) {
        context.settingsDataStore.edit { it[Keys.TARGET] = target.prefValue }
    }

    suspend fun setWifiOnly(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.WIFI_ONLY] = enabled }
    }

    suspend fun setRandomMode(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.RANDOM_MODE] = enabled }
    }

    suspend fun setVerticalBias(bias: Float) {
        context.settingsDataStore.edit { it[Keys.VERTICAL_BIAS] = bias }
    }

    suspend fun recordApplied(key: String, date: String) {
        context.settingsDataStore.edit {
            it[Keys.LAST_KEY] = key
            it[Keys.LAST_DATE] = date
        }
    }
}
