package com.bahce.takip.data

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
