package com.bahce.takip.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.LocalDate

/** Ayarlar ekranındaki "Veri" bölümü: yedek oluşturma ve yedekten geri yükleme. */
@Composable
fun BackupSection(vm: SettingsViewModel) {
    val busy by vm.busy.collectAsState()
    val message by vm.message.collectAsState()
    var pendingRestore by remember { mutableStateOf<Uri?>(null) }

    val createLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri -> if (uri != null) vm.exportBackup(uri) }

    val openLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) pendingRestore = uri }

    Text(
        text = "Veri",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 4.dp)
    )

    ListItem(
        modifier = Modifier.clickable {
            createLauncher.launch("bahce-yedek-${LocalDate.now()}.zip")
        },
        headlineContent = { Text("Yedek oluştur") },
        supportingContent = {
            Text("Tüm bitkiler, fotoğraflar, bakım kayıtları, türler ve ayarlar tek dosyada. Dosyayı Drive veya başka bir yere kaydedin.")
        }
    )

    ListItem(
        modifier = Modifier.clickable {
            openLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
        },
        headlineContent = { Text("Yedekten geri yükle") },
        supportingContent = {
            Text("Yeni telefonda ya da sıfırdan kurulumda verileri geri getirir. Bu telefondaki mevcut veriler silinir.")
        }
    )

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
            text = { CircularProgressIndicator() },
            confirmButton = { }
        )
    }

    message?.let { text ->
        AlertDialog(
            onDismissRequest = { vm.dismissMessage() },
            title = { Text("Veri") },
            text = { Text(text) },
            confirmButton = {
                TextButton(onClick = { vm.dismissMessage() }) { Text("Tamam") }
            }
        )
    }
}
