package com.bahce.takip.data

import android.content.Context
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

/**
 * Fotoğrafları uygulamanın özel klasörüne kopyalar.
 * Galeri izni gerekmez, Photo Picker'dan gelen URI okunur.
 */
class PhotoStorage(private val context: Context) {

    private val dir: File = File(context.filesDir, "photos").apply { mkdirs() }
    private val exifFormat = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss")

    fun copyFromUri(uri: Uri): String {
        val target = File(dir, "${UUID.randomUUID()}.jpg")
        val input = context.contentResolver.openInputStream(uri)
            ?: error("Fotoğraf açılamadı")
        input.use { src ->
            target.outputStream().use { dst -> src.copyTo(dst) }
        }
        return target.absolutePath
    }

    /**
     * EXIF çekim tarihini (DateTimeOriginal) okur. Saat dilimi dönüşümü yapılmaz,
     * değer olduğu gibi "2026-12-04T09:30:15" biçiminde döner.
     * Tarih yoksa veya okunamazsa null döner.
     */
    fun readExifDateTime(uri: Uri): String? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val raw = ExifInterface(input).getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
            raw?.let { LocalDateTime.parse(it.trim(), exifFormat).toString() }
        }
    }.getOrNull()

    /** Yalnızca uygulamanın kendi klasöründeki dosyaları siler. */
    fun delete(paths: List<String>) {
        paths.map { File(it) }
            .filter { it.parentFile?.absolutePath == dir.absolutePath }
            .forEach { it.delete() }
    }
}
