package com.bahce.takip.ui

import android.net.Uri
import android.content.ActivityNotFoundException
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.bahce.takip.ui.theme.backdropCardColors
import com.bahce.takip.data.MaintenanceRecord
import com.bahce.takip.data.MaintenanceType
import com.bahce.takip.data.Tree
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.ui.text.font.FontWeight
import com.bahce.takip.data.TreePhoto
import com.bahce.takip.data.activeDueRecords
import com.bahce.takip.data.daysUntil
import com.bahce.takip.data.displayName
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun DetailScreen(
    vm: TreeViewModel,
    treeId: Long,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onNotes: () -> Unit,
    onAddMaintenance: () -> Unit,
    onOpenMaintenance: (Long) -> Unit,
    initialTab: Int = 0
) {
    val tree by vm.tree(treeId).collectAsState(initial = null)
    val photos by vm.photos(treeId).collectAsState(initial = emptyList())
    val records by vm.maintenance(treeId).collectAsState(initial = emptyList())
    val speciesId = tree?.speciesId
    val latinName by produceState<String?>(initialValue = null, speciesId) {
        value = speciesId?.let { vm.getSpecies(it)?.latinName }
    }
    var viewing by remember { mutableStateOf<TreePhoto?>(null) }
    var pendingUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var pendingFromCamera by rememberSaveable { mutableStateOf(false) }
    var pendingCameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var showAddChoice by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(initialTab) }

    val activeIds = remember(records) { activeDueRecords(records).map { it.id }.toSet() }
    val upcoming = remember(records) { upcomingInfo(records) }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingUri = uri
            pendingFromCamera = false
        }
    }

    // Kamera: fotoğraf önbelleğe çekilir, onay ekranında ✓ ile eklenir.
    // Kamera uygulaması açıkken ekran yeniden oluşturulabileceği için adres kaydedilir.
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            pendingUri = pendingCameraUri
            pendingFromCamera = true
        }
        pendingCameraUri = null
    }

    fun launchCamera() {
        val uri = newCameraUri(context, "foto")
        pendingCameraUri = uri
        try {
            cameraLauncher.launch(uri)
        } catch (e: ActivityNotFoundException) {
            pendingCameraUri = null
            Toast.makeText(context, "Kamera uygulaması bulunamadı", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tree?.name ?: "") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    IconButton(onClick = onNotes) {
                        Icon(Icons.Default.Info, contentDescription = "Notlar")
                    }
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Düzenle")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                if (tab == 0) {
                    showAddChoice = true
                } else {
                    onAddMaintenance()
                }
            }) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = if (tab == 0) "Fotoğraf ekle" else "Bakım kaydı ekle"
                )
            }
        }
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tree?.let { t ->
                item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                    TreeHeader(t, latinName)
                }
            }

            upcoming?.let { (text, overdue) ->
                item(key = "upcoming", span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (overdue) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }

            item(key = "watering", span = { GridItemSpan(maxLineSpan) }) {
                WateringCard(records = records, onWater = { vm.waterNow(treeId) })
            }

            item(key = "tabs", span = { GridItemSpan(maxLineSpan) }) {
                TabRow(selectedTabIndex = tab) {
                    Tab(
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        text = { Text("Fotoğraflar (${photos.size})") }
                    )
                    Tab(
                        selected = tab == 1,
                        onClick = { tab = 1 },
                        text = { Text("Bakım (${records.size})") }
                    )
                }
            }

            if (tab == 0) {
                if (photos.isEmpty()) {
                    item(key = "noPhotos", span = { GridItemSpan(maxLineSpan) }) {
                        EmptyHint("Henüz fotoğraf yok. + ile ekleyebilirsiniz.")
                    }
                }
                items(photos, key = { "p${it.id}" }) { photo ->
                    PhotoCell(
                        photo = photo,
                        onClick = { viewing = photo },
                        onLongClick = { tree?.let { t -> vm.setCover(t, photo) } }
                    )
                }
            } else {
                if (records.isEmpty()) {
                    item(key = "noRecords", span = { GridItemSpan(maxLineSpan) }) {
                        EmptyHint("Henüz bakım kaydı yok. + ile ekleyebilirsiniz.")
                    }
                }
                items(
                    records,
                    key = { "m${it.id}" },
                    span = { GridItemSpan(maxLineSpan) }
                ) { record ->
                    MaintenanceRow(
                        record = record,
                        active = record.id in activeIds,
                        onClick = { onOpenMaintenance(record.id) }
                    )
                }
            }
        }
    }

    viewing?.let { photo ->
        PhotoViewer(photo = photo, onDismiss = { viewing = null })
    }

    pendingUri?.let { uri ->
        AddPhotoDialog(
            uri = uri,
            fromCamera = pendingFromCamera,
            vm = vm,
            onSave = { takenDate, dateSource, note ->
                vm.addPhoto(treeId, uri, takenDate, dateSource, note)
                pendingUri = null
            },
            onCancel = { pendingUri = null }
        )
    }

    if (showAddChoice) {
        AlertDialog(
            onDismissRequest = { showAddChoice = false },
            title = { Text("Fotoğraf ekle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionButton(
                        text = "Galeriden seç",
                        onClick = {
                            showAddChoice = false
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    ActionButton(
                        text = "Kamera ile çek",
                        onClick = {
                            showAddChoice = false
                            launchCamera()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showAddChoice = false }) { Text("Vazgeç") }
            }
        )
    }
}

/** En yakın bekleyen iş: ("Yaklaşan: Gübreleme, 12 gün sonra", gecikmiş mi). */
private fun upcomingInfo(records: List<MaintenanceRecord>): Pair<String, Boolean>? {
    val next = activeDueRecords(records).minByOrNull { it.nextDueDate.orEmpty() } ?: return null
    val due = next.nextDueDate ?: return null
    val days = daysUntil(due)
    val name = displayName(next)
    return when {
        days < 0 -> "Gecikmiş: $name, ${-days} gün" to true
        days == 0L -> "Yaklaşan: $name, bugün" to false
        days == 1L -> "Yaklaşan: $name, yarın" to false
        else -> "Yaklaşan: $name, $days gün sonra" to false
    }
}

@Composable
private fun EmptyHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
    )
}

@Composable
private fun MaintenanceRow(
    record: MaintenanceRecord,
    active: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = backdropCardColors()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(displayName(record), style = MaterialTheme.typography.titleMedium)
                Text(formatDate(record.date), style = MaterialTheme.typography.bodySmall)
            }
            val detail = listOfNotNull(
                record.productName?.takeIf { it.isNotBlank() },
                record.dose?.takeIf { it.isNotBlank() }
            ).joinToString(" · ")
            if (detail.isNotEmpty()) {
                Text(detail, style = MaterialTheme.typography.bodyMedium)
            }
            record.note?.takeIf { it.isNotBlank() }?.let { note ->
                Text(note, style = MaterialTheme.typography.bodySmall)
            }
            record.nextDueDate?.let { next ->
                val overdue = active && daysUntil(next) < 0
                Text(
                    text = if (overdue) "Sonraki: ${formatDate(next)} · Gecikmiş"
                    else "Sonraki: ${formatDate(next)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (overdue) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TreeHeader(tree: Tree, latinName: String?) {
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Text(tree.name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        if (!latinName.isNullOrBlank()) {
            Text(latinName, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic)
        }
        Text(
            text = tree.plantingDate?.let { "Dikim: ${formatDate(it)}" } ?: "Dikim tarihi girilmedi",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.width(110.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatCard(label = "Yaş", value = ageText(tree.plantingDate))
                StatCard(label = "Tür", value = tree.type.ifBlank { "-" })
                StatCard(label = "Konum", value = tree.location?.takeIf { it.isNotBlank() } ?: "-")
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(0.8f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                val cover = tree.coverPhotoPath
                if (cover != null) {
                    AsyncImage(
                        model = File(cover),
                        contentDescription = tree.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text("Kapak fotoğrafı yok", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Text(
            "Kapak yapmak için bir fotoğrafa uzun basın.",
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun StatCard(label: String, value: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

private fun ageText(plantingDate: String?): String {
    if (plantingDate.isNullOrBlank()) return "-"
    val days = ChronoUnit.DAYS.between(LocalDate.parse(plantingDate.take(10)), LocalDate.now())
    return when {
        days < 0 -> "-"
        days < 30 -> "$days gün"
        days < 365 -> "${days / 30} ay"
        else -> "${days / 365} yıl"
    }
}

/** Sulama takvimi: bu haftanın günleri, sulama günü koyu yeşil. "Sulandı" tek dokunuşla kayıt ekler. */
@Composable
private fun WateringCard(records: List<MaintenanceRecord>, onWater: () -> Unit) {
    val today = LocalDate.now()
    val last = records
        .filter { it.type == MaintenanceType.SULAMA.name }
        .maxWithOrNull(compareBy<MaintenanceRecord>({ it.date }, { it.id }))
    val due = last?.nextDueDate?.let { LocalDate.parse(it.take(10)) }
    val dark = MaterialTheme.colorScheme.primary
    val days = (0L..6L).map { today.plusDays(it) }

    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Sulama takvimi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                text = when {
                    last == null -> "Henüz sulama kaydı yok. Sulandığında takvim oluşur."
                    due == null -> "Sonraki sulama tarihi yok."
                    due.isBefore(today) -> "Sulama gecikti: ${formatDate(due.toString())}"
                    due == today -> "Bugün sulanmalı"
                    else -> "Sonraki sulama: ${formatDate(due.toString())}"
                },
                style = MaterialTheme.typography.bodySmall
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                days.forEach { d ->
                    val isDue = due != null && (d == due || (due.isBefore(today) && d == today))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isDue) dark else MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "${d.dayOfMonth}",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isDue) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.forLanguageTag("tr-TR")),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDue) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            Button(
                onClick = onWater,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = dark)
            ) {
                Text("Sulandı")
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PhotoCell(
    photo: TreePhoto,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        AsyncImage(
            model = File(photo.filePath),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
        )
        Text(
            formatDate(photo.takenDate),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(start = 4.dp, top = 4.dp, end = 4.dp)
        )
        photo.note?.takeIf { it.isNotBlank() }?.let { note ->
            Text(
                note,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

@Composable
private fun PhotoViewer(photo: TreePhoto, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable { onDismiss() }
        ) {
            AsyncImage(
                model = File(photo.filePath),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Color(0x99000000))
                    .padding(16.dp)
            ) {
                Text(
                    formatDate(photo.takenDate),
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium
                )
                photo.note?.takeIf { it.isNotBlank() }?.let { note ->
                    Text(note, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
