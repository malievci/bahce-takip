package com.bahce.takip.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Yedek dosyasındaki data.json'un okunması. org.json gerçek uygulaması için Robolectric ile çalışır.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class BackupParseTest {

    private val photosDir = File("/data/app/photos")

    private fun data(trees: String, photos: String = "[]", extra: String = "") = JSONObject(
        """
        {
          "settings": {"enabled": false, "hour": 8, "minute": 30},
          "species": [{"id": 3, "name": "Zeytin", "latinName": "Olea europaea", "notes": null, "createdAt": 1}],
          "species_tasks": [{"id": 4, "speciesId": 3, "type": "BUDAMA", "intervalValue": 1,
                             "intervalUnit": "YEAR", "productName": null, "dose": null}],
          "trees": $trees,
          "photos": $photos,
          "maintenance": []
          $extra
        }
        """.trimIndent()
    )

    private fun tree(id: Long, categoryJson: String = "", cover: String? = null) =
        """{"id": $id, "name": "Bitki $id", "type": "Zeytin", "plantingDate": "2020-03-01",
            "cover": ${cover?.let { "\"$it\"" } ?: "null"}, "speciesId": 3, "location": null,
            $categoryJson "createdAt": 10}"""

    @Test
    fun `kategori yedekten geri gelir`() {
        val parsed = parseBackupData(
            data("[${tree(1, "\"category\": \"CICEK\",")}, ${tree(2, "\"category\": \"BOSTAN\",")}]"),
            emptySet(),
            photosDir
        )
        assertEquals(listOf(Category.CICEK, Category.BOSTAN), parsed.trees.map { it.category })
    }

    @Test
    fun `kategorisi olmayan (eski) yedek ve bilinmeyen kategori Ağaç kabul edilir`() {
        val parsed = parseBackupData(
            data("[${tree(1)}, ${tree(2, "\"category\": \"YOK\",")}, ${tree(3, "\"category\": null,")}]"),
            emptySet(),
            photosDir
        )
        assertEquals(List(3) { Category.AGAC }, parsed.trees.map { it.category })
    }

    @Test
    fun `alanlar eksiksiz okunur`() {
        val parsed = parseBackupData(data("[${tree(7)}]"), emptySet(), photosDir)

        val t = parsed.trees.single()
        assertEquals(7L, t.id)
        assertEquals("Bitki 7", t.name)
        assertEquals(3L, t.speciesId)
        assertEquals("2020-03-01", t.plantingDate)
        assertNull(t.location)

        assertEquals("Olea europaea", parsed.species.single().latinName)
        assertNull(parsed.species.single().notes)
        assertEquals("YEAR", parsed.tasks.single().intervalUnit)

        assertEquals(false, parsed.settings.enabled)
        assertEquals(8, parsed.settings.hour)
        assertEquals(30, parsed.settings.minute)
    }

    @Test
    fun `fotoğraf yolları klasöre göre kurulur, dosyası olmayanlar atlanır`() {
        val photos = """
            [
              {"id": 1, "treeId": 1, "file": "photos/a.jpg", "takenDate": "2026-01-01",
               "note": null, "dateSource": "EXIF", "createdAt": 1},
              {"id": 2, "treeId": 1, "file": "photos/kayip.jpg", "takenDate": "2026-01-02",
               "note": "not", "dateSource": "MANUAL", "createdAt": 2}
            ]
        """
        val parsed = parseBackupData(
            data("[${tree(1, cover = "photos/a.jpg")}, ${tree(2, cover = "photos/kayip.jpg")}]", photos),
            extracted = setOf("a.jpg"),
            photosDir = photosDir
        )

        assertEquals(File(photosDir, "a.jpg").absolutePath, parsed.trees[0].coverPhotoPath)
        assertNull(parsed.trees[1].coverPhotoPath)
        assertEquals(listOf(1L), parsed.photos.map { it.id })
        assertEquals(File(photosDir, "a.jpg").absolutePath, parsed.photos.single().filePath)
        assertEquals(1, parsed.skippedPhotos)
    }

    @Test
    fun `fotoğraf adındaki klasör kısmı yok sayılır, klasör dışına yol kurulamaz`() {
        val photos = """
            [{"id": 1, "treeId": 1, "file": "photos/../../../evil.jpg", "takenDate": "2026-01-01",
              "note": null, "dateSource": "MANUAL", "createdAt": 1}]
        """
        val parsed = parseBackupData(data("[${tree(1)}]", photos), setOf("evil.jpg"), photosDir)

        assertEquals(File(photosDir, "evil.jpg").absolutePath, parsed.photos.single().filePath)
    }

    @Test
    fun `notları olmayan eski yedekte not listesi boş gelir`() {
        val parsed = parseBackupData(data("[${tree(1)}]"), emptySet(), photosDir)
        assertTrue(parsed.notes.isEmpty())
    }

    @Test
    fun `notlar okunur`() {
        val parsed = parseBackupData(
            data(
                "[${tree(1)}]",
                extra = """, "notes": [{"id": 5, "treeId": 1, "date": "2026-05-01", "text": "Çiçek açtı", "createdAt": 9}]"""
            ),
            emptySet(),
            photosDir
        )
        assertEquals("Çiçek açtı", parsed.notes.single().text)
    }
}
