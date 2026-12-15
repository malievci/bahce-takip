package com.bahce.takip.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.bahce.takip.reminders.ReminderScheduler
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class BackupException(message: String) : Exception(message)

data class BackupResult(val photos: Int, val skippedPhotos: Int)

/**
 * Tüm verileri (bitkiler, fotoğraflar, bakım kayıtları, türler, ayarlar) tek bir zip dosyasına yazar
 * ve geri yükler. Biçim (formatVersion 1):
 *   manifest.json  uygulama sürümü, biçim sürümü, veritabanı sürümü, oluşturulma tarihi
 *   data.json      tüm satırlar; fotoğraf referansları "photos/<ad>" biçiminde
 *   photos/        fotoğraf dosyaları
 * Hatırlatıcı günlüğü (reminder_log) yedeğe girmez; hatırlatıcılar veriden yeniden hesaplanır.
 */
class BackupManager(
    private val context: Context,
    private val db: AppDatabase,
    private val settings: SettingsRepository,
    private val appVersion: String
) {
    private val photosDir = File(context.filesDir, "photos")
    private val tmpDir = File(context.cacheDir, "restore_tmp")

    companion object {
        const val FORMAT_VERSION = 1
        const val PHOTO_PREFIX = "photos/"
        private const val APP_ID = "BahceTakip"
    }

    // ------------------------------------------------------------------
    // Dışa aktarma
    // ------------------------------------------------------------------

    suspend fun export(target: Uri): BackupResult {
        val dao = db.treeDao()
        val species = dao.getAllSpecies()
        val tasks = dao.getAllSpeciesTasks()
        val trees = dao.getAllTrees()
        val photos = dao.getAllPhotos()
        val records = dao.listAllMaintenance()
        val notes = dao.getAllNotes()
        val cells = dao.getAllCells()
        val generals = dao.getAllGeneral()
        val s = settings.get()
        val location = settings.weatherLocation.first()

        // Her dosya zip'e bir kez yazılır: mutlak yol -> zip içindeki ad
        val files = LinkedHashMap<String, String>()
        fun entryFor(path: String?): String? {
            if (path.isNullOrBlank()) return null
            val f = File(path)
            if (!f.isFile) return null
            return files.getOrPut(f.absolutePath) { PHOTO_PREFIX + f.name }
        }

        var skipped = 0
        val photoArr = JSONArray()
        for (p in photos) {
            val entry = entryFor(p.filePath)
            if (entry == null) {
                skipped++
                continue
            }
            photoArr.put(
                obj(
                    "id" to p.id,
                    "treeId" to p.treeId,
                    "file" to entry,
                    "takenDate" to p.takenDate,
                    "note" to p.note,
                    "dateSource" to p.dateSource,
                    "createdAt" to p.createdAt
                )
            )
        }

        val treeArr = JSONArray()
        for (t in trees) {
            treeArr.put(
                obj(
                    "id" to t.id,
                    "name" to t.name,
                    "type" to t.type,
                    "plantingDate" to t.plantingDate,
                    "cover" to entryFor(t.coverPhotoPath),
                    "speciesId" to t.speciesId,
                    "location" to t.location,
                    "category" to t.category,
                    "createdAt" to t.createdAt
                )
            )
        }

        val speciesArr = JSONArray()
        for (sp in species) {
            speciesArr.put(
                obj(
                    "id" to sp.id,
                    "name" to sp.name,
                    "latinName" to sp.latinName,
                    "notes" to sp.notes,
                    "createdAt" to sp.createdAt
                )
            )
        }

        val taskArr = JSONArray()
        for (t in tasks) {
            taskArr.put(
                obj(
                    "id" to t.id,
                    "speciesId" to t.speciesId,
                    "type" to t.type,
                    "intervalValue" to t.intervalValue,
                    "intervalUnit" to t.intervalUnit,
                    "productName" to t.productName,
                    "dose" to t.dose
                )
            )
        }

        val recordArr = JSONArray()
        for (r in records) {
            recordArr.put(
                obj(
                    "id" to r.id,
                    "treeId" to r.treeId,
                    "type" to r.type,
                    "productName" to r.productName,
                    "dose" to r.dose,
                    "date" to r.date,
                    "nextDueDate" to r.nextDueDate,
                    "note" to r.note,
                    "createdAt" to r.createdAt
                )
            )
        }

        val noteArr = JSONArray()
        for (n in notes) {
            noteArr.put(
                obj(
                    "id" to n.id,
                    "treeId" to n.treeId,
                    "date" to n.date,
                    "text" to n.text,
                    "createdAt" to n.createdAt
                )
            )
        }

        val gardenArr = JSONArray()
        for (c in cells) {
            gardenArr.put(
                obj(
                    "id" to c.id,
                    "gridX" to c.gridX,
                    "gridY" to c.gridY,
                    "treeId" to c.treeId,
                    "extraName" to c.extraName,
                    "extraSpecies" to c.extraSpecies
                )
            )
        }

        val generalArr = JSONArray()
        for (g in generals) {
            generalArr.put(
                obj(
                    "id" to g.id,
                    "kind" to g.kind,
                    "date" to g.date,
                    "text" to g.text,
                    "photo" to entryFor(g.photoPath),
                    "createdAt" to g.createdAt
                )
            )
        }

        val data = obj(
            "settings" to obj(
                "enabled" to s.enabled, "hour" to s.hour, "minute" to s.minute,
                "location" to location?.let {
                    obj("name" to it.name, "latitude" to it.latitude, "longitude" to it.longitude)
                }
            ),
            "species" to speciesArr,
            "species_tasks" to taskArr,
            "trees" to treeArr,
            "photos" to photoArr,
            "maintenance" to recordArr,
            "notes" to noteArr,
            "garden" to gardenArr,
            "general" to generalArr
        )
        val manifest = obj(
            "app" to APP_ID,
            "appVersion" to appVersion,
            "formatVersion" to FORMAT_VERSION,
            "dbVersion" to db.openHelper.readableDatabase.version,
            "createdAt" to Instant.now().toString()
        )

        val os = context.contentResolver.openOutputStream(target)
            ?: throw BackupException("Yedek dosyası oluşturulamadı")
        os.use { out ->
            ZipOutputStream(out.buffered()).use { zip ->
                zip.putText("manifest.json", manifest.toString())
                zip.putText("data.json", data.toString())
                for ((path, name) in files) {
                    zip.putNextEntry(ZipEntry(name))
                    File(path).inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
        }
        return BackupResult(photos = files.size, skippedPhotos = skipped)
    }

    // ------------------------------------------------------------------
    // Geri yükleme (mevcut veriyi değiştirir)
    // ------------------------------------------------------------------

    suspend fun restore(source: Uri): BackupResult {
        tmpDir.deleteRecursively()
        tmpDir.mkdirs()
        try {
            var manifestText: String? = null
            var dataText: String? = null
            val extracted = HashSet<String>()

            // 1) Zip'i geçici klasöre aç. Fotoğraflar yalnızca dosya adıyla yazılır (yol kaçışı engellenir).
            val input = context.contentResolver.openInputStream(source)
                ?: throw BackupException("Yedek dosyası açılamadı")
            input.use { raw ->
                ZipInputStream(raw.buffered()).use { zip ->
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        val name = entry.name
                        if (!entry.isDirectory) {
                            when {
                                name == "manifest.json" -> manifestText = zip.readBytes().toString(Charsets.UTF_8)
                                name == "data.json" -> dataText = zip.readBytes().toString(Charsets.UTF_8)
                                name.startsWith(PHOTO_PREFIX) -> {
                                    val safe = File(name).name
                                    if (safe.isNotBlank() && safe != "." && safe != "..") {
                                        File(tmpDir, safe).outputStream().use { zip.copyTo(it) }
                                        extracted += safe
                                    }
                                }
                            }
                        }
                        zip.closeEntry()
                    }
                }
            }

            // 2) Biçim ve sürüm kontrolü
            val mText = manifestText ?: throw BackupException("Bu dosya bir Bahçe Takip yedeği değil")
            val dText = dataText ?: throw BackupException("Yedek verisi eksik")
            val manifest = try {
                JSONObject(mText)
            } catch (e: JSONException) {
                throw BackupException("Yedek dosyası bozuk")
            }
            if (manifest.optString("app") != APP_ID) {
                throw BackupException("Bu dosya bir Bahçe Takip yedeği değil")
            }
            if (manifest.optInt("formatVersion") != FORMAT_VERSION) {
                throw BackupException("Bu yedek biçimi bu uygulama sürümü tarafından desteklenmiyor")
            }
            if (manifest.optInt("dbVersion") > db.openHelper.readableDatabase.version) {
                throw BackupException(
                    "Bu yedek daha yeni bir uygulama sürümünden oluşturulmuş, önce uygulamayı güncelleyin."
                )
            }

            val parsed = try {
                parseBackupData(JSONObject(dText), extracted, photosDir)
            } catch (e: JSONException) {
                throw BackupException("Yedek verisi bozuk")
            }

            // 3) Veritabanı tek işlemde yazılır; bir hata olursa işlem geri alınır, mevcut veri korunur
            db.withTransaction {
                db.clearAllTables()
                val dao = db.treeDao()
                dao.insertAllSpecies(parsed.species)
                dao.insertAllSpeciesTasks(parsed.tasks)
                dao.insertAllTrees(parsed.trees)
                dao.insertAllPhotos(parsed.photos)
                dao.insertAllMaintenance(parsed.records)
                dao.insertAllNotes(parsed.notes)
                dao.insertAllCells(parsed.garden)
                dao.insertAllGeneral(parsed.general)
            }

            // 4) Veritabanı başarılıysa fotoğraflar asıl klasöre taşınır
            photosDir.deleteRecursively()
            photosDir.mkdirs()
            for (name in extracted) {
                val from = File(tmpDir, name)
                val to = File(photosDir, name)
                if (!from.renameTo(to)) from.copyTo(to, overwrite = true)
            }

            // 5) Ayarlar ve günlük hatırlatıcı işi
            settings.setEnabled(parsed.settings.enabled)
            settings.setTime(parsed.settings.hour, parsed.settings.minute)
            // Yedekte konum varsa geri yüklenir; yoksa (eski yedek) mevcut konum korunur.
            parsed.location?.let { settings.setWeatherLocation(it) }
            if (parsed.settings.enabled) {
                ReminderScheduler.schedule(
                    context, parsed.settings.hour, parsed.settings.minute, replace = true
                )
            } else {
                ReminderScheduler.cancel(context)
            }

            return BackupResult(photos = parsed.photos.size, skippedPhotos = parsed.skippedPhotos)
        } finally {
            tmpDir.deleteRecursively()
        }
    }

    private fun ZipOutputStream.putText(name: String, text: String) {
        putNextEntry(ZipEntry(name))
        write(text.toByteArray(Charsets.UTF_8))
        closeEntry()
    }
}

internal class Parsed(
    val settings: ReminderSettings,
    val species: List<Species>,
    val tasks: List<SpeciesTask>,
    val trees: List<Tree>,
    val photos: List<TreePhoto>,
    val records: List<MaintenanceRecord>,
    val notes: List<PlantNote>,
    val garden: List<GardenCell>,
    val general: List<GeneralNote>,
    val skippedPhotos: Int,
    val location: WeatherLocation? = null
)

/**
 * data.json içeriğini satırlara çevirir. [extracted] zip'ten çıkarılan fotoğraf dosya adlarıdır;
 * dosyası olmayan fotoğraflar atlanır ve sayılır. Yollar [photosDir] altına göre kurulur.
 */
internal fun parseBackupData(data: JSONObject, extracted: Set<String>, photosDir: File): Parsed {
    fun pathOf(name: String) = File(photosDir, name).absolutePath

    val st = data.getJSONObject("settings")
    val settings = ReminderSettings(
        enabled = st.getBoolean("enabled"),
        hour = st.getInt("hour"),
        minute = st.getInt("minute")
    )
    val location = st.optJSONObject("location")?.let {
        WeatherLocation(it.getString("name"), it.getDouble("latitude"), it.getDouble("longitude"))
    }

    val species = mutableListOf<Species>()
    data.getJSONArray("species").each { o ->
        species += Species(
            id = o.getLong("id"),
            name = o.getString("name"),
            latinName = o.str("latinName"),
            notes = o.str("notes"),
            createdAt = o.getLong("createdAt")
        )
    }

    val tasks = mutableListOf<SpeciesTask>()
    data.getJSONArray("species_tasks").each { o ->
        tasks += SpeciesTask(
            id = o.getLong("id"),
            speciesId = o.getLong("speciesId"),
            type = o.getString("type"),
            intervalValue = o.getInt("intervalValue"),
            intervalUnit = o.getString("intervalUnit"),
            productName = o.str("productName"),
            dose = o.str("dose")
        )
    }

    val trees = mutableListOf<Tree>()
    data.getJSONArray("trees").each { o ->
        val coverName = o.str("cover")?.let { File(it).name }
        trees += Tree(
            id = o.getLong("id"),
            name = o.getString("name"),
            type = o.getString("type"),
            plantingDate = o.str("plantingDate"),
            coverPhotoPath = coverName?.takeIf { it in extracted }?.let { pathOf(it) },
            speciesId = o.lng("speciesId"),
            location = o.str("location"),
            // 0.11.0 öncesi yedeklerde kategori yoktur, varsayılan Ağaç kabul edilir
            category = o.str("category")?.takeIf { it in Category.all } ?: Category.AGAC,
            createdAt = o.getLong("createdAt")
        )
    }

    val photos = mutableListOf<TreePhoto>()
    var skipped = 0
    data.getJSONArray("photos").each { o ->
        val name = File(o.getString("file")).name
        if (name in extracted) {
            photos += TreePhoto(
                id = o.getLong("id"),
                treeId = o.getLong("treeId"),
                filePath = pathOf(name),
                takenDate = o.getString("takenDate"),
                note = o.str("note"),
                dateSource = o.getString("dateSource"),
                createdAt = o.getLong("createdAt")
            )
        } else {
            skipped++
        }
    }

    val records = mutableListOf<MaintenanceRecord>()
    data.getJSONArray("maintenance").each { o ->
        records += MaintenanceRecord(
            id = o.getLong("id"),
            treeId = o.getLong("treeId"),
            type = o.getString("type"),
            productName = o.str("productName"),
            dose = o.str("dose"),
            date = o.getString("date"),
            nextDueDate = o.str("nextDueDate"),
            note = o.str("note"),
            createdAt = o.getLong("createdAt")
        )
    }

    // Eski yedeklerde "notes" yoktur, bu durumda boş kabul edilir
    val notes = mutableListOf<PlantNote>()
    data.optJSONArray("notes")?.each { o ->
        notes += PlantNote(
            id = o.getLong("id"),
            treeId = o.getLong("treeId"),
            date = o.getString("date"),
            text = o.getString("text"),
            createdAt = o.getLong("createdAt")
        )
    }

    val garden = mutableListOf<GardenCell>()
    data.optJSONArray("garden")?.each { o ->
        garden += GardenCell(
            id = o.getLong("id"),
            gridX = o.getInt("gridX"),
            gridY = o.getInt("gridY"),
            treeId = o.lng("treeId"),
            extraName = o.str("extraName"),
            extraSpecies = o.str("extraSpecies")
        )
    }

    val general = mutableListOf<GeneralNote>()
    data.optJSONArray("general")?.each { o ->
        val photoName = o.str("photo")?.let { File(it).name }
        general += GeneralNote(
            id = o.getLong("id"),
            kind = o.getString("kind"),
            date = o.getString("date"),
            text = o.getString("text"),
            photoPath = photoName?.takeIf { it in extracted }?.let { pathOf(it) },
            createdAt = o.getLong("createdAt")
        )
    }

    return Parsed(settings, species, tasks, trees, photos, records, notes, garden, general, skipped, location)
}

private fun obj(vararg pairs: Pair<String, Any?>): JSONObject =
    JSONObject().apply {
        for ((k, v) in pairs) put(k, v ?: JSONObject.NULL)
    }

private fun JSONObject.str(key: String): String? = if (isNull(key)) null else getString(key)

private fun JSONObject.lng(key: String): Long? = if (isNull(key)) null else getLong(key)

private fun JSONArray.each(block: (JSONObject) -> Unit) {
    for (i in 0 until length()) block(getJSONObject(i))
}
