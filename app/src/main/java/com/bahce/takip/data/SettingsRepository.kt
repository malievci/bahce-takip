package com.bahce.takip.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

data class ReminderSettings(
    val enabled: Boolean = true,
    val hour: Int = 9,
    val minute: Int = 0
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val ENABLED = booleanPreferencesKey("notifications_enabled")
        val HOUR = intPreferencesKey("notification_hour")
        val MINUTE = intPreferencesKey("notification_minute")
        val PERMISSION_ASKED = booleanPreferencesKey("notification_permission_asked")
        val GARDEN_ANIMATIONS = booleanPreferencesKey("garden_animations")
        val LOC_NAME = stringPreferencesKey("weather_location_name")
        val LOC_LAT = doublePreferencesKey("weather_location_lat")
        val LOC_LON = doublePreferencesKey("weather_location_lon")
        val W_LOCATION = stringPreferencesKey("weather_cache_location")
        val W_KIND = stringPreferencesKey("weather_cache_kind")
        val W_TEMP = doublePreferencesKey("weather_cache_temp")
        val W_DAY = booleanPreferencesKey("weather_cache_day")
        val W_AT = longPreferencesKey("weather_cache_at")
    }

    val settings: Flow<ReminderSettings> = context.dataStore.data.map { p ->
        ReminderSettings(
            enabled = p[Keys.ENABLED] ?: true,
            hour = p[Keys.HOUR] ?: 9,
            minute = p[Keys.MINUTE] ?: 0
        )
    }

    suspend fun get(): ReminderSettings = settings.first()

    suspend fun setEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ENABLED] = enabled }
    }

    suspend fun setTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.HOUR] = hour
            it[Keys.MINUTE] = minute
        }
    }

    /**
     * Animasyonlar: Bahçe Oyunu (sallanma, hava, ateş böcekleri) ve ana sayfadaki hava animasyonu.
     * Varsayılan açık. Yedeğe yazılmaz. (Anahtar adı geriye uyum için değişmedi.)
     */
    val gardenAnimations: Flow<Boolean> = context.dataStore.data.map { it[Keys.GARDEN_ANIMATIONS] ?: true }

    suspend fun setGardenAnimations(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GARDEN_ANIMATIONS] = enabled }
    }

    /** Hava durumu için seçilen yer (Ayarlar). Girilmemişse null; o zaman hiç istek yapılmaz. */
    val weatherLocation: Flow<WeatherLocation?> = context.dataStore.data.map { p ->
        val name = p[Keys.LOC_NAME]
        val lat = p[Keys.LOC_LAT]
        val lon = p[Keys.LOC_LON]
        if (name != null && lat != null && lon != null) WeatherLocation(name, lat, lon) else null
    }

    suspend fun setWeatherLocation(location: WeatherLocation?) {
        context.dataStore.edit {
            if (location == null) {
                it.remove(Keys.LOC_NAME)
                it.remove(Keys.LOC_LAT)
                it.remove(Keys.LOC_LON)
                listOf(Keys.W_LOCATION, Keys.W_KIND).forEach { k -> it.remove(k) }
                it.remove(Keys.W_TEMP)
                it.remove(Keys.W_DAY)
                it.remove(Keys.W_AT)
            } else {
                it[Keys.LOC_NAME] = location.name
                it[Keys.LOC_LAT] = location.latitude
                it[Keys.LOC_LON] = location.longitude
            }
        }
    }

    /** Son alınan hava durumu (önbellek). */
    val cachedWeather: Flow<CurrentWeather?> = context.dataStore.data.map { p ->
        val loc = p[Keys.W_LOCATION]
        val kind = p[Keys.W_KIND]?.let { k -> Weather.entries.firstOrNull { it.name == k } }
        val temp = p[Keys.W_TEMP]
        val at = p[Keys.W_AT]
        if (loc != null && kind != null && temp != null && at != null) {
            CurrentWeather(loc, kind, temp, p[Keys.W_DAY] ?: true, at)
        } else {
            null
        }
    }

    suspend fun setCachedWeather(w: CurrentWeather) {
        context.dataStore.edit {
            it[Keys.W_LOCATION] = w.locationName
            it[Keys.W_KIND] = w.weather.name
            it[Keys.W_TEMP] = w.temperature
            it[Keys.W_DAY] = w.isDay
            it[Keys.W_AT] = w.fetchedAt
        }
    }

    /** Bildirim izni açıklaması daha önce gösterildi mi? */
    suspend fun permissionAsked(): Boolean =
        context.dataStore.data.first()[Keys.PERMISSION_ASKED] ?: false

    suspend fun markPermissionAsked() {
        context.dataStore.edit { it[Keys.PERMISSION_ASKED] = true }
    }
}
