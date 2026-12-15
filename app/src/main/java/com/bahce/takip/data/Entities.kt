package com.bahce.takip.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tarihler ISO formatında (yyyy-MM-dd) metin olarak saklanır.
 */
@Entity(tableName = "trees")
data class Tree(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String,
    val plantingDate: String?,
    val coverPhotoPath: String?,
    val speciesId: Long? = null,
    val location: String? = null,
    val category: String = Category.AGAC,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "tree_photos",
    foreignKeys = [
        ForeignKey(
            entity = Tree::class,
            parentColumns = ["id"],
            childColumns = ["treeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("treeId")]
)
data class TreePhoto(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val treeId: Long,
    val filePath: String,
    val takenDate: String,
    val note: String? = null,
    val dateSource: String = DateSource.MANUAL,
    val createdAt: Long = System.currentTimeMillis()
)

object DateSource {
    const val EXIF = "EXIF"
    const val MANUAL = "MANUAL"
    const val CAMERA = "CAMERA"
}

/**
 * Bakım kaydı. Tarihler ISO (yyyy-MM-dd). [type] değeri [MaintenanceType] adıdır.
 * nextDueDate, bir sonraki yapılacak işin tarihidir (v0.4.0'da hatırlatıcılara temel olacak).
 */
@Entity(
    tableName = "maintenance_records",
    foreignKeys = [
        ForeignKey(
            entity = Tree::class,
            parentColumns = ["id"],
            childColumns = ["treeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("treeId")]
)
data class MaintenanceRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val treeId: Long,
    val type: String,
    val productName: String? = null,
    val dose: String? = null,
    val date: String,
    val nextDueDate: String? = null,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Gönderilmiş hatırlatıcıların kaydı. Aynı kayıt için aynı bildirim ikinci kez gönderilmez.
 * kind: DAY_BEFORE (1 gün önce) veya DUE_DAY (tarih günü).
 */
@Entity(
    tableName = "reminder_log",
    foreignKeys = [
        ForeignKey(
            entity = MaintenanceRecord::class,
            parentColumns = ["id"],
            childColumns = ["recordId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["recordId", "kind"], unique = true)]
)
data class ReminderLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recordId: Long,
    val kind: String,
    val sentAt: Long = System.currentTimeMillis()
)

/** Bitki türü. Latince ad ve not isteğe bağlıdır. */
@Entity(tableName = "species")
data class Species(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val latinName: String? = null,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

/** Türe bağlı bakım şablonu: "her [intervalValue] [intervalUnit] [type]". */
@Entity(
    tableName = "species_tasks",
    foreignKeys = [
        ForeignKey(
            entity = Species::class,
            parentColumns = ["id"],
            childColumns = ["speciesId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("speciesId")]
)
data class SpeciesTask(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val speciesId: Long,
    val type: String,
    val intervalValue: Int,
    val intervalUnit: String,
    val productName: String? = null,
    val dose: String? = null
)

data class SpeciesWithCount(
    @Embedded val species: Species,
    val treeCount: Int
)

/** Bitki kategorileri: ana ekrandaki gruplar. Veritabanında kısa kodla saklanır. */
object Category {
    const val AGAC = "AGAC"
    const val CICEK = "CICEK"
    const val BOSTAN = "BOSTAN"
    val all = listOf(AGAC, CICEK, BOSTAN)

    fun label(code: String): String = when (code) {
        AGAC -> "Ağaçlar"
        CICEK -> "Çiçekler"
        BOSTAN -> "Bostan"
        else -> "Diğer"
    }
}

/** Bitkiye tarihli serbest not. Fotoğraf gerektirmez. */
@Entity(
    tableName = "plant_notes",
    foreignKeys = [
        ForeignKey(
            entity = Tree::class,
            parentColumns = ["id"],
            childColumns = ["treeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("treeId")]
)
data class PlantNote(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val treeId: Long,
    val date: String,
    val text: String,
    val createdAt: Long = System.currentTimeMillis()
)

/** Bahçe ızgarası boyutu. */
object Garden {
    const val COLS = 6
    const val ROWS = 4
}

/**
 * Bahçe ızgarasındaki dolu hücre. treeId doluysa gerçek bitki (durumu bakım kayıtlarından gelir),
 * değilse oyuna özel harici bitkidir (extraName). Oyundan gerçek bitkiye hiçbir veri yazılmaz.
 */
@Entity(
    tableName = "garden_cells",
    foreignKeys = [
        ForeignKey(
            entity = Tree::class,
            parentColumns = ["id"],
            childColumns = ["treeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["gridX", "gridY"], unique = true), Index("treeId")]
)
data class GardenCell(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gridX: Int,
    val gridY: Int,
    val treeId: Long? = null,
    val extraName: String? = null,
    val extraSpecies: String? = null
)

/** Genel not türleri: "Not" serbest not, "Plan" ileriye dönük plan. */
object GeneralKind {
    const val NOT = "NOT"
    const val PLAN = "PLAN"

    fun label(kind: String): String = if (kind == PLAN) "Plan" else "Not"
}

/** Bitkiye bağlı olmayan genel not, plan veya fotoğraf. */
@Entity(tableName = "general_notes")
data class GeneralNote(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String = GeneralKind.NOT,
    val date: String,
    val text: String,
    val photoPath: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
