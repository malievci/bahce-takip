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
            TopAppBar(
                title = { Text("Takip") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                }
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
            TabRow(selectedTabIndex = tab) {
                Tab(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    text = { Text("Yapılacaklar (${tasks.size})") }
                )
                Tab(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    text = { Text("Genel notlar (${notes.size})") }
                )
            }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GeneralNoteDialog(
    onSave: (String, String, String, Uri?) -> Unit,
    onDismiss: () -> Unit
) {
    var kind by rememberSaveable { mutableStateOf(GeneralKind.NOT) }
    var dateIso by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var text by rememberSaveable { mutableStateOf("") }
    var photo by remember { mutableStateOf<Uri?>(null) }
    var showPicker by rememberSaveable { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) photo = uri }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Genel not") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(GeneralKind.NOT, GeneralKind.PLAN).forEach { k ->
                        FilterChip(
                            selected = kind == k,
                            onClick = { kind = k },
                            label = { Text(GeneralKind.label(k)) }
                        )
                    }
                }
                ActionButton(
                    text = "Tarih: ${formatDate(dateIso)}",
                    onClick = { showPicker = true },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Metin") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                ActionButton(
                    text = if (photo == null) "Fotoğraf ekle" else "Fotoğrafı değiştir",
                    onClick = {
                        picker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = text.isNotBlank() || photo != null,
                onClick = { onSave(kind, dateIso, text.trim(), photo) }
            ) { Text("Kaydet") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        }
    )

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

private fun dueText(days: Long): String = when {
    days < 0 -> "Gecikmiş: ${-days} gün"
    days == 0L -> "Bugün"
    days == 1L -> "Yarın"
    else -> "$days gün sonra"
}
