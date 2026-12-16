package com.bahce.takip.data

import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryLogicTest {

    private fun tree(id: Long, name: String, type: String, speciesId: Long? = null) =
        Tree(id = id, name = name, type = type, plantingDate = null, coverPhotoPath = null, speciesId = speciesId)

    @Test
    fun ayniTurBirArada_belirtilmeyenSonda() {
        val groups = speciesGroups(
            listOf(
                tree(1, "Kapı zeytini", "Zeytin", 1),
                tree(2, "Bodur elma", "Elma", 2),
                tree(3, "Bahçe zeytini", "Zeytin", 1),
                tree(4, "Fidan", "")
            )
        )
        assertEquals(listOf("Elma", "Zeytin", UNSPECIFIED_SPECIES), groups.map { it.label })
        assertEquals(listOf("Bahçe zeytini", "Kapı zeytini"), groups[1].trees.map { it.name })
    }

    @Test
    fun turKaydiYoksaAdaGore_turkceHarfFarkiGozetilmez() {
        val groups = speciesGroups(
            listOf(tree(1, "A", "İncir"), tree(2, "B", "incir "), tree(3, "C", "Ihlamur"))
        )
        assertEquals(2, groups.size)
        assertEquals(2, groups.first { it.label.startsWith("İ") }.trees.size)
    }

    @Test
    fun istatistik() {
        val trees = listOf(tree(1, "A", "Zeytin", 1), tree(2, "B", "Zeytin", 1), tree(3, "C", ""))
        val s = categoryStats(trees, mapOf(1L to -2L, 2L to 0L))
        assertEquals(CategoryStats(plants = 3, species = 1, overdue = 1, today = 1), s)
    }
}
