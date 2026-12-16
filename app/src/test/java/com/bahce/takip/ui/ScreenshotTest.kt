package com.bahce.takip.ui

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.bahce.takip.data.DateSource
import com.bahce.takip.data.IntervalUnit
import com.bahce.takip.data.ReminderSettings
import com.bahce.takip.data.Species
import com.bahce.takip.data.SpeciesTask
import com.bahce.takip.data.SpeciesWithCount
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.bahce.takip.MainActivity
import com.bahce.takip.data.Category
import com.bahce.takip.data.CurrentWeather
import com.bahce.takip.data.GardenCell
import com.bahce.takip.data.GeneralKind
import com.bahce.takip.data.GeneralNote
import com.bahce.takip.data.MaintenanceRecord
import com.bahce.takip.data.MaintenanceType
import com.bahce.takip.data.Season
import com.bahce.takip.data.TimeOfDay
import com.bahce.takip.data.Weather
import com.bahce.takip.data.Tree
import com.bahce.takip.ui.theme.BahceTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/**
 * Ekran görüntüleri: ekranlar örnek veriyle emülatörsüz çizilir ve
 * app/build/outputs/roborazzi/ altına PNG olarak yazılır (CI'da "ekran-goruntuleri" artifact'i).
 *
 * Bu testler görüntüyü karşılaştırmaz, yalnızca üretir: amaç arayüzü telefona kurmadan görebilmek.
 * Ekran boyutu yaklaşık bir Pixel 7 (411 x 891 dp).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun acilis() = capture("01_acilis", withBackdrop = false) { SplashScreen() }

    @Test
    fun anaSayfa_ilkKurulum() = capture("02_ana_sayfa_bos") {
        home(trees = emptyList(), tasks = emptyList(), gardenCount = 0)
    }

    @Test
    fun anaSayfa_azBitki_gecikmisIs() = capture("03_ana_sayfa_az_bitki") {
        val trees = sampleTrees.take(3)
        home(
            trees = trees,
            tasks = listOf(task(trees[0], MaintenanceType.ILACLAMA, -2), task(trees[1], MaintenanceType.SULAMA, 3)),
            gardenCount = 2
        )
    }

    @Test
    fun anaSayfa_cokBitki_aramaKutusu() = capture("04_ana_sayfa_cok_bitki") {
        home(
            trees = sampleTrees,
            tasks = listOf(task(sampleTrees[2], MaintenanceType.GUBRELEME, 4), task(sampleTrees[5], MaintenanceType.SULAMA, 6)),
            gardenCount = 5
        )
    }

    @Test
    fun anaSayfa_arama() = capture("05_ana_sayfa_arama") {
        home(trees = sampleTrees, tasks = emptyList(), gardenCount = 0, query = "zey")
    }

    @Test
    fun anaSayfa_aramaSonucYok() = capture("06_ana_sayfa_arama_sonuc_yok") {
        home(trees = sampleTrees, tasks = emptyList(), gardenCount = 0, query = "kaktüs")
    }

    @Test
    @Config(qualifiers = "+night")
    fun anaSayfa_koyuTema() = capture("07_ana_sayfa_koyu") {
        home(
            trees = sampleTrees,
            tasks = listOf(task(sampleTrees[0], MaintenanceType.BUDAMA, 0)),
            gardenCount = 0
        )
    }

    // ---- Takip ----

    @Test
    fun takip_yapilacaklar() = capture("08_takip_yapilacaklar") {
        TrackerContent(
            tasks = listOf(
                task(sampleTrees[0], MaintenanceType.ILACLAMA, -3, id = 1),
                task(sampleTrees[5], MaintenanceType.SULAMA, 0, id = 2),
                task(sampleTrees[2], MaintenanceType.GUBRELEME, 1, id = 3),
                task(sampleTrees[3], MaintenanceType.BUDAMA, 12, id = 4)
            ),
            notes = sampleNotes,
            onBack = {}, onOpenTree = {}, onDone = {}, onAddNote = {}, onNoteLongPress = {}
        )
    }

    @Test
    fun takip_bos() = capture("09_takip_bos") {
        TrackerContent(
            tasks = emptyList(), notes = emptyList(),
            onBack = {}, onOpenTree = {}, onDone = {}, onAddNote = {}, onNoteLongPress = {}
        )
    }

    @Test
    fun takip_genelNotlar() = capture("10_takip_genel_notlar") {
        TrackerContent(
            tasks = emptyList(), notes = sampleNotes,
            onBack = {}, onOpenTree = {}, onDone = {}, onAddNote = {}, onNoteLongPress = {},
            initialTab = 1
        )
    }

    @Test
    @Config(qualifiers = "+night")
    fun takip_koyuTema() = capture("11_takip_koyu") {
        TrackerContent(
            tasks = listOf(
                task(sampleTrees[0], MaintenanceType.ILACLAMA, -3, id = 1),
                task(sampleTrees[2], MaintenanceType.GUBRELEME, 1, id = 2)
            ),
            notes = sampleNotes,
            onBack = {}, onOpenTree = {}, onDone = {}, onAddNote = {}, onNoteLongPress = {}
        )
    }

    // ---- Ana sayfa: hava durumu ----

    private fun weather(kind: Weather, temp: Double, day: Boolean = true, place: String = "Urla, İzmir") =
        CurrentWeather(place, kind, temp, day, fetchedAt = 0)

    @Test
    fun anaSayfa_havaYagmurlu() = capture("23_ana_sayfa_yagmurlu") {
        home(
            trees = sampleTrees,
            tasks = listOf(task(sampleTrees[2], MaintenanceType.GUBRELEME, 4)),
            gardenCount = 5,
            weather = weather(Weather.YAGMUR, 14.4)
        )
    }

    @Test
    fun anaSayfa_havaAcik() = capture("24_ana_sayfa_gunesli") {
        home(trees = sampleTrees.take(4), tasks = emptyList(), gardenCount = 2, weather = weather(Weather.ACIK, 27.6))
    }

    @Test
    fun anaSayfa_havaKarli() = capture("25_ana_sayfa_karli") {
        home(trees = sampleTrees.take(4), tasks = emptyList(), gardenCount = 2, weather = weather(Weather.KAR, -2.3, place = "Erzurum"))
    }

    @Test
    @Config(qualifiers = "+night")
    fun anaSayfa_havaGeceKoyu() = capture("26_ana_sayfa_gece_koyu") {
        home(trees = sampleTrees, tasks = emptyList(), gardenCount = 5, weather = weather(Weather.ACIK, 9.0, day = false))
    }

    @Test
    fun bahceOyunu_gercekHavaSisli() = capture("27_bahce_sisli") {
        garden(sampleCells, sampleStatus, moment = GardenMoment(Season.SONBAHAR, TimeOfDay.SABAH, Weather.SISLI))
    }

    // ---- Bahçe Oyunu ----

    @Test
    fun bahceOyunu() = capture("12_bahce_oyunu") { garden(sampleCells, sampleStatus) }

    @Test
    fun bahceOyunu_secili() = capture("13_bahce_oyunu_secili") {
        // Bodur elma: bakımı 3 gün gecikmiş, solgun
        garden(sampleCells, sampleStatus, selectedId = 2)
    }

    @Test
    fun bahceOyunu_seciliHarici() = capture("14_bahce_oyunu_secili_harici") {
        garden(sampleCells, sampleStatus, selectedId = 5)
    }

    @Test
    fun bahceOyunu_tasima() = capture("15_bahce_oyunu_tasima") {
        garden(sampleCells, sampleStatus, movingId = 1)
    }

    @Test
    fun bahceOyunu_bos() = capture("16_bahce_oyunu_bos") { garden(emptyList(), emptyMap()) }

    @Test
    @Config(qualifiers = "+night")
    fun bahceOyunu_koyuTema() = capture("17_bahce_oyunu_gece") {
        garden(sampleCells, sampleStatus, moment = GardenMoment(Season.YAZ, TimeOfDay.GECE, Weather.ACIK))
    }

    @Test
    fun bahceOyunu_ilkbaharSabah() = capture("18_bahce_ilkbahar_sabah") {
        garden(sampleCells, sampleStatus, moment = GardenMoment(Season.ILKBAHAR, TimeOfDay.SABAH, Weather.ACIK))
    }

    @Test
    fun bahceOyunu_sonbaharAksam() = capture("19_bahce_sonbahar_aksam") {
        garden(sampleCells, sampleStatus, moment = GardenMoment(Season.SONBAHAR, TimeOfDay.AKSAM, Weather.ACIK))
    }

    @Test
    fun bahceOyunu_kisKarli() = capture("20_bahce_kis_karli") {
        garden(sampleCells, sampleStatus, moment = GardenMoment(Season.KIS, TimeOfDay.OGLE, Weather.KAR))
    }

    @Test
    fun bahceOyunu_yagmurlu() = capture("21_bahce_yagmurlu") {
        garden(sampleCells, sampleStatus, moment = GardenMoment(Season.ILKBAHAR, TimeOfDay.OGLE, Weather.YAGMUR))
    }

    @Test
    fun bahceOyunu_canlanma() = capture("22_bahce_canlanma") {
        // Bahçe zeytini (id 1) ve Domates (id 6) bakımı yapılıp yeni canlandı: parıltı
        garden(sampleCells, sampleStatus, revived = setOf(1L, 6L))
    }

    // ---- Ekleme sayfaları (+) ----

    private val sampleSpecies = listOf(
        Species(id = 1, name = "Zeytin", latinName = "Olea europaea"),
        Species(id = 2, name = "Elma", latinName = "Malus domestica")
    )

    @Test
    fun yeniBitki() = capture("28_yeni_bitki") {
        TreeFormContent(
            existing = null, speciesList = sampleSpecies, saving = false,
            onBack = {}, onSave = {}, onCreateSpecies = { _, _, _ -> }
        )
    }

    @Test
    fun bitkiDuzenle() = capture("29_bitki_duzenle") {
        TreeFormContent(
            existing = sampleTrees[0].copy(speciesId = 1, location = "Ön bahçe, kapının solu"),
            speciesList = sampleSpecies, saving = false,
            onBack = {}, onSave = {}, onCreateSpecies = { _, _, _ -> }
        )
    }

    @Test
    @Config(qualifiers = "+night")
    fun yeniBitki_koyu() = capture("30_yeni_bitki_koyu") {
        TreeFormContent(
            existing = null, speciesList = sampleSpecies, saving = false,
            onBack = {}, onSave = {}, onCreateSpecies = { _, _, _ -> },
            initialCategory = Category.CICEK
        )
    }

    @Test
    fun bakimYeni() = capture("31_bakim_yeni") {
        MaintenanceFormContent(
            treeId = 1, treeName = "Bahçe zeytini", existing = null, saving = false,
            onBack = {}, onDelete = {}, onSave = {}
        )
    }

    @Test
    fun bakimDuzenle() = capture("32_bakim_duzenle") {
        val today = LocalDate.now()
        MaintenanceFormContent(
            treeId = 1, treeName = "Bahçe zeytini",
            existing = MaintenanceRecord(
                id = 5, treeId = 1, type = MaintenanceType.GUBRELEME.name,
                productName = "Organik solucan gübresi", dose = "2 kg",
                date = today.toString(), nextDueDate = today.plusWeeks(3).toString(),
                note = "Yağmurdan önce verildi."
            ),
            saving = false, onBack = {}, onDelete = {}, onSave = {}
        )
    }

    @Test
    fun fotografEkle() = capture("33_fotograf_ekle", withBackdrop = false) {
        FormSurface {
            AddPhotoContent(
                image = null, checked = true,
                dateIso = LocalDate.now().minusDays(3).toString(), source = DateSource.EXIF,
                note = "", onNoteChange = {}, onPickDate = {}, onCancel = {}, onSave = {}
            )
        }
    }

    @Test
    fun fotografKaynagi() = capture("34_fotograf_kaynagi") {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f))) {
            Surface(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(Modifier.padding(top = 28.dp)) {
                    PhotoSourceOptions(onGallery = {}, onCamera = {})
                }
            }
        }
    }

    @Test
    fun yeniNot() = capture("35_yeni_not", withBackdrop = false) {
        FormSurface {
            NoteFormContent(
                treeName = "Kırmızı gül", dateIso = LocalDate.now().toString(), text = "",
                onTextChange = {}, onPickDate = {}, onCancel = {}, onSave = {}
            )
        }
    }

    @Test
    fun genelNotPlan() = capture("36_genel_not_plan", withBackdrop = false) {
        FormSurface {
            GeneralNoteFormContent(
                kind = GeneralKind.PLAN, onKindChange = {},
                dateIso = LocalDate.now().plusDays(20).toString(), onPickDate = {},
                text = "Sonbaharda arka bahçeye iki fidan dikilecek.", onTextChange = {},
                photo = null, hasPhoto = true, onPickPhoto = {}, onRemovePhoto = {},
                onCancel = {}, onSave = {}
            )
        }
    }

    @Test
    fun yeniTur() = capture("37_yeni_tur") {
        SpeciesEditorContent(
            isNew = true, name = "Zey", onNameChange = {}, latin = "", onLatinChange = {},
            notes = "", onNotesChange = {}, tasks = emptyList(), treeCount = 0,
            onBack = {}, onDelete = {}, onSave = {}, onAddTask = {}, onOpenTask = {}, onApply = {}
        )
    }

    @Test
    fun turSablonlu() = capture("38_tur_sablonlu") {
        SpeciesEditorContent(
            isNew = false, name = "Zeytin", onNameChange = {}, latin = "Olea europaea", onLatinChange = {},
            notes = "", onNotesChange = {},
            tasks = listOf(
                SpeciesTask(id = 1, speciesId = 1, type = MaintenanceType.SULAMA.name, intervalValue = 2, intervalUnit = IntervalUnit.WEEK.name),
                SpeciesTask(id = 2, speciesId = 1, type = MaintenanceType.GUBRELEME.name, intervalValue = 3, intervalUnit = IntervalUnit.MONTH.name, productName = "Solucan gübresi", dose = "2 kg"),
                SpeciesTask(id = 3, speciesId = 1, type = MaintenanceType.BUDAMA.name, intervalValue = 1, intervalUnit = IntervalUnit.YEAR.name)
            ),
            treeCount = 2,
            onBack = {}, onDelete = {}, onSave = {}, onAddTask = {}, onOpenTask = {}, onApply = {}
        )
    }

    @Test
    fun sablonEkle() = capture("39_sablon_ekle", withBackdrop = false) {
        FormSurface {
            TaskFormContent(
                isNew = true, speciesName = "Zeytin",
                type = MaintenanceType.ILACLAMA.name, onTypeChange = {},
                valueText = "3", onValueChange = {},
                unit = IntervalUnit.WEEK.name, onUnitChange = {},
                product = "Bakırlı ilaç", onProductChange = {}, dose = "", onDoseChange = {},
                usedTypes = setOf(MaintenanceType.SULAMA.name),
                onCancel = {}, onDelete = null, onSave = {}
            )
        }
    }

    // ---- Ayarlar ----

    @Composable
    private fun settings(
        enabled: Boolean = true,
        systemEnabled: Boolean = true,
        location: String? = "Urla, İzmir"
    ) {
        SettingsContent(
            settings = ReminderSettings(enabled = enabled, hour = 9, minute = 0),
            systemEnabled = systemEnabled, gardenAnimations = true, locationName = location,
            onBack = {}, onOpenSpecies = {}, onLocation = {}, onAnimationsChange = {},
            onNotificationsChange = {}, onTime = {}, onOpenSystemSettings = {}, onCheckNow = {},
            onExport = {}, onRestore = {}
        )
    }

    @Test
    fun ayarlar() = capture("40_ayarlar") { settings() }

    @Test
    fun ayarlar_telefonBildirimiKapali() = capture("41_ayarlar_uyari") {
        settings(systemEnabled = false, location = null)
    }

    @Test
    @Config(qualifiers = "+night")
    fun ayarlar_koyu() = capture("42_ayarlar_koyu") { settings(enabled = false) }

    // ---- Kategori ve türler ----

    private val orchard = listOf(
        tree(11, "Bahçe zeytini", "Zeytin", Category.AGAC, "Ön bahçe"),
        tree(12, "Kapı zeytini", "Zeytin", Category.AGAC, null),
        tree(13, "Yaşlı zeytin", "Zeytin", Category.AGAC, "Arka bahçe"),
        tree(14, "Bodur elma", "Elma", Category.AGAC, "Arka bahçe"),
        tree(15, "Kırmızı elma", "Elma", Category.AGAC, null),
        tree(16, "Limon", "Limon", Category.AGAC, "Balkon"),
        tree(17, "Fidan", "", Category.AGAC, "Sera")
    )

    @Test
    fun kategori_agaclar() = capture("43_kategori_agaclar") {
        CategoryContent(
            category = Category.AGAC, trees = orchard,
            tasks = listOf(task(orchard[0], MaintenanceType.ILACLAMA, -2, id = 1), task(orchard[3], MaintenanceType.SULAMA, 0, id = 2)),
            onBack = {}, onOpen = {}, onLongPress = {}, onAdd = {}
        )
    }

    @Test
    fun kategori_bos() = capture("44_kategori_bos") {
        CategoryContent(
            category = Category.BOSTAN, trees = emptyList(), tasks = emptyList(),
            onBack = {}, onOpen = {}, onLongPress = {}, onAdd = {}
        )
    }

    @Test
    @Config(qualifiers = "+night")
    fun kategori_koyu() = capture("45_kategori_cicekler_koyu") {
        CategoryContent(
            category = Category.CICEK,
            trees = listOf(
                tree(21, "Kırmızı gül", "Gül", Category.CICEK, "Balkon"),
                tree(22, "Beyaz gül", "Gül", Category.CICEK, null),
                tree(23, "Lavanta", "Lavanta", Category.CICEK, "Yol kenarı")
            ),
            tasks = emptyList(),
            onBack = {}, onOpen = {}, onLongPress = {}, onAdd = {}
        )
    }

    @Test
    fun turler() = capture("46_turler") {
        SpeciesListContent(
            list = listOf(
                SpeciesWithCount(Species(id = 1, name = "Zeytin", latinName = "Olea europaea"), 3),
                SpeciesWithCount(Species(id = 2, name = "Elma", latinName = "Malus domestica"), 2),
                SpeciesWithCount(Species(id = 3, name = "Gül", latinName = "Rosa"), 1),
                SpeciesWithCount(Species(id = 4, name = "Domates", latinName = "Solanum lycopersicum"), 1),
                SpeciesWithCount(Species(id = 5, name = "Lavanta", latinName = "Lavandula"), 0),
                SpeciesWithCount(Species(id = 6, name = "Nar", latinName = null), 0)
            ),
            onBack = {}, onOpen = {}
        )
    }

    @Test
    fun turler_bos() = capture("47_turler_bos") {
        SpeciesListContent(list = emptyList(), onBack = {}, onOpen = {})
    }

    // ---- yardımcılar ----

    /** Uygulamadaki gibi: tema, arkada soluk ikon görseli ve ekran. */
    private fun capture(name: String, withBackdrop: Boolean = true, content: @Composable () -> Unit) {
        compose.setContent {
            BahceTheme {
                Box(Modifier.fillMaxSize()) {
                    if (withBackdrop) IconArtBackground(fade = MainActivity.APP_BACKGROUND_FADE)
                    content()
                }
            }
        }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    @Composable
    private fun garden(
        cells: List<GardenCell>,
        status: Map<Long, Long>,
        selectedId: Long? = null,
        movingId: Long? = null,
        moment: GardenMoment = GardenMoment(Season.YAZ, TimeOfDay.OGLE, Weather.ACIK),
        revived: Set<Long> = emptySet()
    ) {
        GardenContent(
            cells = cells, trees = sampleTrees, status = status,
            selectedId = selectedId, movingId = movingId,
            moment = moment, revived = revived,
            onBack = {}, onCancelMove = {}, onCellClick = { _, _, _ -> }, onCloseInfo = {},
            onOpenTree = {}, onMove = {}, onRemove = {},
            animate = false
        )
    }

    @Composable
    private fun home(
        trees: List<Tree>,
        tasks: List<TaskItem>,
        gardenCount: Int,
        query: String = "",
        weather: CurrentWeather? = null
    ) {
        HomeContent(
            trees = trees,
            tasks = tasks,
            gardenCount = gardenCount,
            onAdd = {},
            onOpen = {},
            onLongPress = {},
            onSettings = {},
            onGarden = {},
            onTracker = {},
            weather = weather,
            animate = false,
            initialQuery = query
        )
    }

    /** [id]: Takip listesi kayıt id'sini anahtar olarak kullanır, aynı listede benzersiz olmalı. */
    private fun task(tree: Tree, type: MaintenanceType, daysFromToday: Long, id: Long = 0): TaskItem {
        val today = LocalDate.now()
        return TaskItem(
            record = MaintenanceRecord(
                id = id,
                treeId = tree.id,
                type = type.name,
                date = today.minusDays(30).toString(),
                nextDueDate = today.plusDays(daysFromToday).toString()
            ),
            treeName = tree.name,
            treeId = tree.id
        )
    }

    private val sampleTrees = listOf(
        tree(1, "Bahçe zeytini", "Zeytin", Category.AGAC, "Ön bahçe"),
        tree(2, "Kapı zeytini", "Zeytin", Category.AGAC, null),
        tree(3, "Bodur elma", "Elma", Category.AGAC, "Arka bahçe"),
        tree(4, "Kırmızı gül", "Gül", Category.CICEK, "Balkon"),
        tree(5, "Lavanta", "Lavanta", Category.CICEK, null),
        tree(6, "Domates", "Domates", Category.BOSTAN, "Sera"),
        tree(7, "Sivri biber", "Biber", Category.BOSTAN, "Sera")
    )

    private val sampleNotes = listOf(
        GeneralNote(
            id = 1, kind = GeneralKind.PLAN, date = LocalDate.now().plusDays(10).toString(),
            text = "Sonbaharda arka bahçeye iki fidan dikilecek. Toprak önceden hazırlanmalı."
        ),
        GeneralNote(id = 2, kind = GeneralKind.NOT, date = LocalDate.now().minusDays(2).toString(), text = "Dün gece kırağı düştü, seradaki fideler iyi.")
    )

    /**
     * Izgara: sağlıklı, solgun (3 gün gecikmiş) ve kuruyan (10 gün gecikmiş) gerçek bitkiler,
     * ağaç, çiçek ve bostan çeşitleri ve iki harici bitki.
     */
    private val sampleCells = listOf(
        GardenCell(id = 1, gridX = 0, gridY = 0, treeId = 1),
        GardenCell(id = 2, gridX = 1, gridY = 0, treeId = 3),
        GardenCell(id = 3, gridX = 3, gridY = 1, treeId = 4),
        GardenCell(id = 4, gridX = 5, gridY = 2, treeId = 6),
        GardenCell(id = 5, gridX = 2, gridY = 3, treeId = null, extraName = "Ortanca", extraSpecies = "Hydrangea"),
        GardenCell(id = 6, gridX = 4, gridY = 0, treeId = 2),
        GardenCell(id = 7, gridX = 2, gridY = 1, treeId = 5),
        GardenCell(id = 8, gridX = 4, gridY = 2, treeId = 7),
        GardenCell(id = 9, gridX = 0, gridY = 3, treeId = null, extraName = "Limon", extraSpecies = null)
    )
    private val sampleStatus = mapOf(1L to 5L, 2L to 12L, 3L to -3L, 4L to -10L, 5L to 2L, 6L to 0L, 7L to -2L)

    private fun tree(id: Long, name: String, type: String, category: String, location: String?) =
        Tree(
            id = id,
            name = name,
            type = type,
            plantingDate = "2020-03-01",
            coverPhotoPath = null,
            location = location,
            category = category
        )
}
