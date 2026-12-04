package com.bahce.takip.data

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

class TreeRepository(
    private val dao: TreeDao,
    private val files: PhotoStorage
) {
    fun trees() = dao.observeTrees()

    fun tree(id: Long) = dao.observeTree(id)

    fun photos(treeId: Long) = dao.observePhotos(treeId)

    suspend fun addTree(name: String, type: String, plantingDate: String?, coverUri: Uri?): Long =
        withContext(Dispatchers.IO) {
            val coverPath = coverUri?.let { files.copyFromUri(it) }
            dao.insertTree(
                Tree(name = name, type = type, plantingDate = plantingDate, coverPhotoPath = coverPath)
            )
        }

    suspend fun addPhoto(treeId: Long, uri: Uri): Long =
        withContext(Dispatchers.IO) {
            val path = files.copyFromUri(uri)
            dao.insertPhoto(
                TreePhoto(treeId = treeId, filePath = path, takenDate = LocalDate.now().toString())
            )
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
