package com.bahce.takip.ui

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bahce.takip.data.ApplyResult
import com.bahce.takip.data.IntervalUnit
import com.bahce.takip.data.MaintenanceType
import com.bahce.takip.data.Species
import com.bahce.takip.data.SpeciesTask
import com.bahce.takip.data.intervalText
import kotlinx.coroutines.launch
import java.time.LocalDate

// ------------------------------------------------------------------
// Tür listesi
// ------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeciesListScreen(
    vm: TreeViewModel,
    onBack: () -> Unit,
    onOpen: (Long) -> Unit
) {
    val list by vm.speciesWithCount.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Türler") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { onOpen(0L) }) {
                Icon(Icons.Default.Add, contentDescription = "Yeni tür")
            }
        }
    ) { padding ->
        if (list.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Henüz tür yok. + ile ekleyebilirsiniz.")
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
                items(list, key = { it.species.id }) { item ->
                    ListItem(
                        modifier = Modifier.clickable { onOpen(item.species.id) },
                        headlineContent = { Text(item.species.name) },
                        supportingContent = {
                            Text(
                                listOfNotNull(
                                    item.species.latinName?.takeIf { it.isNotBlank() },
                                    "${item.treeCount} bitki"
                                ).joinToString(" · ")
                            )
                        }
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

// ------------------------------------------------------------------
// Tür düzenleme (id 0 ise yeni tür)
// ------------------------------------------------------------------

@Composable
fun SpeciesEditScreen(vm: TreeViewModel, speciesId: Long, onBack: () -> Unit) {
    if (speciesId == 0L) {
        SpeciesEditor(vm = vm, existing = null, onBack = onBack)
    } else {
        val existing by produceState<Species?>(initialValue = null, speciesId) {
            value = vm.getSpecies(speciesId)
        }
        val loaded = existing
        if (loaded == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            SpeciesEditor(vm = vm, existing = loaded, onBack = onBack)
        }
    }
}

private data class TaskDialogState(val task: SpeciesTask?)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpeciesEditor(vm: TreeViewModel, existing: Species?, onBack: () -> Unit) {
    var currentId by rememberSaveable { mutableLongStateOf(existing?.id ?: 0L) }
    var name by rememberSaveable { mutableStateOf(existing?.name ?: "") }
    var latin by rememberSaveable { mutableStateOf(existing?.latinName ?: "") }
    var notes by rememberSaveable { mutableStateOf(existing?.notes ?: "") }

    val tasks by remember(currentId) { vm.tasks(currentId) }.collectAsState(initial = emptyList())
    val treeCount by remember(currentId) { vm.treeCount(currentId) }.collectAsState(initial = 0)

    var taskDialog by remember { mutableStateOf<TaskDialogState?>(null) }
    var showApply by remember { mutableStateOf(false) }
    var applyResult by remember { mutableStateOf<ApplyResult?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (currentId == 0L) "Yeni tür" else "Tür") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    if (currentId != 0L) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Sil")
                        }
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
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Tür adı *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            CatalogSuggestions(query = name) { entry ->
                name = entry.name
                latin = entry.latin
            }
            OutlinedTextField(
                value = latin,
                onValueChange = { latin = it },
                label = { Text("Latince ad (isteğe bağlı)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Not (isteğe bağlı)") },
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    vm.saveSpecies(
                        Species(
                            id = currentId,
                            name = name.trim(),
                            latinName = latin.trim().ifBlank { null },
                            notes = notes.trim().ifBlank { null },
                            createdAt = existing?.createdAt ?: System.currentTimeMillis()
                        )
                    ) { id ->
                        currentId = id
                        Toast.makeText(context, "Kaydedildi", Toast.LENGTH_SHORT).show()
                    }
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Kaydet")
            }

            HorizontalDivider()

            Text("Bakım şablonları", style = MaterialTheme.typography.titleMedium)

            if (currentId == 0L) {
                Text(
                    "Bakım şablonu eklemek için önce türü kaydedin.",
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                Text(
                    "Bu türdeki bitkilere topluca uygulanacak sulama, gübreleme gibi işler.",
                    style = MaterialTheme.typography.bodySmall
                )

                if (tasks.isEmpty()) {
                    Text("Henüz şablon yok.", style = MaterialTheme.typography.bodyMedium)
                }
                tasks.forEach { task ->
                    ListItem(
                        modifier = Modifier.clickable { taskDialog = TaskDialogState(task) },
                        headlineContent = { Text(MaintenanceType.from(task.type).label) },
                        supportingContent = {
                            Text(
                                listOfNotNull(
                                    intervalText(task),
                                    task.productName?.takeIf { it.isNotBlank() },
                                    task.dose?.takeIf { it.isNotBlank() }
                                ).joinToString(" · ")
                            )
                        }
                    )
                }

                OutlinedButton(
                    onClick = { taskDialog = TaskDialogState(null) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("+ Şablon ekle")
                }

                Button(
                    onClick = { showApply = true },
                    enabled = tasks.isNotEmpty() && treeCount > 0,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (treeCount > 0) "Bu türdeki $treeCount bitkiye uygula"
                        else "Bu türde henüz bitki yok"
                    )
                }
            }
        }
    }

    taskDialog?.let { state ->
        val usedTypes = tasks
            .filter { it.id != state.task?.id }
            .map { it.type }
            .toSet()
        TaskDialog(
            speciesId = currentId,
            existing = state.task,
            usedTypes = usedTypes,
            onSave = {
                vm.saveTask(it)
                taskDialog = null
            },
            onDelete = state.task?.let { task ->
                {
                    vm.deleteTask(task)
                    taskDialog = null
                }
            },
            onDismiss = { taskDialog = null }
        )
    }

    if (showApply) {
        ApplyDialog(
            treeCount = treeCount,
            taskCount = tasks.size,
            onApply = { start ->
                showApply = false
                scope.launch { applyResult = vm.applyTemplates(currentId, start) }
            },
            onDismiss = { showApply = false }
        )
    }

    applyResult?.let { r ->
        AlertDialog(
            onDismissRequest = { applyResult = null },
            title = { Text("Hatırlatıcılar eklendi") },
            text = {
                Text(
                    "${r.treeCount} bitki için ${r.added} hatırlatıcı eklendi" +
                        if (r.skipped > 0) ", ${r.skipped} tanesi zaten bekleyen işi olduğu için atlandı." else "."
                )
            },
            confirmButton = {
                TextButton(onClick = { applyResult = null }) { Text("Tamam") }
            }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Tür silinsin mi?") },
            text = {
                Text(
                    "\"$name\" türü ve bakım şablonları silinecek. Bu türdeki $treeCount bitki " +
                        "silinmez, türü \"Belirtilmedi\" olur. Mevcut bakım kayıtları korunur."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    vm.deleteSpecies(Species(id = currentId, name = name), onDone = onBack)
                }) { Text("Sil") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Vazgeç") }
            }
        )
    }
}

// ------------------------------------------------------------------
// Şablon ekleme / düzenleme penceresi
// ------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun TaskDialog(
    speciesId: Long,
    existing: SpeciesTask?,
    usedTypes: Set<String>,
    onSave: (SpeciesTask) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    var type by rememberSaveable { mutableStateOf(existing?.type ?: MaintenanceType.SULAMA.name) }
    var valueText by rememberSaveable { mutableStateOf((existing?.intervalValue ?: 7).toString()) }
    var unit by rememberSaveable { mutableStateOf(existing?.intervalUnit ?: IntervalUnit.DAY.name) }
    var product by rememberSaveable { mutableStateOf(existing?.productName ?: "") }
    var dose by rememberSaveable { mutableStateOf(existing?.dose ?: "") }

    val value = valueText.toIntOrNull()
    val duplicate = type != MaintenanceType.DIGER.name && type in usedTypes

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Bakım şablonu ekle" else "Bakım şablonu") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("İşlem türü", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MaintenanceType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t.name,
                            onClick = { type = t.name },
                            label = { Text(t.label) }
                        )
                    }
                }
                if (duplicate) {
                    Text(
                        "Bu işlem için bu türde zaten bir şablon var.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Text("Sıklık", style = MaterialTheme.typography.labelLarge)
                OutlinedTextField(
                    value = valueText,
                    onValueChange = { valueText = it.filter(Char::isDigit).take(3) },
                    label = { Text("Kaç") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IntervalUnit.entries.forEach { u ->
                        FilterChip(
                            selected = unit == u.name,
                            onClick = { unit = u.name },
                            label = { Text(u.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = product,
                    onValueChange = { product = it },
                    label = { Text("Ürün adı (isteğe bağlı)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dose,
                    onValueChange = { dose = it },
                    label = { Text("Doz (isteğe bağlı)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("Şablonu sil", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = value != null && value > 0 && !duplicate,
                onClick = {
                    onSave(
                        SpeciesTask(
                            id = existing?.id ?: 0L,
                            speciesId = speciesId,
                            type = type,
                            intervalValue = value ?: 1,
                            intervalUnit = unit,
                            productName = product.trim().ifBlank { null },
                            dose = dose.trim().ifBlank { null }
                        )
                    )
                }
            ) { Text("Kaydet") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        }
    )
}

// ------------------------------------------------------------------
// Topluca uygulama penceresi
// ------------------------------------------------------------------

@Composable
private fun ApplyDialog(
    treeCount: Int,
    taskCount: Int,
    onApply: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    var startIso by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var showPicker by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Topluca uygula") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "$treeCount bitki için $taskCount şablondan bakım kaydı oluşturulacak. " +
                        "Başlangıç tarihi işin son yapıldığı gün sayılır, sonraki tarih buna göre hesaplanır."
                )
                OutlinedButton(
                    onClick = { showPicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Başlangıç: ${formatDate(startIso)}")
                }
                Text(
                    "Bu işlem için zaten bekleyen hatırlatıcısı olan bitkiler atlanır.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(LocalDate.parse(startIso)) }) { Text("Uygula") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        }
    )

    if (showPicker) {
        AppDatePickerDialog(
            initialIso = startIso,
            onConfirm = {
                startIso = it
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }
}
