package com.bahce.takip.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class GardenLogicTest {

    @Test
    fun `bekleyen işi olmayan ya da zamanı gelmemiş bitki sağlıklı`() {
        assertEquals(PlantHealth.SAGLIKLI, plantHealth(null))
        assertEquals(PlantHealth.SAGLIKLI, plantHealth(5))
        assertEquals(PlantHealth.SAGLIKLI, plantHealth(0))
    }

    @Test
    fun `1 günden 7 güne kadar gecikmiş bakım solgun, 8 gün ve üstü kuruyor`() {
        assertEquals(PlantHealth.SOLGUN, plantHealth(-1))
        assertEquals(PlantHealth.SOLGUN, plantHealth(-7))
        assertEquals(PlantHealth.KURUYOR, plantHealth(-8))
        assertEquals(PlantHealth.KURUYOR, plantHealth(-40))
    }

    @Test
    fun `özet harici bitkileri sayar ama solgun saymaz`() {
        val cells = listOf(
            GardenCell(id = 1, gridX = 0, gridY = 0, treeId = 10),
            GardenCell(id = 2, gridX = 1, gridY = 0, treeId = 11),
            GardenCell(id = 3, gridX = 2, gridY = 0, treeId = 12),
            GardenCell(id = 4, gridX = 3, gridY = 0, treeId = null, extraName = "Ortanca")
        )
        val status = mapOf(10L to 3L, 11L to -2L, 12L to -9L)

        assertEquals(GardenSummary(plants = 4, wilting = 1, drying = 1), gardenSummary(cells, status))
    }

    // ---- bakım durumu ve canlanma ----

    private val today = LocalDate.of(2026, 6, 10)

    private fun rec(id: Long, treeId: Long, type: String, date: String, next: String?) =
        MaintenanceRecord(id = id, treeId = treeId, type = type, date = date, nextDueDate = next)

    @Test
    fun `durum her bitkinin en yakın bekleyen işidir, yeni kayıt eskisini geçersiz kılar`() {
        val records = listOf(
            rec(1, 1, "SULAMA", "2026-06-01", "2026-06-05"), // 5 gün gecikmiş...
            rec(2, 1, "SULAMA", "2026-06-09", "2026-06-16"), // ...ama yeni sulama yapıldı
            rec(3, 1, "BUDAMA", "2026-05-01", "2026-06-13"),
            rec(4, 2, "GUBRE", "2026-05-01", "2026-06-07"),
            rec(5, 3, "SULAMA", "2026-06-01", null)
        )
        assertEquals(mapOf(1L to 3L, 2L to -3L), dueStatus(records, today))
    }

    @Test
    fun `yalnızca solgun ya da kuruyan halden sağlıklıya dönen bitki canlanmış sayılır`() {
        val before = mapOf(
            1L to PlantHealth.SOLGUN, 2L to PlantHealth.KURUYOR,
            3L to PlantHealth.SAGLIKLI, 4L to PlantHealth.SOLGUN
        )
        val now = mapOf(
            1L to PlantHealth.SAGLIKLI, 2L to PlantHealth.SAGLIKLI,
            3L to PlantHealth.SAGLIKLI, 4L to PlantHealth.KURUYOR,
            5L to PlantHealth.SAGLIKLI // bahçeye yeni dikildi
        )
        assertEquals(setOf(1L, 2L), revivedTrees(before, now))
    }

    // ---- mevsim, günün saati, hava ----

    @Test
    fun `mevsimler kuzey yarımküreye göre`() {
        assertEquals(Season.KIS, seasonOf(LocalDate.of(2026, 2, 28)))
        assertEquals(Season.ILKBAHAR, seasonOf(LocalDate.of(2026, 3, 1)))
        assertEquals(Season.YAZ, seasonOf(LocalDate.of(2026, 8, 31)))
        assertEquals(Season.SONBAHAR, seasonOf(LocalDate.of(2026, 11, 30)))
        assertEquals(Season.KIS, seasonOf(LocalDate.of(2026, 12, 1)))
    }

    @Test
    fun `günün saati sınırları`() {
        assertEquals(TimeOfDay.GECE, timeOfDayOf(LocalTime.of(5, 59)))
        assertEquals(TimeOfDay.SABAH, timeOfDayOf(LocalTime.of(6, 0)))
        assertEquals(TimeOfDay.OGLE, timeOfDayOf(LocalTime.of(11, 0)))
        assertEquals(TimeOfDay.AKSAM, timeOfDayOf(LocalTime.of(17, 0)))
        assertEquals(TimeOfDay.AKSAM, timeOfDayOf(LocalTime.of(19, 59)))
        assertEquals(TimeOfDay.GECE, timeOfDayOf(LocalTime.of(20, 0)))
    }

    @Test
    fun `hava aynı gün hep aynı, kar yalnızca kışın, yağışlı gün az`() {
        val year = (0L until 365L).map { LocalDate.of(2026, 1, 1).plusDays(it) }
        year.forEach { d ->
            assertEquals(weatherOf(d), weatherOf(d))
            if (weatherOf(d) == Weather.KAR) assertEquals(Season.KIS, seasonOf(d))
            if (seasonOf(d) == Season.KIS) assertNotEquals(Weather.YAGMUR, weatherOf(d))
        }
        val wet = year.count { weatherOf(it) != Weather.ACIK }
        assertTrue("yağışlı gün sayısı: $wet", wet in 60..100)
    }
}
