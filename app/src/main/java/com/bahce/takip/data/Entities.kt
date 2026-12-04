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
    val createdAt: Long = System.currentTimeMillis()
)
