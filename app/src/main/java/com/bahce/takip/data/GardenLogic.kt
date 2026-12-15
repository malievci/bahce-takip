package com.bahce.takip.data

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
