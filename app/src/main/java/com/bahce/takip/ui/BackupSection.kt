package com.bahce.takip.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Alignment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import java.time.LocalDate

/** Ayarlar'daki yedekleme satırlarının işlemleri. */
class BackupActions(val export: () -> Unit, val restore: () -> Unit)

/**
 * Yedek oluşturma ve geri yükleme: dosya seçicileri, onay, bekleme ve sonuç pencereleri.
 * Satırlar Ayarlar'da çizilir, dokununca dönen [BackupActions] çağrılır.
 */
@Composable
fun rememberBackupActions(vm: SettingsViewModel): BackupActions {
    val busy by vm.busy.collectAsState()
    val message by vm.message.collectAsState()
    var pendingRestore by remember { mutableStateOf<Uri?>(null) }

    val createLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri -> if (uri != null) vm.exportBackup(uri) }

    val openLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) pendingRestore = uri }

    pendingRestore?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text("Yedekten geri yüklensin mi?") },
            text = {
                Text("Bu telefondaki tüm bitkiler, fotoğraflar, bakım kayıtları ve türler silinip yedekteki verilerle değiştirilecek. Bu işlem geri alınamaz.")
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingRestore = null
                    vm.restoreBackup(uri)
                }) { Text("Geri yükle") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestore = null }) { Text("Vazgeç") }
            }
        )
    }

    if (busy) {
        AlertDialog(
            onDismissRequest = { },
            title = { Text("Lütfen bekleyin") },
            text = {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            },
            confirmButton = { }
        )
    }

    message?.let { text ->
        AlertDialog(
            onDismissRequest = { vm.dismissMessage() },
            title = { Text("Yedekleme") },
            text = { Text(text) },
            confirmButton = {
                TextButton(onClick = { vm.dismissMessage() }) { Text("Tamam") }
            }
        )
    }

    return remember(createLauncher, openLauncher) {
        BackupActions(
            export = { createLauncher.launch("bahce-yedek-${LocalDate.now()}.zip") },
            restore = { openLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }
        )
    }
}
