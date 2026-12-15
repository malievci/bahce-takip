package com.bahce.takip.ui

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.bahce.takip.MainActivity
import com.bahce.takip.data.Category
import com.bahce.takip.data.MaintenanceRecord
import com.bahce.takip.data.MaintenanceType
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
    private fun home(trees: List<Tree>, tasks: List<TaskItem>, gardenCount: Int, query: String = "") {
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
            initialQuery = query
        )
    }

    private fun task(tree: Tree, type: MaintenanceType, daysFromToday: Long): TaskItem {
        val today = LocalDate.now()
        return TaskItem(
            record = MaintenanceRecord(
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
