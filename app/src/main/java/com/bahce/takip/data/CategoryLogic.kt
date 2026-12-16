package com.bahce.takip.data

import java.text.Collator
import java.util.Locale

private val TR = Locale.forLanguageTag("tr-TR")

/** Kategori sayfasında aynı türden bitkilerin kümesi. [label] boş türler için "Türü belirtilmemiş"tir. */
data class SpeciesGroup(val key: String, val label: String, val trees: List<Tree>, val specified: Boolean)

const val UNSPECIFIED_SPECIES = "Türü belirtilmemiş"

/**
 * Bitkileri türlerine göre kümeler. Türü seçilmiş bitkiler tür kaydına (speciesId), seçilmemişler
 * yazılan tür adına göre (Türkçe büyük/küçük harf farkı gözetilmeden) bir araya gelir.
 * Kümeler ada göre sıralanır, türü belirtilmemişler en sonda; küme içinde bitkiler ada göre.
 */
fun speciesGroups(trees: List<Tree>): List<SpeciesGroup> {
    val collator = Collator.getInstance(TR).apply { strength = Collator.SECONDARY }
    return trees
        .groupBy { t ->
            val type = t.type.trim()
            when {
                t.speciesId != null -> "s${t.speciesId}"
                type.isNotEmpty() -> "t" + type.lowercase(TR)
                else -> "_"
            }
        }
        .map { (key, list) ->
            val label = list.firstNotNullOfOrNull { it.type.trim().takeIf { s -> s.isNotEmpty() } }
            SpeciesGroup(
                key = key,
                label = label ?: UNSPECIFIED_SPECIES,
                trees = list.sortedWith { a, b -> collator.compare(a.name, b.name) },
                specified = label != null
            )
        }
        .sortedWith(compareBy<SpeciesGroup> { !it.specified }.thenComparator { a, b -> collator.compare(a.label, b.label) })
}

/** Ana sayfadaki kategori kartı için: bitki sayısı, tür sayısı ve geciken iş sayısı. */
data class CategoryStats(val plants: Int, val species: Int, val overdue: Int, val today: Int)

fun categoryStats(trees: List<Tree>, dueDays: Map<Long, Long>): CategoryStats {
    val groups = speciesGroups(trees)
    val days = trees.mapNotNull { dueDays[it.id] }
    return CategoryStats(
        plants = trees.size,
        species = groups.count { it.specified },
        overdue = days.count { it < 0 },
        today = days.count { it == 0L }
    )
}
