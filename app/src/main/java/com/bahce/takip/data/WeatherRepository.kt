package com.bahce.takip.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/**
 * Ayarlardaki konum için hava durumu. Veri Open-Meteo'dan alınır (anahtar gerekmez); yalnızca
 * seçilen yerin koordinatı gönderilir. Son yanıt telefonda saklanır, en fazla saatte bir yenilenir.
 * Konum girilmemişse hiçbir istek yapılmaz.
 */
class WeatherRepository(private val settings: SettingsRepository) {

    val location: Flow<WeatherLocation?> = settings.weatherLocation
    val cached: Flow<CurrentWeather?> = settings.cachedWeather

    private val mutex = Mutex()

    /** Gerekirse (ya da [force] ile) hava durumunu yeniler. Hata olursa eski veri kalır. */
    suspend fun refresh(force: Boolean = false) = mutex.withLock {
        val loc = settings.weatherLocation.first() ?: return@withLock
        val now = System.currentTimeMillis()
        if (!force && !needsRefresh(settings.cachedWeather.first(), loc, now)) return@withLock
        try {
            val url = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=${coord(loc.latitude)}&longitude=${coord(loc.longitude)}" +
                "&current=temperature_2m,weather_code,is_day&timezone=auto"
            settings.setCachedWeather(parseCurrentWeather(get(url), loc.name, now))
        } catch (e: Exception) {
            Log.w(TAG, "Hava durumu alınamadı", e)
        }
    }

    /** Yer adına göre arama (Türkçe sonuçlar). İnternet yoksa hata fırlatır. */
    suspend fun searchPlaces(query: String): List<PlaceResult> {
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        return parsePlaces(get("https://geocoding-api.open-meteo.com/v1/search?name=$q&count=8&language=tr&format=json"))
    }

    suspend fun setLocation(location: WeatherLocation?) {
        settings.setWeatherLocation(location)
        if (location != null) refresh(force = true)
    }

    private suspend fun get(url: String): String = withContext(Dispatchers.IO) {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            conn.setRequestProperty("User-Agent", "BahceTakip-Android")
            val code = conn.responseCode
            if (code !in 200..299) throw java.io.IOException("HTTP $code")
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    /** Koordinat 2 basamağa yuvarlanır (~1 km): hava için yeterli, gönderilen konum daha az kesin. */
    private fun coord(v: Double) = String.format(Locale.US, "%.2f", v)

    private companion object {
        const val TAG = "WeatherRepository"
    }
}
