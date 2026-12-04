package com.bahce.takip.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TreeDao {

    @Query("SELECT * FROM trees ORDER BY createdAt DESC")
    fun observeTrees(): Flow<List<Tree>>

    @Query("SELECT * FROM trees WHERE id = :id")
    fun observeTree(id: Long): Flow<Tree?>

    @Query("SELECT * FROM tree_photos WHERE treeId = :treeId ORDER BY takenDate DESC, id DESC")
    fun observePhotos(treeId: Long): Flow<List<TreePhoto>>

    @Query("SELECT filePath FROM tree_photos WHERE treeId = :treeId")
    suspend fun photoPaths(treeId: Long): List<String>

    @Insert
    suspend fun insertTree(tree: Tree): Long

    @Insert
    suspend fun insertPhoto(photo: TreePhoto): Long

    @Update
    suspend fun updateTree(tree: Tree)

    @Delete
    suspend fun deleteTree(tree: Tree)
}
