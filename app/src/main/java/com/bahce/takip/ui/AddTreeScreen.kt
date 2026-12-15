package com.bahce.takip.ui

import android.content.ActivityNotFoundException
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.bahce.takip.data.Category
import com.bahce.takip.data.Tree
import com.bahce.takip.data.Species
import com.bahce.takip.data.speciesDisplayName
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

private data class TemplateOffer(
    val treeId: Long,
    val speciesId: Long,
    val speciesName: String,
    val count: Int
)

/** treeId null ise yeni bitki, doluysa o bitkinin düzenlenmesi. */
@Composable
fun TreeFormScreen(vm: TreeViewModel, treeId: Long?, onBack: () -> Unit) {
    if (treeId == null) {
        TreeForm(vm = vm, existing = null, onBack = onBack)
    } else {
        val existing by produceState<Tree?>(initialValue = null, treeId) {
            value = vm.tree(treeId).first()
        }
        val loaded = existing
        if (loaded == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            TreeForm(vm = vm, existing = loaded, onBack = onBack)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TreeForm(vm: TreeViewModel, existing: Tree?, onBack: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(existing?.name ?: "") }
    var speciesId by rememberSaveable { mutableStateOf(existing?.speciesId) }
    var location by rememberSaveable { mutableStateOf(existing?.location ?: "") }
    var dateIso by rememberSaveable {
        mutableStateOf(existing?.plantingDate ?: LocalDate.now().toString())
    }
    var coverUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var coverFromCamera by rememberSaveable { mutableStateOf(false) }
    var category by rememberSaveable { mutableStateOf(existing?.category ?: Category.AGAC) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showQuickAdd by rememberSaveable { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    var offer by remember { mutableStateOf<TemplateOffer?>(null) }
    // Kayıt sürerken düğme kilitlenir, iki kez basılınca bitki iki kez eklenmez.
    var saving by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val speciesList by vm.species.collectAsState()
    val selected = speciesList.firstOrNull { it.id == speciesId }

    val coverPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coverUri = uri
            coverFromCamera = false
        }
    }

    val context = LocalContext.current

    // Kamera: fotoğraf uygulamanın önbellek klasörüne çekilir, kayıtta kalıcı klasöre kopyalanır.
    // Kamera uygulaması açıkken ekran yeniden oluşturulabileceği için adres kaydedilir.
    var pendingCameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            coverUri = pendingCameraUri
            coverFromCamera = true
        }
        pendingCameraUri = null
    }

    fun launchCamera() {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "kapak_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        pendingCameraUri = uri
        try {
            cameraLauncher.launch(uri)
        } catch (e: ActivityNotFoundException) {
            pendingCameraUri = null
            Toast.makeText(context, "Kamera uygulaması bulunamadı", Toast.LENGTH_SHORT).show()
        }
    }

    val preview: Any? = coverUri ?: existing?.coverPhotoPath?.let { File(it) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) "Yeni bitki" else "Bitkiyi düzenle") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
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
                label = { Text("İsim *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Category.all.forEach { code ->
                    FilterChip(
                        selected = category == code,
                        onClick = { category = code },
                        label = { Text(Category.label(code)) }
                    )
                }
            }

            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = it }
            ) {
                OutlinedTextField(
                    value = selected?.let { speciesDisplayName(it) } ?: "Belirtilmedi",
                    onValueChange = {},
                    readOnly = true,
                    singleLine = true,
                    label = { Text("Tür") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Belirtilmedi") },
                        onClick = {
                            speciesId = null
                            expanded = false
                        }
                    )
                    speciesList.forEach { s ->
                        DropdownMenuItem(
                            text = { Text(speciesDisplayName(s)) },
                            onClick = {
                                speciesId = s.id
                                expanded = false
                            }
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("+ Yeni tür ekle") },
                        onClick = {
                            expanded = false
                            showQuickAdd = true
                        }
                    )
                }
            }

            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("Konum (örn. Doğu sıra, 3. bitki)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            ActionButton(
                text = "Dikim tarihi: ${formatDate(dateIso)}",
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth()
            )

            ActionButton(
                text = if (preview == null) "Kapak fotoğrafı seç" else "Kapak fotoğrafını değiştir",
                onClick = {
                    coverPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )

            ActionButton(
                text = "Kamera ile çek",
                onClick = { launchCamera() },
                modifier = Modifier.fillMaxWidth()
            )

            if (preview != null) {
                AsyncImage(
                    model = preview,
                    contentDescription = "Kapak önizleme",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                )
            }

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = {
                    saving = true
                    if (existing == null) {
                        vm.addTree(
                            name.trim(),
                            selected,
                            location.trim().ifBlank { null },
                            dateIso,
                            coverUri,
                            coverFromCamera,
                            category,
                            onFailure = { saving = false }
                        ) { newTreeId ->
                            scope.launch {
                                val count = selected?.let { vm.taskCount(it.id) } ?: 0
                                if (selected != null && count > 0) {
                                    offer = TemplateOffer(newTreeId, selected.id, selected.name, count)
                                } else {
                                    onBack()
                                }
                            }
                        }
                    } else {
                        vm.updateTree(
                            existing,
                            name.trim(),
                            selected,
                            location.trim().ifBlank { null },
                            dateIso,
                            coverUri,
                            coverFromCamera = coverFromCamera,
                            category = category,
                            onFailure = { saving = false },
                            onDone = onBack
                        )
                    }
                },
                enabled = name.isNotBlank() && !saving,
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

    if (showQuickAdd) {
        QuickSpeciesDialog(
            onSave = { newName, latin ->
                showQuickAdd = false
                val duplicate = speciesList.firstOrNull { it.name.equals(newName, ignoreCase = true) }
                if (duplicate != null) {
                    speciesId = duplicate.id
                } else {
                    vm.saveSpecies(Species(name = newName, latinName = latin)) { newId ->
                        speciesId = newId
                    }
                }
            },
            onDismiss = { showQuickAdd = false }
        )
    }

    offer?.let { o ->
        AlertDialog(
            onDismissRequest = { },
            title = { Text("Bakım hatırlatıcıları") },
            text = {
                Text(
                    "${o.speciesName} türünün ${o.count} bakım şablonu var. " +
                        "Bu bitki için bugünden başlayarak hatırlatıcılar eklensin mi?"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    offer = null
                    vm.applyTemplatesToTree(o.treeId, o.speciesId, LocalDate.now(), onDone = onBack)
                }) { Text("Ekle") }
            },
            dismissButton = {
                TextButton(onClick = {
                    offer = null
                    onBack()
                }) { Text("Hayır") }
            }
        )
    }
}
