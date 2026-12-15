package com.bahce.takip.ui

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.bahce.takip.data.DateSource
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Fotoğraf ekleme onay ekranı (tam ekran): önizleme, tarih ve not.
 * Üstteki ✓ işaretine dokununca fotoğraf eklenir, ✕ ile vazgeçilir.
 *
 * Galeriden seçilen fotoğrafın tarihi EXIF'ten okunur, bulunamazsa tarih seçici açılır.
 * Kamerayla az önce çekilen fotoğrafın tarihi çekim anıdır (fromCamera = true).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPhotoDialog(
    uri: Uri,
    fromCamera: Boolean,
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
            if (fromCamera) {
                dateIso = LocalDateTime.now().withNano(0).toString()
                source = DateSource.CAMERA
            } else {
                val exif = vm.readExifDateTime(uri)
                if (exif != null) {
                    dateIso = exif
                    source = DateSource.EXIF
                } else {
                    showPicker = true
                }
            }
            checked = true
        }
    }

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        // Dialog ayrı bir pencere olduğu için arkadaki soluk ikon görünmez, opak zemin verilir.
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Scaffold(
                containerColor = Color.Transparent,
                topBar = {
                    TopAppBar(
                        title = { Text("Fotoğraf ekle") },
                        navigationIcon = {
                            IconButton(onClick = onCancel) {
                                Icon(Icons.Default.Close, contentDescription = "Vazgeç")
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = {
                                    dateIso?.let { onSave(it, source, note.trim().ifBlank { null }) }
                                },
                                enabled = dateIso != null,
                                colors = IconButtonDefaults.iconButtonColors(
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Icon(Icons.Default.Check, contentDescription = "Ekle")
                            }
                        }
                    )
                }
            ) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AsyncImage(
                        model = uri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )

                    val d = dateIso
                    Text(
                        text = when {
                            !checked -> "Tarih okunuyor..."
                            d == null -> "Tarih bulunamadı, lütfen seçin"
                            source == DateSource.EXIF -> "Çekim tarihi: ${formatDate(d)} (fotoğraftan)"
                            source == DateSource.CAMERA -> "Çekim tarihi: ${formatDate(d)} (şimdi çekildi)"
                            else -> "Tarih: ${formatDate(d)} (elle seçildi)"
                        },
                        style = MaterialTheme.typography.bodyLarge
                    )

                    ActionButton(
                        text = if (d == null) "Tarih seç" else "Tarihi değiştir",
                        onClick = { showPicker = true },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Not (isteğe bağlı)") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Eklemek için sağ üstteki ✓ işaretine dokunun.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }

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
