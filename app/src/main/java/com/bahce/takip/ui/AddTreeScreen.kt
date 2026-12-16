package com.bahce.takip.ui

import android.content.ActivityNotFoundException
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.bahce.takip.data.Category
import com.bahce.takip.data.Species
import com.bahce.takip.data.Tree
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

/** Bitki formunda girilen değerler. */
data class TreeInput(
    val name: String,
    val species: Species?,
    val location: String?,
    val dateIso: String,
    val coverUri: Uri?,
    val coverFromCamera: Boolean,
    val category: String
)

/** treeId null ise yeni bitki, doluysa o bitkinin düzenlenmesi. */
@Composable
fun TreeFormScreen(
    vm: TreeViewModel,
    treeId: Long?,
    onBack: () -> Unit,
    initialCategory: String? = null
) {
    if (treeId == null) {
        TreeForm(vm = vm, existing = null, onBack = onBack, initialCategory = initialCategory)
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

/** Kaydetme ve şablon önerisi; görünüm [TreeFormContent]'tedir. */
@Composable
private fun TreeForm(
    vm: TreeViewModel,
    existing: Tree?,
    onBack: () -> Unit,
    initialCategory: String? = null
) {
    val speciesList by vm.species.collectAsState()
    var offer by remember { mutableStateOf<TemplateOffer?>(null) }
    // Kayıt sürerken düğme kilitlenir, iki kez basılınca bitki iki kez eklenmez.
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    TreeFormContent(
        existing = existing,
        speciesList = speciesList,
        saving = saving,
        onBack = onBack,
        initialCategory = initialCategory?.takeIf { it in Category.all } ?: Category.AGAC,
        onCreateSpecies = { name, latin, onCreated ->
            val duplicate = speciesList.firstOrNull { it.name.equals(name, ignoreCase = true) }
            if (duplicate != null) {
                onCreated(duplicate.id)
            } else {
                vm.saveSpecies(Species(name = name, latinName = latin), onCreated)
            }
        },
        onSave = { input ->
            saving = true
            if (existing == null) {
                vm.addTree(
                    input.name,
                    input.species,
                    input.location,
                    input.dateIso,
                    input.coverUri,
                    input.coverFromCamera,
                    input.category,
                    onFailure = { saving = false }
                ) { newTreeId ->
                    scope.launch {
                        val selected = input.species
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
                    input.name,
                    input.species,
                    input.location,
                    input.dateIso,
                    input.coverUri,
                    coverFromCamera = input.coverFromCamera,
                    category = input.category,
                    onFailure = { saving = false },
                    onDone = onBack
                )
            }
        }
    )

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

/**
 * Bitki formunun görünümü: kapak fotoğrafı, temel bilgiler, yer ve tarih.
 * ViewModel'e bağlı değildir; ekran görüntüsü testlerinde örnek veriyle çizilir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TreeFormContent(
    existing: Tree?,
    speciesList: List<Species>,
    saving: Boolean,
    onBack: () -> Unit,
    onSave: (TreeInput) -> Unit,
    onCreateSpecies: (name: String, latin: String?, onCreated: (Long) -> Unit) -> Unit,
    initialCategory: String = Category.AGAC
) {
    var name by rememberSaveable { mutableStateOf(existing?.name ?: "") }
    var speciesId by rememberSaveable { mutableStateOf(existing?.speciesId) }
    var location by rememberSaveable { mutableStateOf(existing?.location ?: "") }
    var dateIso by rememberSaveable {
        mutableStateOf(existing?.plantingDate ?: LocalDate.now().toString())
    }
    var coverUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var coverFromCamera by rememberSaveable { mutableStateOf(false) }
    var category by rememberSaveable { mutableStateOf(existing?.category ?: initialCategory) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showQuickAdd by rememberSaveable { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }

    val selected = speciesList.firstOrNull { it.id == speciesId }
    val context = LocalContext.current

    val coverPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coverUri = uri
            coverFromCamera = false
        }
    }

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

    FormScaffold(
        title = if (existing == null) "Yeni bitki" else "Bitkiyi düzenle",
        onClose = onBack,
        saveText = if (existing == null) "Bitkiyi ekle" else "Kaydet",
        saveEnabled = name.isNotBlank() && !saving,
        onSave = {
            onSave(
                TreeInput(
                    name = name.trim(),
                    species = selected,
                    location = location.trim().ifBlank { null },
                    dateIso = dateIso,
                    coverUri = coverUri,
                    coverFromCamera = coverFromCamera,
                    category = category
                )
            )
        }
    ) {
        CoverPicker(
            preview = preview,
            onGallery = {
                coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onCamera = { launchCamera() }
        )

        FormSection(title = "Bitki") {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("İsim") },
                placeholder = { Text("örn. Bahçe zeytini") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                "Kategori",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Category.all.forEach { code ->
                    ChoiceChip(
                        text = Category.label(code),
                        selected = category == code,
                        onClick = { category = code },
                        icon = categoryIcon(code)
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
                    supportingText = {
                        Text("Türün bakım şablonları bu bitkiye hatırlatıcı olarak eklenebilir")
                    },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    shape = RoundedCornerShape(14.dp),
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
                        text = { Text("Yeni tür ekle", color = MaterialTheme.colorScheme.primary) },
                        leadingIcon = {
                            Icon(AppIcons.Leaf, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        },
                        onClick = {
                            expanded = false
                            showQuickAdd = true
                        }
                    )
                }
            }
        }

        FormSection(title = "Yer ve tarih") {
            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("Konum") },
                placeholder = { Text("örn. Doğu sıra, 3. bitki") },
                leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                maxLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            PickerRow(
                icon = Icons.Default.DateRange,
                label = "Dikim tarihi",
                value = formatDate(dateIso),
                onClick = { showDatePicker = true }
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

    if (showQuickAdd) {
        QuickSpeciesDialog(
            onSave = { newName, latin ->
                showQuickAdd = false
                onCreateSpecies(newName, latin) { newId -> speciesId = newId }
            },
            onDismiss = { showQuickAdd = false }
        )
    }
}

/** Kategori çiplerinin simgesi. */
private fun categoryIcon(code: String): ImageVector = when (code) {
    Category.CICEK -> AppIcons.Sparkle
    Category.BOSTAN -> AppIcons.Drop
    else -> AppIcons.Leaf
}

/**
 * Kapak fotoğrafı alanı. Fotoğraf yoksa kesik çerçeveli boş alan ve "Galeri" / "Kamera"
 * düğmeleri; varsa fotoğraf ve üzerinde aynı iki düğme.
 */
@Composable
private fun CoverPicker(preview: Any?, onGallery: () -> Unit, onCamera: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .clip(shape)
            .then(
                if (preview == null) {
                    // Opak zemin: arkadaki soluk ikon görseli alanın içinden görünmesin.
                    Modifier
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f))
                        .border(
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                            shape
                        )
                } else {
                    Modifier
                }
            )
    ) {
        if (preview != null) {
            AsyncImage(
                model = preview,
                contentDescription = "Kapak fotoğrafı",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Düğmeler fotoğrafın üzerinde de okunsun diye alttan koyulaşan gölge.
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.5f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.45f)
                        )
                    )
            )
        } else {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconBadge(
                    AppIcons.Gallery,
                    container = MaterialTheme.colorScheme.surfaceContainerLowest,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    "Kapak fotoğrafı",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    "İsteğe bağlı; sonra da eklenebilir",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f)
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CoverButton(AppIcons.Gallery, if (preview == null) "Galeri" else "Değiştir", onGallery)
            CoverButton(AppIcons.Camera, "Kamera", onCamera)
        }
    }
}

@Composable
private fun CoverButton(icon: ImageVector, text: String, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.95f),
            contentColor = MaterialTheme.colorScheme.primary
        )
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text)
    }
}
