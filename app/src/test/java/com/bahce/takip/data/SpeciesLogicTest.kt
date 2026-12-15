package com.bahce.takip.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SpeciesLogicTest {

    @Test
    fun `addInterval birimlere göre ekler`() {
        val start = LocalDate.of(2026, 3, 10)
        assertEquals(LocalDate.of(2026, 3, 13), addInterval(start, 3, IntervalUnit.DAY.name))
        assertEquals(LocalDate.of(2026, 3, 24), addInterval(start, 2, IntervalUnit.WEEK.name))
        assertEquals(LocalDate.of(2026, 6, 10), addInterval(start, 3, IntervalUnit.MONTH.name))
        assertEquals(LocalDate.of(2027, 3, 10), addInterval(start, 1, IntervalUnit.YEAR.name))
    }

    @Test
    fun `ay sonundan bir ay sonrası ayın son gününe düşer`() {
        assertEquals(
            LocalDate.of(2026, 2, 28),
            addInterval(LocalDate.of(2026, 1, 31), 1, IntervalUnit.MONTH.name)
        )
    }

    @Test
    fun `bilinmeyen birim gün kabul edilir`() {
        assertEquals(
            LocalDate.of(2026, 1, 6),
            addInterval(LocalDate.of(2026, 1, 1), 5, "YOK")
        )
    }

    @Test
    fun `intervalText okunur metin üretir`() {
        val task = SpeciesTask(speciesId = 1, type = "BUDAMA", intervalValue = 2, intervalUnit = "WEEK")
        assertEquals("her 2 hafta", intervalText(task))
    }

    @Test
    fun `tür adı Latince adla birlikte gösterilir`() {
        assertEquals("Zeytin (Olea europaea)", speciesDisplayName(Species(name = "Zeytin", latinName = "Olea europaea")))
        assertEquals("Zeytin", speciesDisplayName(Species(name = "Zeytin", latinName = " ")))
    }

    // ---- Katalog araması ----

    @Test
    fun `arama Türkçe karakterleri ve büyük harfi yok sayar`() {
        assertEquals("Soğan", SpeciesCatalog.search("sogan").first().name)
        assertEquals("İncir", SpeciesCatalog.search("INCIR").first().name)
        assertEquals("Şeftali", SpeciesCatalog.search("seftali").first().name)
    }

    @Test
    fun `arama Latince adda da çalışır`() {
        assertTrue(SpeciesCatalog.search("olea").any { it.name == "Zeytin" })
    }

    @Test
    fun `iki harften kısa arama sonuç vermez ve sonuç sayısı sınırlıdır`() {
        assertTrue(SpeciesCatalog.search("a").isEmpty())
        assertTrue(SpeciesCatalog.search("  ").isEmpty())
        assertTrue(SpeciesCatalog.search("an", limit = 3).size <= 3)
    }

    @Test
    fun `katalogda aynı Türkçe ad iki kez yok`() {
        val names = SpeciesCatalog.entries.map { it.name.lowercase() }
        assertEquals(names.size, names.toSet().size)
    }
}
