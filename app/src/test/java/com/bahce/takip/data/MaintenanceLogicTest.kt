package com.bahce.takip.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MaintenanceLogicTest {

    private fun record(
        id: Long,
        type: MaintenanceType,
        date: String,
        next: String?,
        product: String? = null
    ) = MaintenanceRecord(
        id = id,
        treeId = 1L,
        type = type.name,
        productName = product,
        date = date,
        nextDueDate = next,
        createdAt = 0L
    )

    // ---- activeDueRecords ----

    @Test
    fun `aynı türde en son kayıt geçerlidir`() {
        val old = record(1, MaintenanceType.GUBRELEME, "2026-01-01", "2026-02-01")
        val newer = record(2, MaintenanceType.GUBRELEME, "2026-02-01", "2026-03-01")

        val active = activeDueRecords(listOf(old, newer))

        assertEquals(listOf(newer), active)
    }

    @Test
    fun `en son kaydın sonraki tarihi yoksa bekleyen iş yoktur`() {
        val old = record(1, MaintenanceType.BUDAMA, "2026-01-01", "2026-02-01")
        val newer = record(2, MaintenanceType.BUDAMA, "2026-02-01", null)

        assertTrue(activeDueRecords(listOf(old, newer)).isEmpty())
    }

    @Test
    fun `aynı tarihte daha büyük id kazanır`() {
        val a = record(5, MaintenanceType.SULAMA, "2026-01-01", "2026-01-08")
        val b = record(9, MaintenanceType.SULAMA, "2026-01-01", "2026-01-15")

        assertEquals(listOf(b), activeDueRecords(listOf(b, a)))
    }

    @Test
    fun `farklı türler ayrı ayrı izlenir`() {
        val ilac = record(1, MaintenanceType.ILACLAMA, "2026-01-01", "2026-02-01")
        val gubre = record(2, MaintenanceType.GUBRELEME, "2026-01-05", "2026-03-01")

        assertEquals(setOf(ilac, gubre), activeDueRecords(listOf(ilac, gubre)).toSet())
    }

    @Test
    fun `Diğer kayıtlar ürün adına göre (büyük-küçük harf ve boşluk yok sayılarak) gruplanır`() {
        val a = record(1, MaintenanceType.DIGER, "2026-01-01", "2026-02-01", product = "Bordo bulamacı")
        val aNewer = record(2, MaintenanceType.DIGER, "2026-01-10", "2026-02-10", product = " BORDO bulamacı ")
        val b = record(3, MaintenanceType.DIGER, "2026-01-01", "2026-04-01", product = "Kireç")

        assertEquals(setOf(aNewer, b), activeDueRecords(listOf(a, aNewer, b)).toSet())
    }

    // ---- daysUntil / displayName ----

    @Test
    fun `daysUntil saat bilgisini yok sayar ve geçmiş için negatif döner`() {
        val today = LocalDate.of(2026, 12, 15)
        assertEquals(0L, daysUntil("2026-12-15", today))
        assertEquals(1L, daysUntil("2026-12-16T09:30:00", today))
        assertEquals(-3L, daysUntil("2026-12-12", today))
    }

    @Test
    fun `displayName Diğer için ürün adını ekler`() {
        assertEquals("Budama", displayName(record(1, MaintenanceType.BUDAMA, "2026-01-01", null)))
        assertEquals(
            "Diğer: Kireç",
            displayName(record(1, MaintenanceType.DIGER, "2026-01-01", null, product = " Kireç "))
        )
        assertEquals("Diğer", displayName(record(1, MaintenanceType.DIGER, "2026-01-01", null)))
    }

    @Test
    fun `bilinmeyen tür Diğer kabul edilir`() {
        assertEquals(MaintenanceType.DIGER, MaintenanceType.from("YOK_BOYLE_BIR_TUR"))
    }

    // ---- completedCopy ("Yapıldı") ----

    @Test
    fun `Yapıldı aynı aralıkla bugünden yeni kayıt üretir`() {
        val old = record(7, MaintenanceType.GUBRELEME, "2026-11-01", "2026-11-22").copy(note = "eski not")
        val today = LocalDate.of(2026, 12, 15)

        val next = completedCopy(old, today, now = 123L)!!

        assertEquals(0L, next.id)
        assertEquals("2026-12-15", next.date)
        assertEquals("2027-01-05", next.nextDueDate) // 21 gün sonra
        assertNull(next.note)
        assertEquals(123L, next.createdAt)
        assertEquals(old.type, next.type)
        assertEquals(old.treeId, next.treeId)
    }

    @Test
    fun `Yapıldı aralığı en az 1 gündür`() {
        val old = record(1, MaintenanceType.SULAMA, "2026-12-10", "2026-12-10")
        val next = completedCopy(old, LocalDate.of(2026, 12, 15))!!
        assertEquals("2026-12-16", next.nextDueDate)
    }

    @Test
    fun `sonraki tarihi olmayan kayıt için Yapıldı null döner`() {
        assertNull(completedCopy(record(1, MaintenanceType.BUDAMA, "2026-12-10", null), LocalDate.of(2026, 12, 15)))
    }
}
