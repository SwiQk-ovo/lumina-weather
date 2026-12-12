package com.lumina.weather.core.repo

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.lumina.weather.BuildConfig
import com.lumina.weather.core.model.AppSettings
import com.lumina.weather.core.model.GlassLevel
import com.lumina.weather.core.model.MotionLevel
import com.lumina.weather.core.model.Place
import com.lumina.weather.core.model.PrecipUnit
import com.lumina.weather.core.model.TempUnit
import com.lumina.weather.core.model.ThemeMode
import com.lumina.weather.core.model.WindUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

private val Context.luminaDataStore by preferencesDataStore(name = "lumina_settings")

class SettingsRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    private object Keys {
        val theme = stringPreferencesKey("theme")
        val temp = stringPreferencesKey("temp_unit")
        val wind = stringPreferencesKey("wind_unit")
        val precip = stringPreferencesKey("precip_unit")
        val glass = stringPreferencesKey("glass_level")
        val motion = stringPreferencesKey("motion_level")
        val autoUpdate = booleanPreferencesKey("auto_update")
        val autoTheme = booleanPreferencesKey("auto_theme")
        val locationAsked = booleanPreferencesKey("location_asked")
        val updateUrl = stringPreferencesKey("update_url")
        val lastCheck = longPreferencesKey("last_update_check")
        val themePack = stringPreferencesKey("theme_pack")
        val cities = stringPreferencesKey("cities")
        val selected = stringPreferencesKey("selected_place")
    }

    private val defaultUpdateUrl: String
        get() = if (BuildConfig.GITHUB_REPO.isNotBlank()) {
            "https://github.com/${BuildConfig.GITHUB_REPO}/releases/latest/download/version.json"
        } else {
            ""
        }

    val settings: Flow<AppSettings> = context.luminaDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { it.toSettings() }
        .distinctUntilChanged()

    val cities: Flow<List<Place>> = context.luminaDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs ->
            prefs[Keys.cities]?.let { raw ->
                runCatching {
                    json.decodeFromString(ListSerializer(Place.serializer()), raw)
                }.getOrNull()
            } ?: emptyList()
        }
        .distinctUntilChanged()

    val selectedPlace: Flow<Place?> = context.luminaDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs ->
            prefs[Keys.selected]?.let { raw ->
                runCatching { json.decodeFromString(Place.serializer(), raw) }.getOrNull()
            }
        }
        .distinctUntilChanged()

    suspend fun setThemeMode(value: ThemeMode) = edit(Keys.theme, value.name)

    suspend fun setTempUnit(value: TempUnit) = edit(Keys.temp, value.name)

    suspend fun setWindUnit(value: WindUnit) = edit(Keys.wind, value.name)

    suspend fun setPrecipUnit(value: PrecipUnit) = edit(Keys.precip, value.name)

    suspend fun setGlassLevel(value: GlassLevel) = edit(Keys.glass, value.name)

    suspend fun setMotionLevel(value: MotionLevel) = edit(Keys.motion, value.name)

    suspend fun setAutoUpdate(value: Boolean) {
        context.luminaDataStore.edit { it[Keys.autoUpdate] = value }
    }

    suspend fun setAutoTheme(value: Boolean) {
        context.luminaDataStore.edit { it[Keys.autoTheme] = value }
    }

    suspend fun setLocationAsked(value: Boolean) {
        context.luminaDataStore.edit { it[Keys.locationAsked] = value }
    }

    suspend fun setUpdateUrl(value: String) = edit(Keys.updateUrl, value)

    suspend fun setLastUpdateCheck(value: Long) {
        context.luminaDataStore.edit { it[Keys.lastCheck] = value }
    }

    suspend fun setThemePackJson(value: String?) {
        context.luminaDataStore.edit { prefs ->
            if (value.isNullOrBlank()) prefs.remove(Keys.themePack) else prefs[Keys.themePack] = value
        }
    }

    suspend fun saveCities(value: List<Place>) {
        val raw = json.encodeToString(ListSerializer(Place.serializer()), value)
        context.luminaDataStore.edit { it[Keys.cities] = raw }
    }

    suspend fun saveSelected(place: Place) {
        val raw = json.encodeToString(Place.serializer(), place)
        context.luminaDataStore.edit { it[Keys.selected] = raw }
    }

    private suspend fun edit(key: Preferences.Key<String>, value: String) {
        context.luminaDataStore.edit { it[key] = value }
    }

    private fun Preferences.toSettings(): AppSettings = AppSettings(
        themeMode = this[Keys.theme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
        tempUnit = this[Keys.temp]?.let { runCatching { TempUnit.valueOf(it) }.getOrNull() } ?: TempUnit.C,
        windUnit = this[Keys.wind]?.let { runCatching { WindUnit.valueOf(it) }.getOrNull() } ?: WindUnit.KMH,
        precipUnit = this[Keys.precip]?.let { runCatching { PrecipUnit.valueOf(it) }.getOrNull() } ?: PrecipUnit.MM,
        glassLevel = this[Keys.glass]?.let { runCatching { GlassLevel.valueOf(it) }.getOrNull() } ?: GlassLevel.FULL,
        motionLevel = this[Keys.motion]?.let { runCatching { MotionLevel.valueOf(it) }.getOrNull() } ?: MotionLevel.FULL,
        autoCheckUpdate = this[Keys.autoUpdate] ?: true,
        autoCheckTheme = this[Keys.autoTheme] ?: true,
        locationAsked = this[Keys.locationAsked] ?: false,
        updateUrl = this[Keys.updateUrl] ?: defaultUpdateUrl,
        lastUpdateCheck = this[Keys.lastCheck] ?: 0L,
        themePackJson = this[Keys.themePack]
    )
}
