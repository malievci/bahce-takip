package com.bahce.takip.ui

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.bahce.takip.data.DateSource
import java.time.LocalDate

/**
 * Fotoğraf eklerken önizleme, tarih ve not penceresi.
 * Tarih EXIF'ten okunur; bulunamazsa tarih seçici otomatik açılır.
 */
@Composable
fun AddPhotoDialog(
    uri: Uri,
    vm: TreeViewModel,
    onSave: (takenDate: String, dateSource: String, note: String?) -> Unit,
    onCancel: () -> Unit
) {
    var checked by rememberSaveable { mutableStateOf(false) }
    var dateIso by rememberSaveable { mutableStateOf<String?>(null) }
    var source by rememberSaveable { mutableStateOf(DateSource.MANUAL) }
    var note by rememberSaveable { mutableStateOf("") }
    var showPicker by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uri) {
        if (!checked) {
            val exif = vm.readExifDateTime(uri)
            if (exif != null) {
                dateIso = exif
                source = DateSource.EXIF
            } else {
                showPicker = true
            }
            checked = true
        }
    }

    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Fotoğraf ekle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AsyncImage(
                    model = uri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                val d = dateIso
                Text(
                    text = when {
                        !checked -> "Tarih okunuyor..."
                        d == null -> "Tarih bulunamadı, lütfen seçin"
                        source == DateSource.EXIF -> "Çekim tarihi: ${formatDate(d)} (fotoğraftan)"
                        else -> "Tarih: ${formatDate(d)} (elle seçildi)"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                TextButton(onClick = { showPicker = true }) {
                    Text(if (d == null) "Tarih seç" else "Tarihi değiştir")
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Not (isteğe bağlı)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { dateIso?.let { onSave(it, source, note.trim().ifBlank { null }) } },
                enabled = dateIso != null
            ) { Text("Kaydet") }
        },
        dismissButton = {
            TextButton(onClick = onCancel) { Text("Vazgeç") }
        }
    )

    if (showPicker) {
        AppDatePickerDialog(
            initialIso = dateIso ?: LocalDate.now().toString(),
            onConfirm = {
                dateIso = it
                source = DateSource.MANUAL
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }
}
