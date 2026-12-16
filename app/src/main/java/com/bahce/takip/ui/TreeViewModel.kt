package com.bahce.takip.ui

import android.app.Application
import android.net.Uri
import android.util.Log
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
import com.bahce.takip.data.GardenCell
import com.bahce.takip.data.activeDueRecords
import com.bahce.takip.data.dueStatus
import com.bahce.takip.data.CurrentWeather
import com.bahce.takip.data.isUsable
import com.bahce.takip.data.PlantHealth
import com.bahce.takip.data.plantHealth
import com.bahce.takip.data.revivedTrees
import com.bahce.takip.data.PlantNote
import com.bahce.takip.data.Tree
import com.bahce.takip.data.TreePhoto
import com.bahce.takip.data.TreeRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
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

    // ---- Hata bildirimi ----

    private val _errors = MutableSharedFlow<String>(extraBufferCapacity = 4)

    /** Kullanıcıya gösterilecek hata mesajları (AppNav kısa bir uyarı olarak gösterir). */
    val errors: SharedFlow<String> = _errors.asSharedFlow()

    /**
     * Arka plan işini çalıştırır. Başarılıysa [onSuccess], hata olursa kullanıcıya [errorText]
     * gösterilir ve [onFailure] çağrılır (örneğin Kaydet düğmesini yeniden etkinleştirmek için).
     */
    private fun <T> runTask(
        errorText: String,
        onSuccess: (T) -> Unit = {},
        onFailure: () -> Unit = {},
        block: suspend () -> T
    ) {
        viewModelScope.launch {
            val result = try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, errorText, e)
                _errors.tryEmit(errorText)
                onFailure()
                return@launch
            }
            onSuccess(result)
        }
    }

    // ---- Ağaçlar ----

    fun addTree(
        name: String,
        species: Species?,
        location: String?,
        plantingDate: String?,
        coverUri: Uri?,
        coverFromCamera: Boolean = false,
        category: String = Category.AGAC,
        onFailure: () -> Unit = {},
        onDone: (Long) -> Unit
    ) = runTask("Bitki kaydedilemedi", onDone, onFailure) {
        repo.addTree(name, species, location, plantingDate, coverUri, coverFromCamera, category)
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
        onFailure: () -> Unit = {},
        onDone: () -> Unit
    ) = runTask<Unit>("Bitki kaydedilemedi", { onDone() }, onFailure) {
        repo.updateTree(tree, name, species, location, plantingDate, coverUri, coverFromCamera, category)
    }

    fun deleteTree(tree: Tree) = runTask<Unit>("Bitki silinemedi") {
        repo.deleteTree(tree)
    }

    // ---- Bitki notları ----

    fun notes(treeId: Long) = repo.notes(treeId)

    fun addNote(treeId: Long, date: String, text: String) = runTask("Not kaydedilemedi") {
        repo.addNote(treeId, date, text)
    }

    fun deleteNote(note: PlantNote) = runTask<Unit>("Not silinemedi") {
        repo.deleteNote(note)
    }

    // ---- Fotoğraflar ----

    fun addPhoto(treeId: Long, uri: Uri, takenDate: String, dateSource: String, note: String?) =
        runTask("Fotoğraf eklenemedi") {
            repo.addPhoto(treeId, uri, takenDate, dateSource, note)
        }

    fun setCover(tree: Tree, photo: TreePhoto) = runTask<Unit>("Kapak fotoğrafı değiştirilemedi") {
        repo.setCover(tree, photo)
    }

    // ---- Bakım kayıtları ----

    fun saveMaintenance(record: MaintenanceRecord, onFailure: () -> Unit = {}, onDone: () -> Unit) =
        runTask<Unit>("Bakım kaydı kaydedilemedi", { onDone() }, onFailure) {
            repo.saveMaintenance(record)
        }

    fun deleteMaintenance(record: MaintenanceRecord, onDone: () -> Unit) =
        runTask<Unit>("Bakım kaydı silinemedi", { onDone() }) {
            repo.deleteMaintenance(record)
        }

    // ---- Türler ve şablonlar ----

    fun saveSpecies(species: Species, onDone: (Long) -> Unit) =
        runTask("Tür kaydedilemedi", onDone) { repo.saveSpecies(species) }

    fun deleteSpecies(species: Species, onDone: () -> Unit) =
        runTask<Unit>("Tür silinemedi", { onDone() }) { repo.deleteSpecies(species) }

    fun saveTask(task: SpeciesTask) = runTask("Şablon kaydedilemedi") { repo.saveTask(task) }

    fun deleteTask(task: SpeciesTask) = runTask<Unit>("Şablon silinemedi") { repo.deleteTask(task) }

    /** Bitki zaten eklendiği için şablonlar eklenemese de ekran kapanır (onDone her durumda çağrılır). */
    fun applyTemplatesToTree(treeId: Long, speciesId: Long, start: LocalDate, onDone: () -> Unit) =
        runTask(
            "Bakım hatırlatıcıları eklenemedi",
            onSuccess = { _: ApplyResult -> onDone() },
            onFailure = onDone
        ) {
            repo.applyTemplatesToTree(treeId, speciesId, start)
        }

    private companion object {
        const val TAG = "TreeViewModel"
    }

    fun waterNow(treeId: Long) = runTask<Unit>("Sulama kaydedilemedi") { repo.waterNow(treeId) }

    // ---- Bahçe oyunu ----

    val garden: StateFlow<List<GardenCell>> = repo.garden()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Bitki id -> en yakın bekleyen işe kalan gün (negatif = gecikmiş). Yalnızca bekleyen işi olanlar. */
    val gardenStatus: StateFlow<Map<Long, Long>> = repo.allMaintenanceFlow()
        .map { records -> dueStatus(records) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** Bahçedeki gerçek bitkilerin son görülen sağlık durumu (canlanmayı fark etmek için). */
    private var lastGardenHealth: Map<Long, PlantHealth>? = null

    /**
     * Son görülmesinden bu yana bakımı yapılıp solgun/kuruyan halden sağlıklıya dönen bitkiler.
     * Bahçe ekranı bunları kısa bir parıltıyla gösterir. Durum bellekte tutulur, uygulama
     * kapanınca sıfırlanır (ilk açılışta hiçbir bitki "canlanmış" sayılmaz).
     */
    val revived: StateFlow<Set<Long>> = combine(repo.garden(), repo.allMaintenanceFlow()) { cells, records ->
        val status = dueStatus(records)
        val now = cells.mapNotNull { it.treeId }.associateWith { plantHealth(status[it]) }
        val before = lastGardenHealth
        lastGardenHealth = now
        if (before == null) emptySet() else revivedTrees(before, now)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val weatherRepo = (application as BahceApp).weather

    /**
     * Ayarlardaki konumun hava durumu; konum yoksa ya da veri eskiyse (6 saatten eski) null.
     * Ana sayfa başlığı, ana sayfa arka planı ve Bahçe Oyunu kullanır.
     */
    val weather: StateFlow<CurrentWeather?> = combine(weatherRepo.location, weatherRepo.cached) { loc, cached ->
        cached.takeIf { isUsable(it, loc, System.currentTimeMillis()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Hava durumunu gerekirse yeniler (en fazla saatte bir istek; hata olursa sessizce eski veri kalır). */
    fun refreshWeather() {
        viewModelScope.launch { weatherRepo.refresh() }
    }

    /** Bahçe Oyunu animasyonları açık mı (Ayarlar). */
    val gardenAnimations: StateFlow<Boolean> = (application as BahceApp).settings.gardenAnimations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    fun placeTree(x: Int, y: Int, treeId: Long) =
        runTask<Unit>("Bitki yerleştirilemedi") { repo.placeCell(x, y, treeId, null, null) }

    fun placeExtra(x: Int, y: Int, name: String, species: String?) =
        runTask<Unit>("Bitki yerleştirilemedi") { repo.placeCell(x, y, null, name, species) }

    fun moveCell(cell: GardenCell, x: Int, y: Int) =
        runTask<Unit>("Bitki taşınamadı") { repo.moveCell(cell, x, y) }

    fun removeCell(cell: GardenCell) =
        runTask<Unit>("Bitki kaldırılamadı") { repo.removeCell(cell) }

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

    fun addGeneral(kind: String, date: String, text: String, photoUri: Uri?) =
        runTask<Unit>("Not kaydedilemedi") { repo.addGeneral(kind, date, text, photoUri) }

    fun deleteGeneral(note: GeneralNote) =
        runTask<Unit>("Not silinemedi") { repo.deleteGeneral(note) }

    fun markDone(recordId: Long) =
        runTask<Unit>("İş tamamlanamadı") { repo.markDone(recordId) }
}

/** Takip listesindeki bir iş: bakım kaydı, bitkinin adı ve bitki id'si (sayfaya gitmek için). */
data class TaskItem(val record: MaintenanceRecord, val treeName: String, val treeId: Long)
