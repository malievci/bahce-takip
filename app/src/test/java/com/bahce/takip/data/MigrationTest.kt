package com.bahce.takip.data

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * İlk sürümün (v0.1, veritabanı 1) şemasıyla gerçek bir veritabanı kurar, uygulamanın kendi
 * AppDatabase.create() yoluyla açar. Room tüm migration'ları (1 -> 9) çalıştırır ve sonuçtaki
 * şemayı entity tanımlarıyla karşılaştırır: bir migration eksik ya da hatalıysa açılış hata verir.
 * Ardından eski verinin korunup doğru dönüştürüldüğü kontrol edilir.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class MigrationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    /** v0.1.0 şeması (git: "İlk commit", Entities.kt), Room'un ürettiği SQL ile aynı. */
    private fun createVersion1Database() {
        val file = context.getDatabasePath(DB_NAME)
        file.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `trees` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`name` TEXT NOT NULL, " +
                    "`type` TEXT NOT NULL, " +
                    "`plantingDate` TEXT, " +
                    "`coverPhotoPath` TEXT, " +
                    "`createdAt` INTEGER NOT NULL)"
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `tree_photos` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`treeId` INTEGER NOT NULL, " +
                    "`filePath` TEXT NOT NULL, " +
                    "`takenDate` TEXT NOT NULL, " +
                    "`note` TEXT, " +
                    "`createdAt` INTEGER NOT NULL, " +
                    "FOREIGN KEY(`treeId`) REFERENCES `trees`(`id`) " +
                    "ON UPDATE NO ACTION ON DELETE CASCADE )"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tree_photos_treeId` ON `tree_photos` (`treeId`)")

            // Aynı tür farklı yazımlarla ve türsüz bir ağaç
            db.execSQL(
                "INSERT INTO trees (id, name, type, plantingDate, coverPhotoPath, createdAt) VALUES " +
                    "(1, 'Bahçe zeytini', ' Zeytin ', '2015-04-01', '/photos/a.jpg', 100), " +
                    "(2, 'Kapı zeytini', 'zeytin', NULL, NULL, 200), " +
                    "(3, 'Adsız', '', NULL, NULL, 300)"
            )
            db.execSQL(
                "INSERT INTO tree_photos (id, treeId, filePath, takenDate, note, createdAt) VALUES " +
                    "(10, 1, '/photos/a.jpg', '2026-01-01', 'ilk fotoğraf', 400)"
            )
            db.version = 1
        }
    }

    @Test
    fun `ilk sürümün veritabanı en son sürüme veri kaybı olmadan taşınır`() = runBlocking<Unit> {
        createVersion1Database()

        val room = AppDatabase.create(context)
        try {
            // Açılış: migration'lar çalışır, şema entity tanımlarıyla karşılaştırılır.
            val version = room.openHelper.writableDatabase.version
            assertEquals(9, version)

            val dao = room.treeDao()

            // Türler, ağaçlardaki yazılı türlerden (büyük-küçük harf ve boşluk yok sayılarak) oluşur
            val species = dao.getAllSpecies()
            assertEquals(listOf("Zeytin"), species.map { it.name })
            val zeytinId = species.single().id

            val trees = dao.getAllTrees().sortedBy { it.id }
            assertEquals(listOf(1L, 2L, 3L), trees.map { it.id })
            assertEquals(listOf(zeytinId, zeytinId, null), trees.map { it.speciesId })
            assertTrue("Tüm eski bitkiler Ağaç olmalı", trees.all { it.category == Category.AGAC })
            assertTrue(trees.all { it.location == null })
            assertEquals("Bahçe zeytini", trees[0].name)
            assertEquals("2015-04-01", trees[0].plantingDate)
            assertEquals("/photos/a.jpg", trees[0].coverPhotoPath)

            val photo = dao.getAllPhotos().single()
            assertEquals(DateSource.MANUAL, photo.dateSource)
            assertEquals("ilk fotoğraf", photo.note)

            assertTrue(dao.listAllMaintenance().isEmpty())
            assertTrue(dao.getAllNotes().isEmpty())
            assertTrue(dao.getAllCells().isEmpty())
            assertTrue(dao.getAllGeneral().isEmpty())
            assertNull(dao.getMaintenance(1))
        } finally {
            room.close()
        }
    }

    @Test
    fun `boş kurulum doğrudan en son şemayla açılır`() = runBlocking<Unit> {
        val room = AppDatabase.create(context)
        try {
            assertEquals(9, room.openHelper.writableDatabase.version)
            assertTrue(room.treeDao().getAllTrees().isEmpty())
        } finally {
            room.close()
        }
    }

    private companion object {
        const val DB_NAME = "bahce.db"
    }
}
