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
import com.bahce.takip.data.PlantNote
import com.bahce.takip.data.Tree
import com.bahce.takip.data.TreePhoto
import com.bahce.takip.data.TreeRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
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
}
