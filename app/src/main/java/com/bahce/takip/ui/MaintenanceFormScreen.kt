package com.bahce.takip.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.bahce.takip.BahceApp
import com.bahce.takip.data.MaintenanceRecord
import com.bahce.takip.data.MaintenanceType
import com.bahce.takip.data.daysUntil
import com.bahce.takip.reminders.needsNotificationPermission
import kotlinx.coroutines.launch
import java.time.LocalDate

/** recordId 0 ise yeni kayıt, değilse o kaydın düzenlenmesi. */
@Composable
fun MaintenanceFormScreen(
    vm: TreeViewModel,
    treeId: Long,
    recordId: Long,
    onBack: () -> Unit
) {
    if (recordId == 0L) {
        MaintenanceForm(vm = vm, treeId = treeId, existing = null, onBack = onBack)
    } else {
        val existing by produceState<MaintenanceRecord?>(initialValue = null, recordId) {
            value = vm.getMaintenance(recordId)
        }
        val loaded = existing
        if (loaded == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            MaintenanceForm(vm = vm, treeId = treeId, existing = loaded, onBack = onBack)
        }
    }
}

/** Kaydetme, bildirim izni ve silme; görünüm [MaintenanceFormContent]'tedir. */
@Composable
private fun MaintenanceForm(
    vm: TreeViewModel,
    treeId: Long,
    existing: MaintenanceRecord?,
    onBack: () -> Unit
) {
    val tree by vm.tree(treeId).collectAsState(initial = null)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settingsRepo = remember { (context.applicationContext as BahceApp).settings }
    var pending by remember { mutableStateOf<MaintenanceRecord?>(null) }
    var showPermissionInfo by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    // Kayıt sürerken düğme kilitlenir, iki kez basılınca kayıt iki kez eklenmez.
    var saving by remember { mutableStateOf(false) }

    fun save(record: MaintenanceRecord) {
        vm.saveMaintenance(record, onFailure = { saving = false }, onDone = onBack)
    }

    // İzin sonucu ne olursa olsun kayıt yapılır.
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> pending?.let { save(it) } }

    MaintenanceFormContent(
        treeId = treeId,
        treeName = tree?.name,
        existing = existing,
        saving = saving,
        onBack = onBack,
        onDelete = { confirmDelete = true },
        onSave = { record ->
            saving = true
            pending = record
            scope.launch {
                val enabled = settingsRepo.get().enabled
                val asked = settingsRepo.permissionAsked()
                if (enabled && record.nextDueDate != null && needsNotificationPermission(context) && !asked) {
                    showPermissionInfo = true
                } else {
                    save(record)
                }
            }
        }
    )

    if (showPermissionInfo) {
        AlertDialog(
            onDismissRequest = { },
            icon = { Icon(Icons.Default.Notifications, contentDescription = null) },
            title = { Text("Hatırlatıcı bildirimi") },
            text = {
                Text(
                    "Sonraki tarihten 1 gün önce ve tarih gününde hatırlatma gönderebilmek " +
                        "için bildirim iznine ihtiyaç var."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showPermissionInfo = false
                    scope.launch {
                        settingsRepo.markPermissionAsked()
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }) { Text("İzin ver") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showPermissionInfo = false
                    scope.launch {
                        settingsRepo.markPermissionAsked()
                        pending?.let { save(it) }
                    }
                }) { Text("Şimdi değil") }
            }
        )
    }

    if (confirmDelete && existing != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Kayıt silinsin mi?") },
            text = { Text("Bu bakım kaydı silinecek.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    vm.deleteMaintenance(existing, onDone = onBack)
                }) { Text("Sil") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Vazgeç") }
            }
        )
    }
}

/** Sonraki tarih için hızlı seçenekler: kayıt tarihine eklenir. */
private val nextOptions: List<Pair<String, (LocalDate) -> LocalDate>> = listOf(
    "1 hafta" to { d: LocalDate -> d.plusWeeks(1) },
    "3 hafta" to { d: LocalDate -> d.plusWeeks(3) },
    "1 ay" to { d: LocalDate -> d.plusMonths(1) },
    "3 ay" to { d: LocalDate -> d.plusMonths(3) },
    "1 yıl" to { d: LocalDate -> d.plusYears(1) }
)

/**
 * Bakım kaydı formunun görünümü: ne yapıldı, ne zaman, hangi ürünle ve bir sonraki ne zaman.
 * ViewModel'e bağlı değildir; ekran görüntüsü testlerinde örnek veriyle çizilir.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MaintenanceFormContent(
    treeId: Long,
    treeName: String?,
    existing: MaintenanceRecord?,
    saving: Boolean,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    onSave: (MaintenanceRecord) -> Unit
) {
    var typeName by rememberSaveable { mutableStateOf(existing?.type ?: MaintenanceType.ILACLAMA.name) }
    var product by rememberSaveable { mutableStateOf(existing?.productName ?: "") }
    var dose by rememberSaveable { mutableStateOf(existing?.dose ?: "") }
    var dateIso by rememberSaveable { mutableStateOf(existing?.date ?: LocalDate.now().toString()) }
    var nextIso by rememberSaveable { mutableStateOf(existing?.nextDueDate) }
    var note by rememberSaveable { mutableStateOf(existing?.note ?: "") }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showNextPicker by rememberSaveable { mutableStateOf(false) }

    // Hızlı seçim çipleri, kayıt tarihinden itibaren hesaplanır.
    val baseDate = LocalDate.parse(dateIso.take(10))
    val chosenQuick = nextOptions.firstOrNull { (_, f) -> f(baseDate).toString() == nextIso }?.first

    FormScaffold(
        title = if (existing == null) "Yeni bakım kaydı" else "Bakım kaydı",
        subtitle = treeName,
        onClose = onBack,
        saveText = "Kaydet",
        saveEnabled = !saving,
        onSave = {
            onSave(
                MaintenanceRecord(
                    id = existing?.id ?: 0L,
                    treeId = treeId,
                    type = typeName,
                    productName = product.trim().ifBlank { null },
                    dose = dose.trim().ifBlank { null },
                    date = dateIso,
                    nextDueDate = nextIso,
                    note = note.trim().ifBlank { null },
                    createdAt = existing?.createdAt ?: System.currentTimeMillis()
                )
            )
        },
        actions = {
            if (existing != null) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Sil")
                }
            }
        }
    ) {
        FormSection(title = "Ne yapıldı?") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MaintenanceType.entries.forEach { t ->
                    ChoiceChip(
                        text = t.label,
                        selected = typeName == t.name,
                        onClick = { typeName = t.name }
                    )
                }
            }
            PickerRow(
                icon = Icons.Default.DateRange,
                label = "Yapıldığı tarih",
                value = formatDate(dateIso),
                onClick = { showDatePicker = true }
            )
        }

        FormSection(title = "Ürün", hint = "İsteğe bağlı") {
            OutlinedTextField(
                value = product,
                onValueChange = { product = it },
                label = { Text("Ürün adı") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = dose,
                onValueChange = { dose = it },
                label = { Text("Doz") },
                placeholder = { Text("örn. 10 ml/L, 2 kg") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        FormSection(
            title = "Hatırlatma",
            hint = "Sonraki tarihten 1 gün önce ve günü geldiğinde bildirim gelir"
        ) {
            val next = nextIso
            PickerRow(
                icon = Icons.Default.Notifications,
                label = "Sonraki tarih",
                value = if (next == null) "Hatırlatma yok" else "${formatDate(next)} · ${relativeDays(next)}",
                valueColor = if (next == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                onClick = { showNextPicker = true }
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChoiceChip(text = "Yok", selected = next == null, onClick = { nextIso = null })
                nextOptions.forEach { (label, f) ->
                    ChoiceChip(
                        text = label,
                        selected = chosenQuick == label,
                        onClick = { nextIso = f(baseDate).toString() }
                    )
                }
            }
        }

        FormSection(title = "Not", hint = "İsteğe bağlı") {
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                placeholder = { Text("Gözlem, hava durumu, sonuç...") },
                minLines = 2,
                maxLines = 5,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showDatePicker) {
        AppDatePickerDialog(
            initialIso = dateIso,
            onConfirm = {
                dateIso = it
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showNextPicker) {
        AppDatePickerDialog(
            initialIso = nextIso ?: dateIso,
            onConfirm = {
                nextIso = it
                showNextPicker = false
            },
            onDismiss = { showNextPicker = false }
        )
    }
}

/** "bugün", "yarın", "12 gün sonra", "3 gün önce". */
internal fun relativeDays(iso: String): String {
    val days = daysUntil(iso)
    return when {
        days == 0L -> "bugün"
        days == 1L -> "yarın"
        days == -1L -> "dün"
        days > 1 -> "$days gün sonra"
        else -> "${-days} gün önce"
    }
}
