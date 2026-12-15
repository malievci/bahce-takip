package com.bahce.takip.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalTime

/** org.json Android'in parçası olduğu için Robolectric ile çalışır. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class WeatherLogicTest {

    @Test
    fun `WMO kodları hava türüne çevrilir`() {
        assertEquals(Weather.ACIK, weatherFromCode(0))
        assertEquals(Weather.ACIK, weatherFromCode(1))
        assertEquals(Weather.BULUTLU, weatherFromCode(3))
        assertEquals(Weather.SISLI, weatherFromCode(45))
        assertEquals(Weather.YAGMUR, weatherFromCode(53))
        assertEquals(Weather.YAGMUR, weatherFromCode(66))
        assertEquals(Weather.YAGMUR, weatherFromCode(81))
        assertEquals(Weather.KAR, weatherFromCode(73))
        assertEquals(Weather.KAR, weatherFromCode(86))
        assertEquals(Weather.FIRTINA, weatherFromCode(95))
        assertEquals(Weather.BULUTLU, weatherFromCode(999))
    }

    @Test
    fun `forecast yanıtından anlık hava okunur`() {
        val json = """
            {"latitude": 38.3, "longitude": 26.75, "timezone": "Europe/Istanbul",
             "current": {"time": "2026-12-15T14:00", "interval": 900,
                         "temperature_2m": 14.6, "weather_code": 61, "is_day": 1}}
        """.trimIndent()
        val w = parseCurrentWeather(json, "Urla, İzmir", fetchedAt = 42)
        assertEquals(CurrentWeather("Urla, İzmir", Weather.YAGMUR, 14.6, true, 42), w)
        assertEquals("15°", w.temperatureText)
        assertEquals("-3°", w.copy(temperature = -2.6).temperatureText)
    }

    @Test
    fun `geocoding sonuçları okunur, sonuç yoksa boş liste`() {
        val json = """
            {"results": [
              {"id": 1, "name": "Urla", "latitude": 38.32, "longitude": 26.76, "country": "Türkiye", "admin1": "İzmir"},
              {"id": 2, "name": "İzmir", "latitude": 38.41, "longitude": 27.13, "country": "Türkiye", "admin1": "İzmir"},
              {"id": 3, "name": "Yer", "latitude": 1.0, "longitude": 2.0}
            ]}
        """.trimIndent()
        val places = parsePlaces(json)
        assertEquals(3, places.size)
        assertEquals("Urla · İzmir, Türkiye", places[0].label)
        assertEquals(WeatherLocation("Urla, İzmir", 38.32, 26.76), places[0].toLocation())
        assertEquals("İzmir", places[1].toLocation().name) // il adı tekrarlanmaz
        assertEquals("Yer", places[2].label)
        assertEquals(emptyList<PlaceResult>(), parsePlaces("""{"generationtime_ms": 0.5}"""))
    }

    @Test
    fun `yenileme saatte bir, konum değişince hemen, konum yoksa hiç`() {
        val loc = WeatherLocation("Urla, İzmir", 38.3, 26.7)
        val w = CurrentWeather(loc.name, Weather.ACIK, 20.0, true, fetchedAt = 1_000_000)
        assertFalse(needsRefresh(w, null, 1_000_000))
        assertTrue(needsRefresh(null, loc, 1_000_000))
        assertFalse(needsRefresh(w, loc, 1_000_000 + WEATHER_REFRESH_MS - 1))
        assertTrue(needsRefresh(w, loc, 1_000_000 + WEATHER_REFRESH_MS))
        assertTrue(needsRefresh(w, loc.copy(name = "Erzurum"), 1_000_000))
    }

    @Test
    fun `eski ya da başka yerin verisi gösterilmez`() {
        val loc = WeatherLocation("Urla, İzmir", 38.3, 26.7)
        val w = CurrentWeather(loc.name, Weather.ACIK, 20.0, true, fetchedAt = 1_000_000)
        assertTrue(isUsable(w, loc, 1_000_000 + WEATHER_MAX_AGE_MS - 1))
        assertFalse(isUsable(w, loc, 1_000_000 + WEATHER_MAX_AGE_MS))
        assertFalse(isUsable(w, loc.copy(name = "Erzurum"), 1_000_000))
        assertFalse(isUsable(w, null, 1_000_000))
    }

    @Test
    fun `gündüz ve gece bilgisi saati düzeltir`() {
        assertEquals(TimeOfDay.AKSAM, timeOfDayWith(LocalTime.of(20, 30), isDay = true)) // yaz akşamı
        assertEquals(TimeOfDay.GECE, timeOfDayWith(LocalTime.of(17, 30), isDay = false)) // kış akşamüstü
        assertEquals(TimeOfDay.SABAH, timeOfDayWith(LocalTime.of(5, 45), isDay = true))
        assertEquals(TimeOfDay.OGLE, timeOfDayWith(LocalTime.of(13, 0), isDay = true))
        assertEquals(TimeOfDay.GECE, timeOfDayWith(LocalTime.of(23, 0), isDay = null))
    }
}
