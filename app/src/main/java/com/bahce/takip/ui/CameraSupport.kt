package com.bahce.takip.ui

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * Kamera uygulamasının fotoğrafı yazacağı geçici dosyanın güvenli adresini üretir.
 * Dosya uygulamanın önbellek klasöründeki camera/ altında tutulur (file_paths.xml).
 */
fun newCameraUri(context: Context, prefix: String): Uri {
    val dir = File(context.cacheDir, "camera").apply { mkdirs() }
    val file = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}
