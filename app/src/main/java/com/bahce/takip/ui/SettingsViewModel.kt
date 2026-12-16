package com.bahce.takip.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bahce.takip.BahceApp
import com.bahce.takip.BuildConfig
import com.bahce.takip.data.BackupException
import com.bahce.takip.data.BackupManager
import com.bahce.takip.data.PlaceResult
import com.bahce.takip.data.ReminderSettings
import com.bahce.takip.data.WeatherLocation
import com.bahce.takip.reminders.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as BahceApp
    private val repo = app.settings
    private val backup = BackupManager(app, app.database, app.settings, BuildConfig.VERSION_NAME)

    val settings: StateFlow<ReminderSettings> = repo.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReminderSettings())

    fun setEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setEnabled(enabled)
            if (enabled) {
                val s = repo.get()
                ReminderScheduler.schedule(app, s.hour, s.minute, replace = true)
            } else {
                ReminderScheduler.cancel(app)
            }
        }
    }

    fun setTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            repo.setTime(hour, minute)
            if (repo.get().enabled) {
                ReminderScheduler.schedule(app, hour, minute, replace = true)
            }
        }
    }

    val gardenAnimations: StateFlow<Boolean> = repo.gardenAnimations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    fun setGardenAnimations(enabled: Boolean) {
        viewModelScope.launch { repo.setGardenAnimations(enabled) }
    }

    // ---- Hava durumu konumu ----

    val location: StateFlow<WeatherLocation?> = app.weather.location
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Konum aramasının durumu: arama sürüyor mu, sonuçlar ve hata metni. */
    data class PlaceSearch(
        val loading: Boolean = false,
        val results: List<PlaceResult>? = null,
        val error: String? = null
    )

    private val _placeSearch = MutableStateFlow(PlaceSearch())
    val placeSearch: StateFlow<PlaceSearch> = _placeSearch.asStateFlow()

    fun searchPlaces(query: String) {
        if (query.isBlank()) return
        _placeSearch.value = PlaceSearch(loading = true)
        viewModelScope.launch {
            _placeSearch.value = try {
                PlaceSearch(results = app.weather.searchPlaces(query))
            } catch (e: Exception) {
                PlaceSearch(error = "Arama yapılamadı. İnternet bağlantısını kontrol edin.")
            }
        }
    }

    fun clearPlaceSearch() {
        _placeSearch.value = PlaceSearch()
    }

    fun setLocation(place: PlaceResult?) {
        clearPlaceSearch()
        viewModelScope.launch { app.weather.setLocation(place?.toLocation()) }
    }

    fun checkNow() {
        ReminderScheduler.runNow(app)
    }

    // ---- Yedekleme ----

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun dismissMessage() {
        _message.value = null
    }

    fun exportBackup(target: Uri) = runTask {
        val r = withContext(Dispatchers.IO) { backup.export(target) }
        val skipped = if (r.skippedPhotos > 0) {
            " ${r.skippedPhotos} fotoğrafın dosyası bulunamadığı için atlandı."
        } else {
            ""
        }
        "Yedek oluşturuldu: ${r.photos} fotoğraf dahil edildi.$skipped"
    }

    fun restoreBackup(source: Uri) = runTask {
        val r = withContext(Dispatchers.IO) { backup.restore(source) }
        val skipped = if (r.skippedPhotos > 0) {
            " ${r.skippedPhotos} fotoğraf dosyası yedekte bulunamadığı için geri gelmedi."
        } else {
            ""
        }
        "Yedek geri yüklendi: ${r.photos} fotoğraf geri getirildi.$skipped"
    }

    private fun runTask(block: suspend () -> String) {
        viewModelScope.launch {
            _busy.value = true
            _message.value = try {
                block()
            } catch (e: BackupException) {
                e.message
            } catch (e: Exception) {
                "İşlem tamamlanamadı. Ayrıntı: ${e.message ?: e.javaClass.simpleName}"
            }
            _busy.value = false
        }
    }
}
