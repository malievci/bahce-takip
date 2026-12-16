package com.bahce.takip.ui

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.FilledTonalButton
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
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

/** Tür kaydı, şablonlar, toplu uygulama ve silme; görünüm [SpeciesEditorContent]'tedir. */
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

    SpeciesEditorContent(
        isNew = currentId == 0L,
        name = name,
        onNameChange = { name = it },
        latin = latin,
        onLatinChange = { latin = it },
        notes = notes,
        onNotesChange = { notes = it },
        tasks = tasks,
        treeCount = treeCount,
        onBack = onBack,
        onDelete = { confirmDelete = true },
        onSave = {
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
        onAddTask = { taskDialog = TaskDialogState(null) },
        onOpenTask = { taskDialog = TaskDialogState(it) },
        onApply = { showApply = true }
    )

    taskDialog?.let { state ->
        val usedTypes = tasks
            .filter { it.id != state.task?.id }
            .map { it.type }
            .toSet()
        TaskDialog(
            speciesId = currentId,
            speciesName = name,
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

/**
 * Tür sayfasının görünümü: tür bilgisi ve bakım şablonları.
 * ViewModel'e bağlı değildir; ekran görüntüsü testlerinde örnek veriyle çizilir.
 */
@Composable
internal fun SpeciesEditorContent(
    isNew: Boolean,
    name: String,
    onNameChange: (String) -> Unit,
    latin: String,
    onLatinChange: (String) -> Unit,
    notes: String,
    onNotesChange: (String) -> Unit,
    tasks: List<SpeciesTask>,
    treeCount: Int,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    onSave: () -> Unit,
    onAddTask: () -> Unit,
    onOpenTask: (SpeciesTask) -> Unit,
    onApply: () -> Unit
) {
    FormScaffold(
        title = if (isNew) "Yeni tür" else name.ifBlank { "Tür" },
        subtitle = if (isNew) null else "$treeCount bitki",
        onClose = onBack,
        saveText = if (isNew) "Türü ekle" else "Kaydet",
        saveEnabled = name.isNotBlank(),
        onSave = onSave,
        actions = {
            if (!isNew) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Sil")
                }
            }
        }
    ) {
        FormSection(title = "Tür") {
            OutlinedTextField(
                value = name,
                onValueChange = onNameChange,
                label = { Text("Tür adı") },
                placeholder = { Text("örn. Zeytin") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            CatalogSuggestions(query = name) { entry ->
                onNameChange(entry.name)
                onLatinChange(entry.latin)
            }
            OutlinedTextField(
                value = latin,
                onValueChange = onLatinChange,
                label = { Text("Latince ad (isteğe bağlı)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = notes,
                onValueChange = onNotesChange,
                label = { Text("Not (isteğe bağlı)") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        FormSection(
            title = "Bakım şablonları",
            hint = if (isNew) "Şablon eklemek için önce türü kaydedin"
            else "Bu türdeki bitkilere topluca uygulanacak sulama, gübreleme gibi işler"
        ) {
            if (!isNew) {
                if (tasks.isEmpty()) {
                    Text(
                        "Henüz şablon yok.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                tasks.forEach { task ->
                    SettingsRow(
                        icon = taskIcon(task.type),
                        title = MaintenanceType.from(task.type).label,
                        subtitle = listOfNotNull(
                            intervalText(task),
                            task.productName?.takeIf { it.isNotBlank() },
                            task.dose?.takeIf { it.isNotBlank() }
                        ).joinToString(" · "),
                        onClick = { onOpenTask(task) },
                        horizontalPadding = 0.dp
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onAddTask,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Şablon ekle")
                    }
                    FilledTonalButton(
                        onClick = onApply,
                        enabled = tasks.isNotEmpty() && treeCount > 0,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (treeCount > 0) "$treeCount bitkiye uygula" else "Bitki yok")
                    }
                }
            }
        }
    }
}

/** Şablon satırlarının simgesi. */
private fun taskIcon(type: String): ImageVector = when (MaintenanceType.from(type)) {
    MaintenanceType.SULAMA -> AppIcons.Drop
    MaintenanceType.GUBRELEME -> AppIcons.Leaf
    MaintenanceType.ILACLAMA -> AppIcons.Sparkle
    MaintenanceType.BUDAMA -> Icons.Default.Build
    MaintenanceType.DIGER -> Icons.Default.Star
}

// ------------------------------------------------------------------
// Şablon ekleme / düzenleme penceresi
// ------------------------------------------------------------------

@Composable
private fun TaskDialog(
    speciesId: Long,
    speciesName: String,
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

    FullScreenForm(onDismiss = onDismiss) {
        TaskFormContent(
            isNew = existing == null,
            speciesName = speciesName,
            type = type,
            onTypeChange = { type = it },
            valueText = valueText,
            onValueChange = { valueText = it.filter(Char::isDigit).take(3) },
            unit = unit,
            onUnitChange = { unit = it },
            product = product,
            onProductChange = { product = it },
            dose = dose,
            onDoseChange = { dose = it },
            usedTypes = usedTypes,
            onCancel = onDismiss,
            onDelete = onDelete,
            onSave = {
                onSave(
                    SpeciesTask(
                        id = existing?.id ?: 0L,
                        speciesId = speciesId,
                        type = type,
                        intervalValue = valueText.toIntOrNull() ?: 1,
                        intervalUnit = unit,
                        productName = product.trim().ifBlank { null },
                        dose = dose.trim().ifBlank { null }
                    )
                )
            }
        )
    }
}

/** Şablon formunun görünümü: işlem, sıklık ("Her 7 gün"), ürün ve doz. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TaskFormContent(
    isNew: Boolean,
    speciesName: String,
    type: String,
    onTypeChange: (String) -> Unit,
    valueText: String,
    onValueChange: (String) -> Unit,
    unit: String,
    onUnitChange: (String) -> Unit,
    product: String,
    onProductChange: (String) -> Unit,
    dose: String,
    onDoseChange: (String) -> Unit,
    usedTypes: Set<String>,
    onCancel: () -> Unit,
    onDelete: (() -> Unit)?,
    onSave: () -> Unit
) {
    val value = valueText.toIntOrNull()
    val duplicate = type != MaintenanceType.DIGER.name && type in usedTypes

    FormScaffold(
        title = if (isNew) "Bakım şablonu ekle" else "Bakım şablonu",
        subtitle = speciesName.ifBlank { null },
        onClose = onCancel,
        saveText = "Kaydet",
        saveEnabled = value != null && value > 0 && !duplicate,
        onSave = onSave,
        actions = {
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Şablonu sil")
                }
            }
        }
    ) {
        FormSection(title = "İşlem") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MaintenanceType.entries.forEach { t ->
                    ChoiceChip(
                        text = t.label,
                        selected = type == t.name,
                        onClick = { onTypeChange(t.name) }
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
        }

        FormSection(title = "Sıklık") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Her", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = valueText,
                    onValueChange = onValueChange,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.Center),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.width(84.dp)
                )
                Text(
                    IntervalUnit.from(unit).label,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IntervalUnit.entries.forEach { u ->
                    ChoiceChip(
                        text = u.label.replaceFirstChar { it.titlecase() },
                        selected = unit == u.name,
                        onClick = { onUnitChange(u.name) }
                    )
                }
            }
        }

        FormSection(title = "Ürün", hint = "İsteğe bağlı") {
            OutlinedTextField(
                value = product,
                onValueChange = onProductChange,
                label = { Text("Ürün adı") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = dose,
                onValueChange = onDoseChange,
                label = { Text("Doz") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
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
