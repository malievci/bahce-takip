package com.bahce.takip.data

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class TreeRepository(
    private val dao: TreeDao,
    private val files: PhotoStorage
) {
    fun trees() = dao.observeTrees()

    fun tree(id: Long) = dao.observeTree(id)

    fun photos(treeId: Long) = dao.observePhotos(treeId)

    fun maintenance(treeId: Long) = dao.observeMaintenance(treeId)

    fun species() = dao.observeSpecies()

    fun speciesWithCount() = dao.observeSpeciesWithCount()

    fun tasks(speciesId: Long) = dao.observeTasks(speciesId)

    fun treeCount(speciesId: Long) = dao.observeTreeCount(speciesId)

    suspend fun readExifDateTime(uri: Uri): String? =
        withContext(Dispatchers.IO) { files.readExifDateTime(uri) }

    // ---- Ağaçlar ----

    suspend fun addTree(
        name: String,
        species: Species?,
        location: String?,
        plantingDate: String?,
        coverUri: Uri?,
        coverFromCamera: Boolean = false,
        category: String = Category.AGAC
    ): Long = withContext(Dispatchers.IO) {
        val coverPath = coverUri?.let { files.copyFromUri(it) }
        val id = dao.insertTree(
            Tree(
                name = name,
                type = species?.name.orEmpty(),
                plantingDate = plantingDate,
                coverPhotoPath = coverPath,
                speciesId = species?.id,
                location = location,
                category = category
            )
        )
        // Kamerayla çekilen kapak aynı zamanda galeriye de eklenir (aynı dosya kullanılır)
        if (coverFromCamera && coverPath != null) addCameraPhoto(id, coverPath)
        id
    }

    suspend fun updateTree(
        tree: Tree,
        name: String,
        species: Species?,
        location: String?,
        plantingDate: String?,
        newCoverUri: Uri?,
        coverFromCamera: Boolean = false,
        category: String = Category.AGAC
    ) = withContext(Dispatchers.IO) {
        val oldCover = tree.coverPhotoPath
        val newCover = newCoverUri?.let { files.copyFromUri(it) }
        dao.updateTree(
            tree.copy(
                name = name,
                type = species?.name.orEmpty(),
                speciesId = species?.id,
                location = location,
                category = category,
                plantingDate = plantingDate,
                coverPhotoPath = newCover ?: oldCover
            )
        )
        if (newCover != null && coverFromCamera) addCameraPhoto(tree.id, newCover)
        // Eski kapak dosyası galerideki bir fotoğrafla aynı değilse temizlenir.
        if (newCover != null && oldCover != null && dao.countPhotosWithPath(oldCover) == 0) {
            files.delete(listOf(oldCover))
        }
    }

    private suspend fun addCameraPhoto(treeId: Long, path: String) {
        dao.insertPhoto(
            TreePhoto(
                treeId = treeId,
                filePath = path,
                takenDate = LocalDate.now().toString(),
                dateSource = DateSource.CAMERA
            )
        )
    }

    suspend fun deleteTree(tree: Tree) =
        withContext(Dispatchers.IO) {
            val paths = dao.photoPaths(tree.id) + listOfNotNull(tree.coverPhotoPath)
            dao.deleteTree(tree) // fotoğraf ve bakım kayıtları CASCADE ile silinir
            files.delete(paths)  // dosyalar ayrıca temizlenir
        }

    // ---- Fotoğraflar ----

    suspend fun addPhoto(
        treeId: Long,
        uri: Uri,
        takenDate: String,
        dateSource: String,
        note: String?
    ): Long = withContext(Dispatchers.IO) {
        val path = files.copyFromUri(uri)
        dao.insertPhoto(
            TreePhoto(
                treeId = treeId,
                filePath = path,
                takenDate = takenDate,
                note = note?.takeIf { it.isNotBlank() },
                dateSource = dateSource
            )
        )
    }

    suspend fun setCover(tree: Tree, photo: TreePhoto) =
        withContext(Dispatchers.IO) {
            dao.updateTree(tree.copy(coverPhotoPath = photo.filePath))
        }

    // ---- Bakım kayıtları ----

    suspend fun getMaintenance(id: Long): MaintenanceRecord? =
        withContext(Dispatchers.IO) { dao.getMaintenance(id) }

    suspend fun saveMaintenance(record: MaintenanceRecord) =
        withContext(Dispatchers.IO) {
            val old = if (record.id != 0L) dao.getMaintenance(record.id) else null
            val insertedId = dao.upsertMaintenance(record)
            val recordId = if (record.id != 0L) record.id else insertedId
            // Sonraki tarih değiştiyse bu kayıt için bildirim geçmişi sıfırlanır.
            if (old == null || old.nextDueDate != record.nextDueDate) {
                dao.clearReminderLog(recordId)
            }
        }

    suspend fun deleteMaintenance(record: MaintenanceRecord) =
        withContext(Dispatchers.IO) { dao.deleteMaintenance(record) }

    // ---- Hatırlatıcılar ----

    suspend fun allTrees(): List<Tree> =
        withContext(Dispatchers.IO) { dao.getAllTrees() }

    suspend fun allMaintenance(): List<MaintenanceRecord> =
        withContext(Dispatchers.IO) { dao.listAllMaintenance() }

    /** Bu kayıt ve tür için bildirim ilk kez gönderiliyorsa true döner. */
    suspend fun markNotified(recordId: Long, kind: String): Boolean =
        withContext(Dispatchers.IO) {
            dao.insertReminderLog(ReminderLog(recordId = recordId, kind = kind)) != -1L
        }

    /**
     * Bildirimdeki "Yapıldı": aynı işlem bugünün tarihiyle yeni kayıt olarak eklenir,
     * sonraki tarih aynı aralıkla (önceki kayıt tarihi ile sonraki tarih arası) yeniden hesaplanır.
     * Kayıt artık bekleyen iş değilse (daha yeni bir kayıt varsa) bir şey yapılmaz.
     */
    suspend fun markMaintenanceDone(recordId: Long): Boolean =
        withContext(Dispatchers.IO) {
            val old = dao.getMaintenance(recordId) ?: return@withContext false
            val due = old.nextDueDate ?: return@withContext false
            val stillActive = activeDueRecords(dao.listMaintenance(old.treeId)).any { it.id == recordId }
            if (!stillActive) return@withContext false

            val interval = maxOf(
                1L,
                ChronoUnit.DAYS.between(LocalDate.parse(old.date.take(10)), LocalDate.parse(due.take(10)))
            )
            val today = LocalDate.now()
            dao.upsertMaintenance(
                old.copy(
                    id = 0L,
                    date = today.toString(),
                    nextDueDate = today.plusDays(interval).toString(),
                    note = null,
                    createdAt = System.currentTimeMillis()
                )
            )
            true
        }

    // ---- Türler ve şablonlar ----

    suspend fun getSpecies(id: Long): Species? =
        withContext(Dispatchers.IO) { dao.getSpecies(id) }

    /** Yeni türde eklenen satırın id'sini, mevcut türde aynı id'yi döner. */
    suspend fun saveSpecies(species: Species): Long =
        withContext(Dispatchers.IO) {
            if (species.id == 0L) {
                dao.insertSpecies(species)
            } else {
                dao.updateSpecies(species)
                dao.renameTreesSpecies(species.id, species.name)
                species.id
            }
        }

    /** Tür silinince ağaçlar silinmez, türsüz kalır. Şablonlar CASCADE ile silinir. */
    suspend fun deleteSpecies(species: Species) =
        withContext(Dispatchers.IO) {
            dao.clearTreesSpecies(species.id)
            dao.deleteSpecies(species)
        }

    suspend fun taskCount(speciesId: Long): Int =
        withContext(Dispatchers.IO) { dao.listTasks(speciesId).size }

    suspend fun saveTask(task: SpeciesTask) =
        withContext(Dispatchers.IO) { dao.upsertTask(task) }

    suspend fun deleteTask(task: SpeciesTask) =
        withContext(Dispatchers.IO) { dao.deleteTask(task) }

    /** Türdeki tüm ağaçlara şablonlardan bakım kaydı ekler. */
    suspend fun applyTemplates(speciesId: Long, start: LocalDate): ApplyResult =
        withContext(Dispatchers.IO) {
            val tasks = dao.listTasks(speciesId)
            val trees = dao.treesOfSpecies(speciesId)
            var added = 0
            var skipped = 0
            trees.forEach { tree ->
                val (a, s) = applyTasks(tree.id, tasks, start)
                added += a
                skipped += s
            }
            ApplyResult(treeCount = trees.size, added = added, skipped = skipped)
        }

    /** Tek bir ağaca (örneğin yeni eklenen) türün şablonlarını uygular. */
    suspend fun applyTemplatesToTree(treeId: Long, speciesId: Long, start: LocalDate): ApplyResult =
        withContext(Dispatchers.IO) {
            val (added, skipped) = applyTasks(treeId, dao.listTasks(speciesId), start)
            ApplyResult(treeCount = 1, added = added, skipped = skipped)
        }

    /**
     * Her şablon için: başlangıç tarihli kayıt ve (başlangıç + aralık) sonraki tarih oluşturur.
     * Ağacın bu işlem için zaten bekleyen hatırlatıcısı varsa o şablon atlanır.
     * Döner: (eklenen, atlanan)
     */
    private suspend fun applyTasks(
        treeId: Long,
        tasks: List<SpeciesTask>,
        start: LocalDate
    ): Pair<Int, Int> {
        val active = activeDueRecords(dao.listMaintenance(treeId))
        var added = 0
        var skipped = 0
        tasks.forEach { task ->
            val candidate = MaintenanceRecord(
                treeId = treeId,
                type = task.type,
                productName = task.productName,
                dose = task.dose,
                date = start.toString(),
                nextDueDate = addInterval(start, task.intervalValue, task.intervalUnit).toString(),
                note = "Tür şablonundan eklendi"
            )
            if (active.any { groupKey(it) == groupKey(candidate) }) {
                skipped++
            } else {
                dao.upsertMaintenance(candidate)
                added++
            }
        }
        return added to skipped
    }

    // ---- Bitki notları ----

    fun notes(treeId: Long) = dao.observeNotes(treeId)

    suspend fun addNote(treeId: Long, date: String, text: String) =
        withContext(Dispatchers.IO) {
            dao.insertNote(PlantNote(treeId = treeId, date = date, text = text))
        }

    suspend fun deleteNote(note: PlantNote) =
        withContext(Dispatchers.IO) { dao.deleteNote(note) }

    // ---- Bahçe oyunu ----

    fun garden() = dao.observeGarden()

    fun allMaintenanceFlow() = dao.observeAllMaintenance()

    suspend fun placeCell(gridX: Int, gridY: Int, treeId: Long?, extraName: String?, extraSpecies: String?): Long =
        withContext(Dispatchers.IO) {
            dao.insertCell(
                GardenCell(
                    gridX = gridX,
                    gridY = gridY,
                    treeId = treeId,
                    extraName = extraName,
                    extraSpecies = extraSpecies
                )
            )
        }

    suspend fun moveCell(cell: GardenCell, gridX: Int, gridY: Int) =
        withContext(Dispatchers.IO) { dao.updateCell(cell.copy(gridX = gridX, gridY = gridY)) }

    suspend fun removeCell(cell: GardenCell) =
        withContext(Dispatchers.IO) { dao.deleteCell(cell.id) }

    // ---- Sulama ----

    /**
     * "Sulandı": bugünün tarihiyle sulama kaydı ekler. Sonraki sulama, bir önceki sulama
     * aralığı kadar sonraya kurulur (yoksa 7 gün).
     */
    suspend fun waterNow(treeId: Long): Long = withContext(Dispatchers.IO) {
        val records = dao.listMaintenance(treeId)
        val last = records
            .filter { it.type == MaintenanceType.SULAMA.name }
            .maxWithOrNull(compareBy<MaintenanceRecord>({ it.date }, { it.id }))
        val due = last?.nextDueDate
        val intervalDays = if (last == null || due == null) {
            7L
        } else {
            ChronoUnit.DAYS.between(LocalDate.parse(last.date.take(10)), LocalDate.parse(due.take(10)))
                .takeIf { it > 0 } ?: 7L
        }
        val today = LocalDate.now()
        dao.upsertMaintenance(
            MaintenanceRecord(
                treeId = treeId,
                type = MaintenanceType.SULAMA.name,
                date = today.toString(),
                nextDueDate = today.plusDays(intervalDays).toString(),
                note = "Hızlı sulama"
            )
        )
    }

    // ---- Takip ve genel notlar ----

    fun generalNotes() = dao.observeGeneral()

    suspend fun addGeneral(kind: String, date: String, text: String, photoUri: Uri?): Long =
        withContext(Dispatchers.IO) {
            val path = photoUri?.let { files.copyFromUri(it) }
            dao.insertGeneral(GeneralNote(kind = kind, date = date, text = text, photoPath = path))
        }

    suspend fun deleteGeneral(note: GeneralNote) =
        withContext(Dispatchers.IO) {
            dao.deleteGeneral(note)
            files.delete(listOfNotNull(note.photoPath))
        }

    suspend fun markDone(recordId: Long): Boolean = markMaintenanceDone(recordId)
}
