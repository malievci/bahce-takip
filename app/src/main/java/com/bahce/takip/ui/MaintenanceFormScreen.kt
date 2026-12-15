package com.bahce.takip.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.bahce.takip.BahceApp
import com.bahce.takip.reminders.needsNotificationPermission
import kotlinx.coroutines.launch
import com.bahce.takip.data.MaintenanceRecord
import com.bahce.takip.data.MaintenanceType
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MaintenanceForm(
    vm: TreeViewModel,
    treeId: Long,
    existing: MaintenanceRecord?,
    onBack: () -> Unit
) {
    var typeName by rememberSaveable { mutableStateOf(existing?.type ?: MaintenanceType.ILACLAMA.name) }
    var product by rememberSaveable { mutableStateOf(existing?.productName ?: "") }
    var dose by rememberSaveable { mutableStateOf(existing?.dose ?: "") }
    var dateIso by rememberSaveable { mutableStateOf(existing?.date ?: LocalDate.now().toString()) }
    var nextIso by rememberSaveable { mutableStateOf(existing?.nextDueDate) }
    var note by rememberSaveable { mutableStateOf(existing?.note ?: "") }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showNextPicker by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    // Hızlı seçim çipleri, kayıt tarihinden itibaren hesaplanır.
    val baseDate = LocalDate.parse(dateIso.take(10))

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settingsRepo = remember { (context.applicationContext as BahceApp).settings }
    var showPermissionInfo by remember { mutableStateOf(false) }
    // Kayıt sürerken düğme kilitlenir, iki kez basılınca kayıt iki kez eklenmez.
    var saving by remember { mutableStateOf(false) }

    fun save() {
        vm.saveMaintenance(
            record = MaintenanceRecord(
                id = existing?.id ?: 0L,
                treeId = treeId,
                type = typeName,
                productName = product.trim().ifBlank { null },
                dose = dose.trim().ifBlank { null },
                date = dateIso,
                nextDueDate = nextIso,
                note = note.trim().ifBlank { null },
                createdAt = existing?.createdAt ?: System.currentTimeMillis()
            ),
            onFailure = { saving = false },
            onDone = onBack
        )
    }

    // İzin sonucu ne olursa olsun kayıt yapılır.
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> save() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) "Yeni bakım kaydı" else "Bakım kaydı") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    if (existing != null) {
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
            Text("İşlem türü", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MaintenanceType.entries.forEach { t ->
                    FilterChip(
                        selected = typeName == t.name,
                        onClick = { typeName = t.name },
                        label = { Text(t.label) }
                    )
                }
            }

            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Tarih: ${formatDate(dateIso)}")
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
                label = { Text("Doz (örn. 10 ml/L, 2 kg)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Sonraki yapılacak tarih", style = MaterialTheme.typography.labelLarge)
            Text(
                text = nextIso?.let { formatDate(it) } ?: "Belirlenmedi",
                style = MaterialTheme.typography.bodyLarge
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = { nextIso = baseDate.plusWeeks(1).toString() },
                    label = { Text("1 hafta") }
                )
                AssistChip(
                    onClick = { nextIso = baseDate.plusWeeks(3).toString() },
                    label = { Text("3 hafta") }
                )
                AssistChip(
                    onClick = { nextIso = baseDate.plusMonths(1).toString() },
                    label = { Text("1 ay") }
                )
                AssistChip(
                    onClick = { nextIso = baseDate.plusMonths(3).toString() },
                    label = { Text("3 ay") }
                )
                AssistChip(
                    onClick = { nextIso = baseDate.plusYears(1).toString() },
                    label = { Text("1 yıl") }
                )
                AssistChip(
                    onClick = { showNextPicker = true },
                    label = { Text("Tarih seç") }
                )
            }
            if (nextIso != null) {
                TextButton(onClick = { nextIso = null }) {
                    Text("Sonraki tarihi temizle")
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Not (isteğe bağlı)") },
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    saving = true
                    scope.launch {
                        val enabled = settingsRepo.get().enabled
                        val asked = settingsRepo.permissionAsked()
                        if (enabled && nextIso != null && needsNotificationPermission(context) && !asked) {
                            showPermissionInfo = true
                        } else {
                            save()
                        }
                    }
                },
                enabled = !saving,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Kaydet")
            }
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

    if (showPermissionInfo) {
        AlertDialog(
            onDismissRequest = { },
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
                        save()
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
