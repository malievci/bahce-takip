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

    // ---- Türler ----

    @Query("SELECT * FROM species ORDER BY name COLLATE NOCASE")
    fun observeSpecies(): Flow<List<Species>>

    @Query(
        "SELECT s.*, (SELECT COUNT(*) FROM trees t WHERE t.speciesId = s.id) AS treeCount " +
            "FROM species s ORDER BY s.name COLLATE NOCASE"
    )
    fun observeSpeciesWithCount(): Flow<List<SpeciesWithCount>>

    @Query("SELECT * FROM species WHERE id = :id")
    suspend fun getSpecies(id: Long): Species?

    @Insert
    suspend fun insertSpecies(species: Species): Long

    @Update
    suspend fun updateSpecies(species: Species)

    @Delete
    suspend fun deleteSpecies(species: Species)

    @Query("UPDATE trees SET speciesId = NULL, type = '' WHERE speciesId = :speciesId")
    suspend fun clearTreesSpecies(speciesId: Long)

    @Query("UPDATE trees SET type = :name WHERE speciesId = :speciesId")
    suspend fun renameTreesSpecies(speciesId: Long, name: String)

    @Query("SELECT * FROM trees WHERE speciesId = :speciesId")
    suspend fun treesOfSpecies(speciesId: Long): List<Tree>

    @Query("SELECT COUNT(*) FROM trees WHERE speciesId = :speciesId")
    fun observeTreeCount(speciesId: Long): Flow<Int>

    @Query("SELECT * FROM species_tasks WHERE speciesId = :speciesId ORDER BY id")
    fun observeTasks(speciesId: Long): Flow<List<SpeciesTask>>

    @Query("SELECT * FROM species_tasks WHERE speciesId = :speciesId ORDER BY id")
    suspend fun listTasks(speciesId: Long): List<SpeciesTask>

    @Upsert
    suspend fun upsertTask(task: SpeciesTask): Long

    @Delete
    suspend fun deleteTask(task: SpeciesTask)

    // ---- Yedekleme ----

    @Query("SELECT * FROM species")
    suspend fun getAllSpecies(): List<Species>

    @Query("SELECT * FROM species_tasks")
    suspend fun getAllSpeciesTasks(): List<SpeciesTask>

    @Query("SELECT * FROM tree_photos")
    suspend fun getAllPhotos(): List<TreePhoto>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllSpecies(items: List<Species>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllSpeciesTasks(items: List<SpeciesTask>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllTrees(items: List<Tree>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllPhotos(items: List<TreePhoto>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllMaintenance(items: List<MaintenanceRecord>)

    // ---- Bitki notları ----

    @Query("SELECT * FROM plant_notes WHERE treeId = :treeId ORDER BY date DESC, id DESC")
    fun observeNotes(treeId: Long): Flow<List<PlantNote>>

    @Insert
    suspend fun insertNote(note: PlantNote): Long

    @Delete
    suspend fun deleteNote(note: PlantNote)

    @Query("SELECT * FROM plant_notes")
    suspend fun getAllNotes(): List<PlantNote>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllNotes(items: List<PlantNote>)

    // ---- Bahçe oyunu ----

    @Query("SELECT * FROM garden_cells")
    fun observeGarden(): Flow<List<GardenCell>>

    @Query("SELECT * FROM maintenance_records")
    fun observeAllMaintenance(): Flow<List<MaintenanceRecord>>

    @Insert
    suspend fun insertCell(cell: GardenCell): Long

    @Update
    suspend fun updateCell(cell: GardenCell)

    @Query("DELETE FROM garden_cells WHERE id = :id")
    suspend fun deleteCell(id: Long)

    @Query("SELECT * FROM garden_cells")
    suspend fun getAllCells(): List<GardenCell>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllCells(items: List<GardenCell>)

    // ---- Genel notlar ----

    @Query("SELECT * FROM general_notes ORDER BY date DESC, id DESC")
    fun observeGeneral(): Flow<List<GeneralNote>>

    @Insert
    suspend fun insertGeneral(note: GeneralNote): Long

    @Delete
    suspend fun deleteGeneral(note: GeneralNote)

    @Query("SELECT * FROM general_notes")
    suspend fun getAllGeneral(): List<GeneralNote>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllGeneral(items: List<GeneralNote>)
}
