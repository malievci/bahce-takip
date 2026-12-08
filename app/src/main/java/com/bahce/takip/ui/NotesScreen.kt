package com.bahce.takip.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.bahce.takip.data.PlantNote
import java.time.LocalDate

/** Bitkinin tarihli notları. Fotoğraf gerekmez. Silmek için nota uzun basın. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun NotesScreen(vm: TreeViewModel, treeId: Long, onBack: () -> Unit) {
    val tree by vm.tree(treeId).collectAsState(initial = null)
    val notes by vm.notes(treeId).collectAsState(initial = emptyList())
    var adding by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<PlantNote?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tree?.name ?: "Notlar") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { adding = true }) {
                Icon(Icons.Default.Add, contentDescription = "Not ekle")
            }
        }
    ) { padding ->
        if (notes.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Henüz not yok. + ile tarihli bir not ekleyin.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(notes, key = { it.id }) { note ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(onClick = { }, onLongClick = { toDelete = note }),
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.9f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(formatDate(note.date), style = MaterialTheme.typography.labelLarge)
                            Text(note.text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }

    if (adding) {
        NoteDialog(
            onSave = { date, text ->
                vm.addNote(treeId, date, text)
                adding = false
            },
            onDismiss = { adding = false }
        )
    }

    toDelete?.let { note ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Not silinsin mi?") },
            text = { Text(formatDate(note.date) + " tarihli not silinecek.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteNote(note)
                    toDelete = null
                }) { Text("Sil") }
            },
            dismissButton = {
                TextButton(onClick = { toDelete = null }) { Text("Vazgeç") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoteDialog(onSave: (String, String) -> Unit, onDismiss: () -> Unit) {
    var dateIso by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var text by rememberSaveable { mutableStateOf("") }
    var showPicker by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni not") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionButton(
                    text = "Tarih: ${formatDate(dateIso)}",
                    onClick = { showPicker = true },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Not") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = text.isNotBlank(),
                onClick = { onSave(dateIso, text.trim()) }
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
