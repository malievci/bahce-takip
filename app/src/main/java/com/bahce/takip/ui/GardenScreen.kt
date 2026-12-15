package com.bahce.takip.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.bahce.takip.data.Category
import com.bahce.takip.data.Garden
import com.bahce.takip.data.GardenCell
import com.bahce.takip.data.Tree
import java.io.File

/**
 * Bahçe oyunu: 6 x 4 ızgara. Gerçek bitkiler bakım durumuna göre solar (gecikmiş bakım),
 * harici bitkiler oyuna özeldir ve hiçbir zaman solmaz. Oyundan gerçek bitkilere veri yazılmaz.
 */
@Composable
fun GardenScreen(vm: TreeViewModel, onBack: () -> Unit) {
    val cells by vm.garden.collectAsState()
    val trees by vm.trees.collectAsState()
    val status by vm.gardenStatus.collectAsState()

    var emptyAt by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var menuCell by remember { mutableStateOf<GardenCell?>(null) }
    var movingCell by remember { mutableStateOf<GardenCell?>(null) }

    val treeById = trees.associateBy { it.id }
    val placedTreeIds = cells.mapNotNull { it.treeId }.toSet()

    GardenContent(
        cells = cells,
        trees = trees,
        status = status,
        moving = movingCell != null,
        onBack = onBack,
        onCancelMove = { movingCell = null },
        onCellClick = { x, y, cell ->
            val moving = movingCell
            when {
                cell == null && moving != null -> {
                    vm.moveCell(moving, x, y)
                    movingCell = null
                }
                cell == null -> emptyAt = x to y
                else -> menuCell = cell
            }
        }
    )

    emptyAt?.let { (x, y) ->
        PlacePicker(
            available = trees.filter { it.id !in placedTreeIds },
            onPlaceTree = { id ->
                vm.placeTree(x, y, id)
                emptyAt = null
            },
            onPlaceExtra = { name, species ->
                vm.placeExtra(x, y, name, species)
                emptyAt = null
            },
            onDismiss = { emptyAt = null }
        )
    }

    menuCell?.let { cell ->
        val name = cell.treeId?.let { treeById[it]?.name } ?: cell.extraName ?: ""
        AlertDialog(
            onDismissRequest = { menuCell = null },
            title = { Text(name) },
            text = {
                Column {
                    TextButton(onClick = {
                        movingCell = cell
                        menuCell = null
                    }) { Text("Taşı") }
                    TextButton(onClick = {
                        vm.removeCell(cell)
                        menuCell = null
                    }) { Text("Kaldır") }
                }
            },
            confirmButton = {
                TextButton(onClick = { menuCell = null }) { Text("Vazgeç") }
            }
        )
    }
}

/**
 * Bahçe Oyunu ekranının görünümü. Veriyi parametre olarak alır, ViewModel'e bağlı değildir;
 * böylece ekran görüntüsü testlerinde örnek veriyle çizilebilir.
 *
 * [status]: bitki id -> en yakın bekleyen işe kalan gün (negatif = gecikmiş).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GardenContent(
    cells: List<GardenCell>,
    trees: List<Tree>,
    status: Map<Long, Long>,
    moving: Boolean,
    onBack: () -> Unit,
    onCancelMove: () -> Unit,
    onCellClick: (x: Int, y: Int, cell: GardenCell?) -> Unit
) {
    val byPos = cells.associateBy { it.gridX to it.gridY }
    val treeById = trees.associateBy { it.id }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bahçe Oyunu") },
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
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (!moving) {
                    "Boş hücreye dokunarak bitki ekleyin. Dolu hücreye dokunursanız taşıyabilir veya kaldırabilirsiniz."
                } else {
                    "Taşımak için boş bir hücreye dokunun."
                },
                style = MaterialTheme.typography.bodyMedium
            )
            if (moving) {
                ActionButton(
                    text = "Taşımayı iptal et",
                    onClick = onCancelMove,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            for (y in 0 until Garden.ROWS) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (x in 0 until Garden.COLS) {
                        val cell = byPos[x to y]
                        val overdue = cell?.treeId?.let { status[it] }?.let { -it }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                                .clickable { onCellClick(x, y, cell) }
                        ) {
                            CellContent(
                                cell = cell,
                                tree = cell?.treeId?.let { treeById[it] },
                                overdue = overdue
                            )
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun CellContent(cell: GardenCell?, tree: Tree?, overdue: Long?) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (cell == null) Color(0x33FFFFFF) else MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f)),
        contentAlignment = Alignment.Center
    ) {
        if (cell == null) {
            Text("+", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        } else {
            val wilting = (overdue ?: 0L) >= 1L
            val dying = (overdue ?: 0L) >= 8L
            val cover = tree?.coverPhotoPath
            if (cover != null) {
                AsyncImage(
                    model = File(cover),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(if (dying) 0.25f else if (wilting) 0.5f else 1f)
                )
            }
            Column(
                modifier = Modifier.padding(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = tree?.name ?: cell.extraName.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (dying) {
                    Text("Kuruyor", style = MaterialTheme.typography.labelSmall, color = Color(0xFF8D6E63))
                } else if (wilting) {
                    Text("Solgun", style = MaterialTheme.typography.labelSmall, color = Color(0xFFB26A00))
                }
                if (cell.treeId == null) {
                    Text("harici", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlacePicker(
    available: List<Tree>,
    onPlaceTree: (Long) -> Unit,
    onPlaceExtra: (String, String?) -> Unit,
    onDismiss: () -> Unit
) {
    var extraName by remember { mutableStateOf("") }
    var extraSpecies by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bitki yerleştir") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Gerçek bitkiler", style = MaterialTheme.typography.labelLarge)
                if (available.isEmpty()) {
                    Text("Yerleştirilebilecek gerçek bitki yok.", style = MaterialTheme.typography.bodySmall)
                }
                available.forEach { t ->
                    TextButton(onClick = { onPlaceTree(t.id) }) {
                        Text("${t.name} (${Category.label(t.category)})")
                    }
                }
                HorizontalDivider()
                Text("Harici bitki (yalnızca oyunda)", style = MaterialTheme.typography.labelLarge)
                OutlinedTextField(
                    value = extraName,
                    onValueChange = { extraName = it },
                    label = { Text("Ad *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = extraSpecies,
                    onValueChange = { extraSpecies = it },
                    label = { Text("Tür (isteğe bağlı)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ActionButton(
                    text = "Harici bitki ekle",
                    onClick = { onPlaceExtra(extraName.trim(), extraSpecies.trim().ifBlank { null }) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        }
    )
}
