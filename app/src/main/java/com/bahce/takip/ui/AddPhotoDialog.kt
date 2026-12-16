package com.bahce.takip.ui

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.bahce.takip.data.DateSource
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Fotoğraf ekleme onay ekranı (tam ekran): önizleme, tarih ve not.
 * Alttaki "Fotoğrafı ekle" düğmesiyle eklenir, ✕ ile vazgeçilir.
 *
 * Galeriden seçilen fotoğrafın tarihi EXIF'ten okunur, bulunamazsa tarih seçici açılır.
 * Kamerayla az önce çekilen fotoğrafın tarihi çekim anıdır (fromCamera = true).
 */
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

    FullScreenForm(onDismiss = onCancel) {
        AddPhotoContent(
            image = uri,
            checked = checked,
            dateIso = dateIso,
            source = source,
            note = note,
            onNoteChange = { note = it },
            onPickDate = { showPicker = true },
            onCancel = onCancel,
            onSave = { d -> onSave(d, source, note.trim().ifBlank { null }) }
        )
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

/** Fotoğraf ekleme ekranının görünümü. [image] null ise (testlerde) boş bir önizleme alanı çizilir. */
@Composable
internal fun AddPhotoContent(
    image: Any?,
    checked: Boolean,
    dateIso: String?,
    source: String,
    note: String,
    onNoteChange: (String) -> Unit,
    onPickDate: () -> Unit,
    onCancel: () -> Unit,
    onSave: (dateIso: String) -> Unit
) {
    FormScaffold(
        title = "Fotoğraf ekle",
        onClose = onCancel,
        saveText = "Fotoğrafı ekle",
        saveEnabled = dateIso != null,
        onSave = { dateIso?.let(onSave) }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)),
            contentAlignment = Alignment.Center
        ) {
            if (image != null) {
                AsyncImage(
                    model = image,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    AppIcons.Gallery,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.size(56.dp)
                )
            }
        }

        FormSection(title = null) {
            PickerRow(
                icon = Icons.Default.DateRange,
                label = when {
                    !checked -> "Çekim tarihi"
                    dateIso == null -> "Tarih bulunamadı"
                    source == DateSource.EXIF -> "Çekim tarihi · fotoğraftan okundu"
                    source == DateSource.CAMERA -> "Çekim tarihi · şimdi çekildi"
                    else -> "Tarih · elle seçildi"
                },
                value = when {
                    !checked -> "Okunuyor..."
                    dateIso == null -> "Dokunup tarih seçin"
                    else -> formatDate(dateIso)
                },
                valueColor = if (checked && dateIso == null) MaterialTheme.colorScheme.error else androidx.compose.ui.graphics.Color.Unspecified,
                onClick = onPickDate
            )
            OutlinedTextField(
                value = note,
                onValueChange = onNoteChange,
                label = { Text("Not (isteğe bağlı)") },
                placeholder = { Text("örn. İlk çiçekler açtı") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// ------------------------------------------------------------------
// Fotoğraf kaynağı seçimi (bitki sayfasındaki + düğmesi)
// ------------------------------------------------------------------

/** Alttan açılan "Galeriden seç / Kamerayla çek" seçimi. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoSourceSheet(onGallery: () -> Unit, onCamera: () -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        PhotoSourceOptions(onGallery = onGallery, onCamera = onCamera)
    }
}

/** Seçeneklerin kendisi; ekran görüntüsü testleri pencere açmadan bunu çizer. */
@Composable
internal fun PhotoSourceOptions(onGallery: () -> Unit, onCamera: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Fotoğraf ekle", style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SourceTile(AppIcons.Gallery, "Galeriden seç", "Tarih fotoğraftan okunur", onGallery, Modifier.weight(1f))
            SourceTile(AppIcons.Camera, "Kamerayla çek", "Şimdi çekilen fotoğraf", onCamera, Modifier.weight(1f))
        }
    }
}

@Composable
private fun SourceTile(
    icon: ImageVector,
    title: String,
    hint: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = androidx.compose.material3.CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
