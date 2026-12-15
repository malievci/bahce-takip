package com.bahce.takip.data

import org.junit.Assert.assertEquals
import org.junit.Test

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
}
