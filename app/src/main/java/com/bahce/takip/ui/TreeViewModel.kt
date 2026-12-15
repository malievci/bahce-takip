package com.bahce.takip.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bahce.takip.BahceApp
import com.bahce.takip.data.ApplyResult
import com.bahce.takip.data.MaintenanceRecord
import com.bahce.takip.data.Species
import com.bahce.takip.data.SpeciesTask
import com.bahce.takip.data.SpeciesWithCount
import com.bahce.takip.data.Category
import com.bahce.takip.data.GeneralNote
import com.bahce.takip.data.MaintenanceRecord
import com.bahce.takip.data.GardenCell
import com.bahce.takip.data.activeDueRecords
import com.bahce.takip.data.daysUntil
import com.bahce.takip.data.PlantNote
import com.bahce.takip.data.Tree
import com.bahce.takip.data.TreePhoto
import com.bahce.takip.data.TreeRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class TreeViewModel(application: Application) : AndroidViewModel(application) {

    private val repo: TreeRepository = (application as BahceApp).repository

    val trees: StateFlow<List<Tree>> = repo.trees()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val species: StateFlow<List<Species>> = repo.species()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val speciesWithCount: StateFlow<List<SpeciesWithCount>> = repo.speciesWithCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun tree(id: Long) = repo.tree(id)

    fun photos(treeId: Long) = repo.photos(treeId)

    fun maintenance(treeId: Long) = repo.maintenance(treeId)

    fun tasks(speciesId: Long) = repo.tasks(speciesId)

    fun treeCount(speciesId: Long) = repo.treeCount(speciesId)

    suspend fun readExifDateTime(uri: Uri): String? = repo.readExifDateTime(uri)

    suspend fun getMaintenance(id: Long): MaintenanceRecord? = repo.getMaintenance(id)

    suspend fun getSpecies(id: Long): Species? = repo.getSpecies(id)

    suspend fun taskCount(speciesId: Long): Int = repo.taskCount(speciesId)

    suspend fun applyTemplates(speciesId: Long, start: LocalDate): ApplyResult =
        repo.applyTemplates(speciesId, start)

    // ---- Ağaçlar ----

    fun addTree(
        name: String,
        species: Species?,
        location: String?,
        plantingDate: String?,
        coverUri: Uri?,
        coverFromCamera: Boolean = false,
        category: String = Category.AGAC,
        onDone: (Long) -> Unit
    ) {
        viewModelScope.launch {
            runCatching {
                repo.addTree(name, species, location, plantingDate, coverUri, coverFromCamera, category)
            }.onSuccess { onDone(it) }
        }
    }

    fun updateTree(
        tree: Tree,
        name: String,
        species: Species?,
        location: String?,
        plantingDate: String?,
        coverUri: Uri?,
        coverFromCamera: Boolean = false,
        category: String = Category.AGAC,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            runCatching {
                repo.updateTree(tree, name, species, location, plantingDate, coverUri, coverFromCamera, category)
            }.onSuccess { onDone() }
        }
    }

    fun deleteTree(tree: Tree) {
        viewModelScope.launch {
            repo.deleteTree(tree)
        }
    }

    // ---- Bitki notları ----

    fun notes(treeId: Long) = repo.notes(treeId)

    fun addNote(treeId: Long, date: String, text: String) {
        viewModelScope.launch {
            runCatching { repo.addNote(treeId, date, text) }
        }
    }

    fun deleteNote(note: PlantNote) {
        viewModelScope.launch {
            runCatching { repo.deleteNote(note) }
        }
    }

    // ---- Fotoğraflar ----

    fun addPhoto(treeId: Long, uri: Uri, takenDate: String, dateSource: String, note: String?) {
        viewModelScope.launch {
            runCatching { repo.addPhoto(treeId, uri, takenDate, dateSource, note) }
        }
    }

    fun setCover(tree: Tree, photo: TreePhoto) {
        viewModelScope.launch {
            repo.setCover(tree, photo)
        }
    }

    // ---- Bakım kayıtları ----

    fun saveMaintenance(record: MaintenanceRecord, onDone: () -> Unit) {
        viewModelScope.launch {
            runCatching { repo.saveMaintenance(record) }
                .onSuccess { onDone() }
        }
    }

    fun deleteMaintenance(record: MaintenanceRecord, onDone: () -> Unit) {
        viewModelScope.launch {
            runCatching { repo.deleteMaintenance(record) }
                .onSuccess { onDone() }
        }
    }

    // ---- Türler ve şablonlar ----

    fun saveSpecies(species: Species, onDone: (Long) -> Unit) {
        viewModelScope.launch {
            runCatching { repo.saveSpecies(species) }
                .onSuccess { onDone(it) }
        }
    }

    fun deleteSpecies(species: Species, onDone: () -> Unit) {
        viewModelScope.launch {
            runCatching { repo.deleteSpecies(species) }
                .onSuccess { onDone() }
        }
    }

    fun saveTask(task: SpeciesTask) {
        viewModelScope.launch {
            runCatching { repo.saveTask(task) }
        }
    }

    fun deleteTask(task: SpeciesTask) {
        viewModelScope.launch {
            runCatching { repo.deleteTask(task) }
        }
    }

    fun applyTemplatesToTree(treeId: Long, speciesId: Long, start: LocalDate, onDone: () -> Unit) {
        viewModelScope.launch {
            runCatching { repo.applyTemplatesToTree(treeId, speciesId, start) }
            onDone()
        }
    }

    fun waterNow(treeId: Long) {
        viewModelScope.launch { runCatching { repo.waterNow(treeId) } }
    }

    // ---- Bahçe oyunu ----

    val garden: StateFlow<List<GardenCell>> = repo.garden()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Bitki id -> en yakın bekleyen işe kalan gün (negatif = gecikmiş). Yalnızca bekleyen işi olanlar. */
    val gardenStatus: StateFlow<Map<Long, Long>> = repo.allMaintenanceFlow()
        .map { records ->
            records.groupBy { it.treeId }.mapNotNull { (treeId, rs) ->
                activeDueRecords(rs)
                    .mapNotNull { r -> r.nextDueDate?.let { daysUntil(it) } }
                    .minOrNull()
                    ?.let { treeId to it }
            }.toMap()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun placeTree(x: Int, y: Int, treeId: Long) {
        viewModelScope.launch { runCatching { repo.placeCell(x, y, treeId, null, null) } }
    }

    fun placeExtra(x: Int, y: Int, name: String, species: String?) {
        viewModelScope.launch { runCatching { repo.placeCell(x, y, null, name, species) } }
    }

    fun moveCell(cell: GardenCell, x: Int, y: Int) {
        viewModelScope.launch { runCatching { repo.moveCell(cell, x, y) } }
    }

    fun removeCell(cell: GardenCell) {
        viewModelScope.launch { runCatching { repo.removeCell(cell) } }
    }

    // ---- Takip ve genel notlar ----

    /** Tüm bitkilerin bekleyen işleri, en yakın tarih önce. */
    val tasks: StateFlow<List<TaskItem>> = combine(repo.allMaintenanceFlow(), repo.trees()) { records, trees ->
        val names = trees.associate { it.id to it.name }
        records.groupBy { it.treeId }
            .flatMap { (treeId, rs) ->
                activeDueRecords(rs)
                    .filter { it.nextDueDate != null }
                    .map { TaskItem(it, names[treeId] ?: "Silinmiş bitki", treeId) }
            }
            .sortedBy { it.record.nextDueDate }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun generalNotes() = repo.generalNotes()

    fun addGeneral(kind: String, date: String, text: String, photoUri: Uri?) {
        viewModelScope.launch { runCatching { repo.addGeneral(kind, date, text, photoUri) } }
    }

    fun deleteGeneral(note: GeneralNote) {
        viewModelScope.launch { runCatching { repo.deleteGeneral(note) } }
    }

    fun markDone(recordId: Long) {
        viewModelScope.launch { runCatching { repo.markDone(recordId) } }
    }
}

/** Takip listesindeki bir iş: bakım kaydı, bitkinin adı ve bitki id'si (sayfaya gitmek için). */
data class TaskItem(val record: MaintenanceRecord, val treeName: String, val treeId: Long)
