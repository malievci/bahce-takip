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

    suspend fun readExifDateTime(uri: Uri): String? =
        withContext(Dispatchers.IO) { files.readExifDateTime(uri) }

    suspend fun addTree(name: String, type: String, plantingDate: String?, coverUri: Uri?): Long =
        withContext(Dispatchers.IO) {
            val coverPath = coverUri?.let { files.copyFromUri(it) }
            dao.insertTree(
                Tree(name = name, type = type, plantingDate = plantingDate, coverPhotoPath = coverPath)
            )
        }

    suspend fun updateTree(
        tree: Tree,
        name: String,
        type: String,
        plantingDate: String?,
        newCoverUri: Uri?
    ) = withContext(Dispatchers.IO) {
        val oldCover = tree.coverPhotoPath
        val newCover = newCoverUri?.let { files.copyFromUri(it) }
        dao.updateTree(
            tree.copy(
                name = name,
                type = type,
                plantingDate = plantingDate,
                coverPhotoPath = newCover ?: oldCover
            )
        )
        // Eski kapak dosyası galerideki bir fotoğrafla aynı değilse temizlenir.
        if (newCover != null && oldCover != null && dao.countPhotosWithPath(oldCover) == 0) {
            files.delete(listOf(oldCover))
        }
    }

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

    suspend fun setCover(tree: Tree, photo: TreePhoto) =
        withContext(Dispatchers.IO) {
            dao.updateTree(tree.copy(coverPhotoPath = photo.filePath))
        }

    suspend fun deleteTree(tree: Tree) =
        withContext(Dispatchers.IO) {
            val paths = dao.photoPaths(tree.id) + listOfNotNull(tree.coverPhotoPath)
            dao.deleteTree(tree) // fotoğraf kayıtları CASCADE ile silinir
            files.delete(paths)  // dosyalar ayrıca temizlenir
        }
}
