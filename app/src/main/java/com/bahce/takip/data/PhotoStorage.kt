package com.bahce.takip.data

import android.content.Context
import android.net.Uri
import java.io.File
import java.util.UUID

/**
 * Fotoğrafları uygulamanın özel klasörüne kopyalar.
 * Galeri izni gerekmez, Photo Picker'dan gelen URI okunur.
 */
class PhotoStorage(private val context: Context) {

    private val dir: File = File(context.filesDir, "photos").apply { mkdirs() }

    fun copyFromUri(uri: Uri): String {
        val target = File(dir, "${UUID.randomUUID()}.jpg")
        val input = context.contentResolver.openInputStream(uri)
            ?: error("Fotoğraf açılamadı")
        input.use { src ->
            target.outputStream().use { dst -> src.copyTo(dst) }
        }
        return target.absolutePath
    }

    /** Yalnızca uygulamanın kendi klasöründeki dosyaları siler. */
    fun delete(paths: List<String>) {
        paths.map { File(it) }
            .filter { it.parentFile?.absolutePath == dir.absolutePath }
            .forEach { it.delete() }
    }
}
