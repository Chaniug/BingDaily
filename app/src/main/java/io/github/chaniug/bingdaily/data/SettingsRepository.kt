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

/** 自动换壁纸任务对设置的最小依赖，便于纯 JVM 单元测试 */
interface AppSettingsStore {
    suspend fun current(): AppSettings
    suspend fun recordApplied(key: String, date: String)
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
    val selectedSource: SourceId = SourceId.BING,
    val nasaCategory: String = WallpaperCategories.ALL,
    val unsplashCategory: String = WallpaperCategories.ALL,
) {
    /** 必应始终为完整分类；其余图源各自记忆当前细节分类 */
    fun categoryFor(source: SourceId): String = when (source) {
        SourceId.BING -> WallpaperCategories.ALL
        SourceId.NASA -> nasaCategory
        SourceId.UNSPLASH -> unsplashCategory
    }
}

class SettingsRepository(private val context: Context) : AppSettingsStore {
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
        val SELECTED_SOURCE = stringPreferencesKey("selected_source")
        val NASA_CATEGORY = stringPreferencesKey("nasa_category")
        val UNSPLASH_CATEGORY = stringPreferencesKey("unsplash_category")
        val LAST_PALETTE = stringPreferencesKey("last_palette")
    }

    /** 上次取色结果持久化（"imageKey|accent|muted|dominant"，ARGB 十进制逗号分隔），启动首帧直接应用避免闪变 */
    fun lastPaletteFlow(): Flow<String?> = context.settingsDataStore.data.map { it[Keys.LAST_PALETTE] }

    suspend fun saveLastPalette(payload: String) {
        context.settingsDataStore.edit { it[Keys.LAST_PALETTE] = payload }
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
            selectedSource = SourceId.fromPref(prefs[Keys.SELECTED_SOURCE]),
            nasaCategory = prefs[Keys.NASA_CATEGORY]
                ?.takeIf { it in WallpaperCategories.categoriesFor(SourceId.NASA) }
                ?: WallpaperCategories.ALL,
            unsplashCategory = prefs[Keys.UNSPLASH_CATEGORY]
                ?.takeIf { it in WallpaperCategories.categoriesFor(SourceId.UNSPLASH) }
                ?: WallpaperCategories.ALL,
        )
    }

    override suspend fun current(): AppSettings = settingsFlow.first()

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

    suspend fun setSelectedSource(source: SourceId) {
        context.settingsDataStore.edit { it[Keys.SELECTED_SOURCE] = source.prefValue }
    }

    suspend fun setCategory(source: SourceId, category: String) {
        if (source == SourceId.BING) return // 每日必应壁纸保持完整分类，不接受细分
        val allowed = WallpaperCategories.categoriesFor(source)
        if (category !in allowed) return
        context.settingsDataStore.edit {
            when (source) {
                SourceId.NASA -> it[Keys.NASA_CATEGORY] = category
                SourceId.UNSPLASH -> it[Keys.UNSPLASH_CATEGORY] = category
                SourceId.BING -> Unit
            }
        }
    }

    override suspend fun recordApplied(key: String, date: String) {
        context.settingsDataStore.edit {
            it[Keys.LAST_KEY] = key
            it[Keys.LAST_DATE] = date
        }
    }
}
