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

private fun groupKey(r: MaintenanceRecord): String =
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
