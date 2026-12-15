package com.bahce.takip.data

import java.time.LocalDate
import java.time.LocalTime

/** Bahçe oyununda bir bitkinin görünümü: bakım gecikmesine göre. */
enum class PlantHealth { SAGLIKLI, SOLGUN, KURUYOR }

/** Bakım bu kadar gün gecikince bitki solgun görünür. */
const val WILT_AFTER_DAYS = 1L

/** Bakım bu kadar gün gecikince bitki kuruyor görünür. */
const val DRY_AFTER_DAYS = 8L

/**
 * [daysUntilDue]: en yakın bekleyen işe kalan gün (negatif = gecikmiş), null = bekleyen iş yok.
 * Harici bitkiler için null verilir: hiçbir zaman solmazlar.
 */
fun plantHealth(daysUntilDue: Long?): PlantHealth {
    val overdue = -(daysUntilDue ?: 0L)
    return when {
        overdue >= DRY_AFTER_DAYS -> PlantHealth.KURUYOR
        overdue >= WILT_AFTER_DAYS -> PlantHealth.SOLGUN
        else -> PlantHealth.SAGLIKLI
    }
}

/** Bahçe özeti: yerleşik bitki sayısı, solgun ve kuruyan gerçek bitkiler. */
data class GardenSummary(val plants: Int, val wilting: Int, val drying: Int)

/** [status]: bitki id -> en yakın bekleyen işe kalan gün. Harici bitkiler sayılır ama hiç solmaz. */
fun gardenSummary(cells: List<GardenCell>, status: Map<Long, Long>): GardenSummary {
    val health = cells.map { c -> plantHealth(c.treeId?.let { status[it] }) }
    return GardenSummary(
        plants = cells.size,
        wilting = health.count { it == PlantHealth.SOLGUN },
        drying = health.count { it == PlantHealth.KURUYOR }
    )
}

// ---- Bakım durumu ----

/**
 * Bitki id -> en yakın bekleyen işe kalan gün (negatif = gecikmiş). Yalnızca bekleyen işi olanlar.
 * Bahçe oyununda solma ve canlanma bu değere göre hesaplanır.
 */
fun dueStatus(records: List<MaintenanceRecord>, today: LocalDate = LocalDate.now()): Map<Long, Long> =
    records.groupBy { it.treeId }.mapNotNull { (treeId, rs) ->
        activeDueRecords(rs)
            .mapNotNull { r -> r.nextDueDate?.let { daysUntil(it, today) } }
            .minOrNull()
            ?.let { treeId to it }
    }.toMap()

/** Önceki görünümde solgun ya da kuruyan olup şimdi sağlıklı olan bitkiler (bakım yapılmış). */
fun revivedTrees(previous: Map<Long, PlantHealth>, current: Map<Long, PlantHealth>): Set<Long> =
    current.filter { (id, health) ->
        val before = previous[id]
        health == PlantHealth.SAGLIKLI && before != null && before != PlantHealth.SAGLIKLI
    }.keys

// ---- Mevsim, günün saati ve hava (yalnızca görünüm) ----

enum class Season(val label: String) { ILKBAHAR("İlkbahar"), YAZ("Yaz"), SONBAHAR("Sonbahar"), KIS("Kış") }

/** Kuzey yarımküre mevsimleri: Mart-Mayıs ilkbahar, Haziran-Ağustos yaz, Eylül-Kasım sonbahar. */
fun seasonOf(date: LocalDate): Season = when (date.monthValue) {
    3, 4, 5 -> Season.ILKBAHAR
    6, 7, 8 -> Season.YAZ
    9, 10, 11 -> Season.SONBAHAR
    else -> Season.KIS
}

enum class TimeOfDay(val label: String) { SABAH("Sabah"), OGLE("Öğle"), AKSAM("Akşam"), GECE("Gece") }

/** 06-10 sabah, 11-16 öğle, 17-19 akşam, 20-05 gece. */
fun timeOfDayOf(time: LocalTime): TimeOfDay = when (time.hour) {
    in 6..10 -> TimeOfDay.SABAH
    in 11..16 -> TimeOfDay.OGLE
    in 17..19 -> TimeOfDay.AKSAM
    else -> TimeOfDay.GECE
}

/**
 * Hava türü. [label] bahçe etiketinde gösterilir (açık havada etiket yok), [description] ana sayfada.
 */
enum class Weather(val label: String?, val description: String) {
    ACIK(null, "Açık"),
    BULUTLU("Bulutlu", "Bulutlu"),
    SISLI("Sisli", "Sisli"),
    YAGMUR("Yağmurlu", "Yağmurlu"),
    KAR("Karlı", "Karlı"),
    FIRTINA("Fırtınalı", "Fırtınalı");

    /** Yağmur damlaları çizilecek mi (yağmur ve fırtına). */
    val rainy: Boolean get() = this == YAGMUR || this == FIRTINA
}

/**
 * Süs amaçlı günlük hava: gerçek hava durumu değildir, tarihe göre sabittir (aynı gün hep aynı).
 * Her 10 günün 2'sinde yağış olur, kışın 3'ünde; kışın yağış kar, diğer mevsimlerde yağmurdur.
 */
fun weatherOf(date: LocalDate): Weather {
    val roll = Math.floorMod(date.toEpochDay() * 7L, 10L).toInt()
    val winter = seasonOf(date) == Season.KIS
    return when {
        roll < 2 -> if (winter) Weather.KAR else Weather.YAGMUR
        roll < 3 && winter -> Weather.KAR
        else -> Weather.ACIK
    }
}
