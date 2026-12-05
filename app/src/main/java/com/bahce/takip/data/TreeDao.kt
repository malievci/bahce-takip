package com.bahce.takip.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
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

    @Query("SELECT COUNT(*) FROM tree_photos WHERE filePath = :path")
    suspend fun countPhotosWithPath(path: String): Int

    @Query("SELECT * FROM maintenance_records WHERE treeId = :treeId ORDER BY date DESC, id DESC")
    fun observeMaintenance(treeId: Long): Flow<List<MaintenanceRecord>>

    @Query("SELECT * FROM maintenance_records WHERE id = :id")
    suspend fun getMaintenance(id: Long): MaintenanceRecord?

    @Upsert
    suspend fun upsertMaintenance(record: MaintenanceRecord): Long

    @Delete
    suspend fun deleteMaintenance(record: MaintenanceRecord)

    @Query("SELECT * FROM trees")
    suspend fun getAllTrees(): List<Tree>

    @Query("SELECT * FROM maintenance_records")
    suspend fun listAllMaintenance(): List<MaintenanceRecord>

    @Query("SELECT * FROM maintenance_records WHERE treeId = :treeId")
    suspend fun listMaintenance(treeId: Long): List<MaintenanceRecord>

    /** Aynı kayıt ve tür için bildirim daha önce gönderildiyse -1 döner. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertReminderLog(log: ReminderLog): Long

    @Query("DELETE FROM reminder_log WHERE recordId = :recordId")
    suspend fun clearReminderLog(recordId: Long)

    @Insert
    suspend fun insertTree(tree: Tree): Long

    @Insert
    suspend fun insertPhoto(photo: TreePhoto): Long

    @Update
    suspend fun updateTree(tree: Tree)

    @Delete
    suspend fun deleteTree(tree: Tree)
}
