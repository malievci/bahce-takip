package com.bahce.takip.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.foundation.background
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.bahce.takip.ui.theme.backdropCardColors
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.bahce.takip.data.GeneralKind
import com.bahce.takip.data.GeneralNote
import com.bahce.takip.data.daysUntil
import com.bahce.takip.data.displayName
import java.io.File
import java.time.LocalDate

/** Takip: tüm bitkilerin yapılacakları ve genel notlar/planlar. */
@Composable
fun TrackerScreen(vm: TreeViewModel, onBack: () -> Unit, onOpenTree: (Long) -> Unit) {
    val tasks by vm.tasks.collectAsState()
    val notes by vm.generalNotes().collectAsState(initial = emptyList())
    var adding by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<GeneralNote?>(null) }

    TrackerContent(
        tasks = tasks,
        notes = notes,
        onBack = onBack,
        onOpenTree = onOpenTree,
        onDone = { vm.markDone(it) },
        onAddNote = { adding = true },
        onNoteLongPress = { toDelete = it }
    )

    if (adding) {
        GeneralNoteDialog(
            onSave = { kind, date, text, uri ->
                vm.addGeneral(kind, date, text, uri)
                adding = false
            },
            onDismiss = { adding = false }
        )
    }

    toDelete?.let { note ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Not silinsin mi?") },
            text = { Text("Bu genel not ve varsa fotoğrafı silinecek.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteGeneral(note)
                    toDelete = null
                }) { Text("Sil") }
            },
            dismissButton = {
                TextButton(onClick = { toDelete = null }) { Text("Vazgeç") }
            }
        )
    }
}

/**
 * Takip ekranının görünümü. Veriyi parametre olarak alır, ViewModel'e bağlı değildir;
 * böylece ekran görüntüsü testlerinde örnek veriyle çizilebilir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TrackerContent(
    tasks: List<TaskItem>,
    notes: List<GeneralNote>,
    onBack: () -> Unit,
    onOpenTree: (Long) -> Unit,
    onDone: (Long) -> Unit,
    onAddNote: () -> Unit,
    onNoteLongPress: (GeneralNote) -> Unit,
    initialTab: Int = 0
) {
    var tab by rememberSaveable { mutableIntStateOf(initialTab) }

    Scaffold(
        topBar = {
            ScreenHeader(
                title = "Takip",
                subtitle = trackerSubtitle(tasks),
                onBack = onBack
            )
        },
        floatingActionButton = {
            if (tab == 1) {
                FloatingActionButton(onClick = onAddNote) {
                    Icon(Icons.Default.Add, contentDescription = "Genel not ekle")
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            SegmentedTabs(
                options = listOf("Yapılacaklar (${tasks.size})", "Genel notlar (${notes.size})"),
                selected = tab,
                onSelect = { tab = it },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            if (tab == 0) {
                TaskList(
                    tasks = tasks,
                    onDone = onDone,
                    onOpen = onOpenTree
                )
            } else {
                GeneralList(notes = notes, onLong = onNoteLongPress)
            }
        }
    }
}

@Composable
private fun TaskList(
    tasks: List<TaskItem>,
    onDone: (Long) -> Unit,
    onOpen: (Long) -> Unit
) {
    if (tasks.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text("Yapılacak iş yok. Bitki sayfasında bakım kaydı ekleyince burada görünür.")
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(tasks, key = { it.record.id }) { item ->
            val days = item.record.nextDueDate?.let { daysUntil(it) } ?: 0L
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onOpen(item.treeId) },
                colors = backdropCardColors()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(item.treeName, style = MaterialTheme.typography.titleMedium)
                    Text(displayName(item.record), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = dueText(days),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (days < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        ActionButton(text = "Yapıldı", onClick = { onDone(item.record.id) })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GeneralList(notes: List<GeneralNote>, onLong: (GeneralNote) -> Unit) {
    if (notes.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text("Genel not yok. + ile not, plan veya fotoğraf ekleyin.")
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(notes, key = { it.id }) { note ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(onClick = { }, onLongClick = { onLong(note) }),
                colors = backdropCardColors()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "${GeneralKind.label(note.kind)} · ${formatDate(note.date)}",
                        style = MaterialTheme.typography.labelLarge
                    )
                    note.photoPath?.let { path ->
                        AsyncImage(
                            model = File(path),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                    if (note.text.isNotBlank()) {
                        Text(note.text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun GeneralNoteDialog(
    onSave: (String, String, String, Uri?) -> Unit,
    onDismiss: () -> Unit
) {
    var kind by rememberSaveable { mutableStateOf(GeneralKind.NOT) }
    var dateIso by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var text by rememberSaveable { mutableStateOf("") }
    var photo by rememberSaveable { mutableStateOf<Uri?>(null) }
    var showPicker by rememberSaveable { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) photo = uri }

    FullScreenForm(onDismiss = onDismiss) {
        GeneralNoteFormContent(
            kind = kind,
            onKindChange = { kind = it },
            dateIso = dateIso,
            onPickDate = { showPicker = true },
            text = text,
            onTextChange = { text = it },
            photo = photo,
            hasPhoto = photo != null,
            onPickPhoto = {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onRemovePhoto = { photo = null },
            onCancel = onDismiss,
            onSave = { onSave(kind, dateIso, text.trim(), photo) }
        )
    }

    if (showPicker) {
        AppDatePickerDialog(
            initialIso = dateIso,
            onConfirm = {
                dateIso = it
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }
}

/**
 * Genel not formunun görünümü: not mu plan mı, tarih, metin ve isteğe bağlı fotoğraf.
 * [hasPhoto] true, [photo] null ise (testlerde) fotoğraf alanı boş önizleme olarak çizilir.
 */
@Composable
internal fun GeneralNoteFormContent(
    kind: String,
    onKindChange: (String) -> Unit,
    dateIso: String,
    onPickDate: () -> Unit,
    text: String,
    onTextChange: (String) -> Unit,
    photo: Any?,
    hasPhoto: Boolean,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit
) {
    val isPlan = kind == GeneralKind.PLAN
    FormScaffold(
        title = if (isPlan) "Yeni plan" else "Yeni genel not",
        onClose = onCancel,
        saveText = "Kaydet",
        saveEnabled = text.isNotBlank() || hasPhoto,
        onSave = onSave
    ) {
        FormSection(title = null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip(
                    text = "Not",
                    selected = !isPlan,
                    onClick = { onKindChange(GeneralKind.NOT) },
                    modifier = Modifier.weight(1f)
                )
                ChoiceChip(
                    text = "Plan",
                    selected = isPlan,
                    onClick = { onKindChange(GeneralKind.PLAN) },
                    modifier = Modifier.weight(1f)
                )
            }
            PickerRow(
                icon = Icons.Default.DateRange,
                label = if (isPlan) "Planlanan tarih" else "Tarih",
                value = formatDate(dateIso),
                onClick = onPickDate
            )
            OutlinedTextField(
                value = text,
                onValueChange = onTextChange,
                label = { Text(if (isPlan) "Plan" else "Not") },
                placeholder = {
                    Text(if (isPlan) "örn. Sonbaharda iki fidan dikilecek" else "Bahçeyle ilgili gözleminiz...")
                },
                minLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        FormSection(title = "Fotoğraf", optional = true) {
            if (hasPhoto) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f))
                ) {
                    if (photo != null) {
                        AsyncImage(
                            model = photo,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onPickPhoto, modifier = Modifier.weight(1f)) {
                        Text("Değiştir")
                    }
                    OutlinedButton(onClick = onRemovePhoto, modifier = Modifier.weight(1f)) {
                        Text("Kaldır", color = MaterialTheme.colorScheme.error)
                    }
                }
            } else {
                PickerRow(
                    icon = AppIcons.Gallery,
                    label = "Galeriden",
                    value = "Fotoğraf seç",
                    onClick = onPickPhoto
                )
            }
        }
    }
}

/** Takip başlığının alt satırı. */
private fun trackerSubtitle(tasks: List<TaskItem>): String {
    val overdue = tasks.count { t -> t.record.nextDueDate?.let { daysUntil(it) < 0 } == true }
    return when {
        tasks.isEmpty() -> "Bekleyen iş yok"
        overdue > 0 -> "${tasks.size} iş · $overdue gecikmiş"
        else -> "${tasks.size} iş bekliyor"
    }
}

private fun dueText(days: Long): String = when {
    days < 0 -> "Gecikmiş: ${-days} gün"
    days == 0L -> "Bugün"
    days == 1L -> "Yarın"
    else -> "$days gün sonra"
}
