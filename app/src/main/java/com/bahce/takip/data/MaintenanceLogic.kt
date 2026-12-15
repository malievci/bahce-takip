package com.bahce.takip.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class MaintenanceType(val label: String) {
    ILACLAMA("İlaçlama"),
    GUBRELEME("Gübreleme"),
    BUDAMA("Budama"),
    SULAMA("Sulama"),
    DIGER("Diğer");

    companion object {
        fun from(name: String): MaintenanceType = entries.firstOrNull { it.name == name } ?: DIGER
    }
}

/** Kayıtta gösterilecek ad. "Diğer" için ürün adı varsa o da eklenir. */
fun displayName(record: MaintenanceRecord): String {
    val type = MaintenanceType.from(record.type)
    val product = record.productName?.trim().orEmpty()
    return if (type == MaintenanceType.DIGER && product.isNotEmpty()) "Diğer: $product" else type.label
}

fun groupKey(r: MaintenanceRecord): String =
    if (r.type == MaintenanceType.DIGER.name) {
        "DIGER:" + r.productName?.trim()?.lowercase().orEmpty()
    } else {
        r.type
    }

/**
 * Bekleyen işler: aynı işlem türünün en son kaydı geçerlidir.
 * Aynı türde daha yeni bir kayıt girildiyse eskisinin sonraki tarihi artık bekleyen iş sayılmaz.
 * En son kaydın sonraki tarihi yoksa o işlem için bekleyen iş yoktur.
 */
fun activeDueRecords(records: List<MaintenanceRecord>): List<MaintenanceRecord> =
    records.groupBy { groupKey(it) }
        .values
        .mapNotNull { group ->
            group.maxWithOrNull(compareBy<MaintenanceRecord>({ it.date }, { it.id }))
        }
        .filter { it.nextDueDate != null }

fun daysUntil(iso: String, today: LocalDate = LocalDate.now()): Long =
    ChronoUnit.DAYS.between(today, LocalDate.parse(iso.take(10)))

/**
 * Bildirimdeki "Yapıldı" için yeni kayıt: aynı işlem [today] tarihiyle yapılmış sayılır, sonraki
 * tarih önceki kaydın aralığı kadar (kayıt tarihi ile sonraki tarih arası, en az 1 gün) sonradır.
 * Kaydın sonraki tarihi yoksa null döner.
 */
fun completedCopy(
    old: MaintenanceRecord,
    today: LocalDate,
    now: Long = System.currentTimeMillis()
): MaintenanceRecord? {
    val due = old.nextDueDate ?: return null
    val interval = maxOf(
        1L,
        ChronoUnit.DAYS.between(LocalDate.parse(old.date.take(10)), LocalDate.parse(due.take(10)))
    )
    return old.copy(
        id = 0L,
        date = today.toString(),
        nextDueDate = today.plusDays(interval).toString(),
        note = null,
        createdAt = now
    )
}
