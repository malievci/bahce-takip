package com.bahce.takip.data

import org.json.JSONObject
import java.time.LocalTime
import kotlin.math.roundToInt

/** Ayarlardan seçilen yer: ad (örn. "Urla, İzmir") ve koordinat. */
data class WeatherLocation(val name: String, val latitude: Double, val longitude: Double)

/** Konum aramasında bulunan yer. [label] listede gösterilir: "Urla · İzmir, Türkiye". */
data class PlaceResult(val name: String, val region: String?, val country: String?, val latitude: Double, val longitude: Double) {
    val label: String get() = listOfNotNull(region, country).joinToString(", ").let { if (it.isBlank()) name else "$name · $it" }

    /** Kaydedilen ad: yer adı ve varsa il/bölge ("Urla, İzmir"). */
    fun toLocation() = WeatherLocation(
        name = listOfNotNull(name, region?.takeIf { it != name }).joinToString(", "),
        latitude = latitude,
        longitude = longitude
    )
}

/** Seçili yerin son alınan hava durumu. [fetchedAt] epoch milisaniye. */
data class CurrentWeather(
    val locationName: String,
    val weather: Weather,
    val temperature: Double,
    val isDay: Boolean,
    val fetchedAt: Long
) {
    /** "18°" (yuvarlanmış, eksi sıcaklıkta "-3°"). */
    val temperatureText: String get() = "${temperature.roundToInt()}°"
}

/** Hava verisi en fazla bu sıklıkta yenilenir. */
const val WEATHER_REFRESH_MS = 60 * 60 * 1000L

/** Bu süreden eski hava verisi gösterilmez (bahçe süs amaçlı havaya döner, ana sayfa özeti gizlenir). */
const val WEATHER_MAX_AGE_MS = 6 * 60 * 60 * 1000L

fun needsRefresh(cached: CurrentWeather?, location: WeatherLocation?, now: Long): Boolean =
    location != null && (cached == null || cached.locationName != location.name || now - cached.fetchedAt >= WEATHER_REFRESH_MS)

fun isUsable(cached: CurrentWeather?, location: WeatherLocation?, now: Long): Boolean =
    cached != null && location != null && cached.locationName == location.name &&
        now - cached.fetchedAt in 0 until WEATHER_MAX_AGE_MS

/**
 * WMO hava kodunu uygulamanın hava türüne çevirir (Open-Meteo "weather_code").
 * 0-1 açık, 2-3 bulutlu, 45/48 sis, çisenti/yağmur/sağanak yağmur, kar ve kar sağanağı kar, 95-99 fırtına.
 */
fun weatherFromCode(code: Int): Weather = when (code) {
    0, 1 -> Weather.ACIK
    2, 3 -> Weather.BULUTLU
    45, 48 -> Weather.SISLI
    in 51..67, in 80..82 -> Weather.YAGMUR
    in 71..77, 85, 86 -> Weather.KAR
    in 95..99 -> Weather.FIRTINA
    else -> Weather.BULUTLU
}

/** Open-Meteo forecast yanıtındaki "current" bölümünü okur. */
fun parseCurrentWeather(json: String, locationName: String, fetchedAt: Long): CurrentWeather {
    val current = JSONObject(json).getJSONObject("current")
    return CurrentWeather(
        locationName = locationName,
        weather = weatherFromCode(current.getInt("weather_code")),
        temperature = current.getDouble("temperature_2m"),
        isDay = current.optInt("is_day", 1) == 1,
        fetchedAt = fetchedAt
    )
}

/** Open-Meteo geocoding yanıtındaki yerleri okur; sonuç yoksa boş liste. */
fun parsePlaces(json: String): List<PlaceResult> {
    val results = JSONObject(json).optJSONArray("results") ?: return emptyList()
    return (0 until results.length()).map { i ->
        val o = results.getJSONObject(i)
        PlaceResult(
            name = o.getString("name"),
            region = o.optString("admin1").takeIf { it.isNotBlank() },
            country = o.optString("country").takeIf { it.isNotBlank() },
            latitude = o.getDouble("latitude"),
            longitude = o.getDouble("longitude")
        )
    }
}

/**
 * Günün saati, gerçek gündüz/gece bilgisiyle düzeltilir: saat "gece" dese de hava servisi hâlâ
 * gündüz diyorsa (yaz akşamları) akşam sayılır; saat gündüz dese de servis gece diyorsa
 * (kış akşamüstü) gece sayılır.
 */
fun timeOfDayWith(time: LocalTime, isDay: Boolean?): TimeOfDay {
    val byClock = timeOfDayOf(time)
    return when {
        isDay == null -> byClock
        !isDay -> TimeOfDay.GECE
        byClock == TimeOfDay.GECE -> if (time.hour < 12) TimeOfDay.SABAH else TimeOfDay.AKSAM
        else -> byClock
    }
}
