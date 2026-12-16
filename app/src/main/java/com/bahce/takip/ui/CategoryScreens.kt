package com.bahce.takip.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items as listItems
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.bahce.takip.data.Category
import com.bahce.takip.data.CategoryStats
import com.bahce.takip.data.PlantHealth
import com.bahce.takip.data.Tree
import com.bahce.takip.data.daysUntil
import com.bahce.takip.data.speciesGroups
import java.io.File

// ------------------------------------------------------------------
// Kategori renkleri ve çizimi
// ------------------------------------------------------------------

/** Kategori kartının renkleri: zemin gradyanı ve başlık rengi (açık/koyu tema). */
internal class CategoryPalette(val background: List<Color>, val accent: Color)

@Composable
internal fun categoryPalette(code: String): CategoryPalette {
    val dark = MaterialTheme.colorScheme.onBackground.luminance() > 0.5f
    return when (code) {
        Category.CICEK -> if (dark) {
            CategoryPalette(listOf(Color(0xFF3A2430), Color(0xFF52304A)), Color(0xFFF8BBD0))
        } else {
            CategoryPalette(listOf(Color(0xFFFFF0F5), Color(0xFFF8CFDF)), Color(0xFFAD1457))
        }
        Category.BOSTAN -> if (dark) {
            CategoryPalette(listOf(Color(0xFF392E1D), Color(0xFF4F3F22)), Color(0xFFFFD180))
        } else {
            CategoryPalette(listOf(Color(0xFFFFF6E5), Color(0xFFF5DDAE)), Color(0xFF9A5B00))
        }
        else -> if (dark) {
            CategoryPalette(listOf(Color(0xFF1D3326), Color(0xFF2A4D35)), Color(0xFFA5D6A7))
        } else {
            CategoryPalette(listOf(Color(0xFFEEF8EC), Color(0xFFC6E6C9)), Color(0xFF2E7D32))
        }
    }
}

/** Bitki yokken çizilecek örnek bitkiler: kartın boş da olsa neyi işaret ettiği belli olsun. */
private fun samplePlants(code: String): List<Pair<String, String>> = when (code) {
    Category.CICEK -> listOf("Lale" to "lale", "Gül" to "gül", "Lavanta" to "lavanta")
    Category.BOSTAN -> listOf("Biber" to "biber", "Domates" to "domates", "Kabak" to "kabak")
    else -> listOf("Limon" to "limon", "Elma" to "elma", "Zeytin" to "zeytin")
}

/**
 * Kategorinin küçük bahçe çizimi: toprak tümseği üzerinde en fazla üç bitki (ortadaki büyük).
 * Bitkiler kategorideki gerçek bitkilerden seçilir, farklı türler öne alınır; bitki yoksa örnekler.
 */
@Composable
internal fun CategoryArt(code: String, trees: List<Tree>, modifier: Modifier = Modifier) {
    val looks = remember(code, trees) {
        val picked = trees.distinctBy { it.type.trim().lowercase() }.take(3).ifEmpty { trees.take(3) }
        if (picked.isEmpty()) {
            samplePlants(code).map { (a, b) -> plantLook(code, a, b) }
        } else {
            picked.map { plantLook(code, it.name, it.type) }
        }
    }
    Canvas(modifier.alpha(if (trees.isEmpty()) 0.55f else 1f)) {
        drawMound()
        // Sıra: sol, sağ, orta (ortadaki önde ve büyük)
        val slots = when (looks.size) {
            1 -> listOf(Triple(0.5f, 0.86f, 0))
            2 -> listOf(Triple(0.33f, 0.72f, 0), Triple(0.67f, 0.8f, 1))
            else -> listOf(Triple(0.24f, 0.64f, 0), Triple(0.76f, 0.68f, 2), Triple(0.5f, 0.86f, 1))
        }
        slots.forEach { (cx, scale, index) ->
            val look = looks.getOrNull(index) ?: return@forEach
            val ph = size.height * scale
            val pw = ph * 0.8f
            val left = size.width * cx - pw / 2
            val top = size.height * 0.95f - ph
            inset(left, top, size.width - left - pw, size.height - top - ph) {
                drawPlant(look, PlantHealth.SAGLIKLI)
            }
        }
    }
}

private fun DrawScope.drawMound() {
    drawOval(
        color = Color(0xFF6D8B3A).copy(alpha = 0.28f),
        topLeft = Offset(size.width * 0.04f, size.height * 0.80f),
        size = Size(size.width * 0.92f, size.height * 0.24f)
    )
}

// ------------------------------------------------------------------
// Ana sayfadaki kategori kartı
// ------------------------------------------------------------------

/** Ağaçlar / Çiçekler / Bostan kartı: ad, sayılar, iş durumu ve küçük bahçe çizimi. */
@Composable
internal fun CategoryTile(
    code: String,
    trees: List<Tree>,
    stats: CategoryStats,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = categoryPalette(code)
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.18f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .background(Brush.linearGradient(palette.background))
                .padding(start = 20.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    Category.label(code),
                    style = TextStyle(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 26.sp,
                        lineHeight = 30.sp
                    ),
                    color = palette.accent
                )
                Text(
                    when {
                        stats.plants == 0 -> "Henüz bitki yok"
                        stats.species == 0 -> "${stats.plants} bitki"
                        else -> "${stats.plants} bitki · ${stats.species} tür"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                )
                val status = when {
                    stats.overdue > 0 -> "${stats.overdue} iş gecikti" to true
                    stats.today > 0 -> "Bugün ${stats.today} iş" to false
                    else -> null
                }
                if (status != null) {
                    StatusPill(status.first, urgent = status.second, modifier = Modifier.padding(top = 2.dp))
                }
            }
            CategoryArt(code, trees, Modifier.width(150.dp).fillMaxHeight().padding(vertical = 10.dp))
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.accent.copy(alpha = 0.7f)
            )
        }
    }
}

/** Küçük durum etiketi: gecikmişse kırmızı, değilse temanın ana rengi. */
@Composable
internal fun StatusPill(text: String, urgent: Boolean, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = if (urgent) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = if (urgent) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
        )
    }
}

// ------------------------------------------------------------------
// Bitki kartı (kategori sayfası ve arama sonuçları)
// ------------------------------------------------------------------

/**
 * Bitki kartı: kapak fotoğrafı ya da (fotoğraf yoksa) bitkinin çizimi, adı ve alt satır.
 * [due] en yakın işin gün farkıdır; gecikmiş ya da bugünse fotoğrafın üstünde etiket çıkar.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TreeCard(
    tree: Tree,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    showType: Boolean = true,
    due: Long? = null
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(20.dp),
        colors = com.bahce.takip.ui.theme.backdropCardColors()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.1f)
                    .background(Brush.verticalGradient(categoryPalette(tree.category).background))
            ) {
                val cover = tree.coverPhotoPath
                if (cover != null) {
                    AsyncImage(
                        model = File(cover),
                        contentDescription = tree.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    val look = remember(tree.category, tree.name, tree.type) {
                        plantLook(tree.category, tree.name, tree.type)
                    }
                    Canvas(Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 10.dp)) {
                        drawPlant(look, PlantHealth.SAGLIKLI)
                    }
                }
                val dueLabel = when {
                    due == null -> null
                    due < 0 -> "${-due} gün gecikti" to true
                    due == 0L -> "Bugün" to false
                    else -> null
                }
                if (dueLabel != null) {
                    StatusPill(
                        dueLabel.first,
                        urgent = dueLabel.second,
                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                    )
                }
            }
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Text(
                    text = tree.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // Alt satır boş olsa da yer kaplar: yan yana kartlar aynı yükseklikte kalır.
                val second = if (showType) {
                    listOfNotNull(tree.type.trim().takeIf { it.isNotEmpty() }, tree.location?.trim()?.takeIf { it.isNotEmpty() })
                        .joinToString(" · ")
                } else {
                    tree.location?.trim().orEmpty()
                }
                Text(
                    text = second,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    minLines = 1,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Her bitki için en yakın işin bugüne gün farkı (gecikmişse eksi). */
internal fun dueByTree(tasks: List<TaskItem>): Map<Long, Long> =
    tasks.mapNotNull { t -> t.record.nextDueDate?.let { t.treeId to daysUntil(it) } }
        .groupBy({ it.first }, { it.second })
        .mapValues { (_, v) -> v.min() }

/** Bitkiye uzun basınca: düzenle / sil seçimi ve silme onayı. */
@Composable
internal fun TreeActionDialogs(
    menuFor: Tree?,
    onDismissMenu: () -> Unit,
    onEdit: (Long) -> Unit,
    onDelete: (Tree) -> Unit
) {
    var toDelete by remember { mutableStateOf<Tree?>(null) }

    menuFor?.let { tree ->
        AlertDialog(
            onDismissRequest = onDismissMenu,
            title = { Text(tree.name) },
            text = {
                Column {
                    TextButton(onClick = {
                        onDismissMenu()
                        onEdit(tree.id)
                    }) { Text("Düzenle") }
                    TextButton(onClick = {
                        onDismissMenu()
                        toDelete = tree
                    }) { Text("Sil", color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissMenu) { Text("Vazgeç") }
            }
        )
    }

    toDelete?.let { tree ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Bitki silinsin mi?") },
            text = { Text("\"${tree.name}\" ve bu bitkiye ait tüm fotoğraflar, notlar ve bakım kayıtları silinecek.") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(tree)
                    toDelete = null
                }) { Text("Sil") }
            },
            dismissButton = {
                TextButton(onClick = { toDelete = null }) { Text("Vazgeç") }
            }
        )
    }
}

// ------------------------------------------------------------------
// Kategori sayfası
// ------------------------------------------------------------------

/** Bir kategorinin bitkileri, türlerine göre kümelenmiş. */
@Composable
fun CategoryScreen(
    vm: TreeViewModel,
    category: String,
    onBack: () -> Unit,
    onOpen: (Long) -> Unit,
    onEdit: (Long) -> Unit,
    onAdd: () -> Unit
) {
    val trees by vm.trees.collectAsState()
    val tasks by vm.tasks.collectAsState()
    var menuFor by remember { mutableStateOf<Tree?>(null) }

    CategoryContent(
        category = category,
        trees = trees.filter { it.category == category },
        tasks = tasks,
        onBack = onBack,
        onOpen = onOpen,
        onLongPress = { menuFor = it },
        onAdd = onAdd
    )

    TreeActionDialogs(
        menuFor = menuFor,
        onDismissMenu = { menuFor = null },
        onEdit = onEdit,
        onDelete = { vm.deleteTree(it) }
    )
}

/**
 * Kategori sayfasının görünümü: her tür için başlık (çizim, ad, sayı) ve altında o türün bitkileri.
 * ViewModel'e bağlı değildir; ekran görüntüsü testlerinde örnek veriyle çizilir.
 */
@Composable
internal fun CategoryContent(
    category: String,
    trees: List<Tree>,
    tasks: List<TaskItem>,
    onBack: () -> Unit,
    onOpen: (Long) -> Unit,
    onLongPress: (Tree) -> Unit,
    onAdd: () -> Unit
) {
    val groups = remember(trees) { speciesGroups(trees) }
    val due = remember(tasks) { dueByTree(tasks) }
    val speciesCount = groups.count { it.specified }

    Scaffold(
        topBar = {
            ScreenHeader(
                title = Category.label(category),
                subtitle = when {
                    trees.isEmpty() -> "Henüz bitki yok"
                    speciesCount == 0 -> "${trees.size} bitki"
                    else -> "${trees.size} bitki · $speciesCount tür"
                },
                onBack = onBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(Icons.Default.Add, contentDescription = "Bitki ekle")
            }
        }
    ) { padding ->
        if (trees.isEmpty()) {
            CategoryEmpty(category, onAdd, Modifier.padding(padding))
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            listItems(groups, key = { it.key }) { group ->
                SpeciesGroupCard(
                    category = category,
                    label = group.label,
                    specified = group.specified,
                    trees = group.trees,
                    due = due,
                    onOpen = onOpen,
                    onLongPress = onLongPress
                )
            }
        }
    }
}

/**
 * Bir türün kartı: üstte türün çizimi, adı ve bitki sayısı; altında o türün bitkileri satır satır
 * (küçük resim, ad, konum, iş etiketi). Aynı türden bitkiler tek kartta bir arada durur.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SpeciesGroupCard(
    category: String,
    label: String,
    specified: Boolean,
    trees: List<Tree>,
    due: Map<Long, Long>,
    onOpen: (Long) -> Unit,
    onLongPress: (Tree) -> Unit
) {
    val palette = categoryPalette(category)
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = com.bahce.takip.ui.theme.backdropCardColors(),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        // Başlık şeridi: kategori renginde
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(palette.background))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val look = remember(category, label) { plantLook(category, if (specified) label else null) }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(Modifier.size(36.dp)) { drawPlant(look, PlantHealth.SAGLIKLI) }
            }
            Spacer(Modifier.width(12.dp))
            Text(
                label,
                style = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
                color = if (specified) palette.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${trees.size} bitki",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
        }
        trees.forEachIndexed { i, tree ->
            if (i > 0) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = 76.dp, end = 14.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(onClick = { onOpen(tree.id) }, onLongClick = { onLongPress(tree) })
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TreeThumb(tree, Modifier.size(50.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(tree.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val loc = tree.location?.trim()?.takeIf { it.isNotEmpty() }
                    Text(
                        loc ?: "Konum girilmedi",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (loc == null) 0.6f else 1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val d = due[tree.id]
                when {
                    d != null && d < 0 -> StatusPill("${-d} gün gecikti", urgent = true)
                    d == 0L -> StatusPill("Bugün", urgent = false)
                }
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Bitkinin küçük resmi: kapak fotoğrafı ya da çizimi. */
@Composable
private fun TreeThumb(tree: Tree, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(categoryPalette(tree.category).background)),
        contentAlignment = Alignment.Center
    ) {
        val cover = tree.coverPhotoPath
        if (cover != null) {
            AsyncImage(
                model = File(cover),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val look = remember(tree.category, tree.name, tree.type) { plantLook(tree.category, tree.name, tree.type) }
            Canvas(Modifier.fillMaxSize().padding(5.dp)) { drawPlant(look, PlantHealth.SAGLIKLI) }
        }
    }
}

@Composable
private fun CategoryEmpty(category: String, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CategoryArt(category, emptyList(), Modifier.size(width = 220.dp, height = 150.dp))
        Spacer(Modifier.height(16.dp))
        Text(
            "Bu grupta henüz bitki yok",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Text(
            "Eklediğiniz bitkiler türlerine göre burada bir araya gelir.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp)
        )
        Button(onClick = onAdd, modifier = Modifier.padding(top = 16.dp)) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Bitki ekle")
        }
    }
}
