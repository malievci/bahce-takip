package com.bahce.takip.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.graphics.luminance
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.bahce.takip.data.CurrentWeather
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.bahce.takip.R
import com.bahce.takip.ui.theme.BrandGradient
import com.bahce.takip.ui.theme.backdropCardColors
import com.bahce.takip.data.Category
import com.bahce.takip.data.daysUntil
import com.bahce.takip.data.Tree
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    vm: TreeViewModel,
    onAdd: () -> Unit,
    onOpen: (Long) -> Unit,
    onEdit: (Long) -> Unit,
    onSettings: () -> Unit,
    onGarden: () -> Unit,
    onTracker: () -> Unit
) {
    val trees by vm.trees.collectAsState()
    val tasks by vm.tasks.collectAsState()
    val garden by vm.garden.collectAsState()
    val weather by vm.weather.collectAsState()
    val animate by vm.gardenAnimations.collectAsState()
    var menuFor by remember { mutableStateOf<Tree?>(null) }
    var toDelete by remember { mutableStateOf<Tree?>(null) }

    // Ana sayfaya her dönüşte hava durumu gerekiyorsa yenilenir (en fazla saatte bir istek).
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refreshWeather() }

    HomeContent(
        trees = trees,
        tasks = tasks,
        gardenCount = garden.size,
        weather = weather,
        animate = animate,
        onAdd = onAdd,
        onOpen = onOpen,
        onLongPress = { menuFor = it },
        onSettings = onSettings,
        onGarden = onGarden,
        onTracker = onTracker
    )

    menuFor?.let { tree ->
        AlertDialog(
            onDismissRequest = { menuFor = null },
            title = { Text(tree.name) },
            text = {
                Column {
                    TextButton(onClick = {
                        menuFor = null
                        onEdit(tree.id)
                    }) { Text("Düzenle") }
                    TextButton(onClick = {
                        menuFor = null
                        toDelete = tree
                    }) { Text("Sil") }
                }
            },
            confirmButton = {
                TextButton(onClick = { menuFor = null }) { Text("Vazgeç") }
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
                    vm.deleteTree(tree)
                    toDelete = null
                }) { Text("Sil") }
            },
            dismissButton = {
                TextButton(onClick = { toDelete = null }) { Text("Vazgeç") }
            }
        )
    }
}

/**
 * Ana sayfanın görünümü. Veriyi parametre olarak alır, ViewModel'e bağlı değildir;
 * böylece ekran görüntüsü testlerinde örnek veriyle çizilebilir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeContent(
    trees: List<Tree>,
    tasks: List<TaskItem>,
    gardenCount: Int,
    onAdd: () -> Unit,
    onOpen: (Long) -> Unit,
    onLongPress: (Tree) -> Unit,
    onSettings: () -> Unit,
    onGarden: () -> Unit,
    onTracker: () -> Unit,
    weather: CurrentWeather? = null,
    animate: Boolean = true,
    initialQuery: String = ""
) {
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    val searching = query.isNotBlank()
    // Az bitki varken arama kutusu yer kaplamasın; arama sürerken her durumda görünür.
    val showSearch = trees.size >= SEARCH_MIN_TREES || searching
    val filtered = remember(trees, query) { trees.filter { matchesQuery(it.name, query) } }

    // Konum girildiyse arkada hafif hava animasyonu; içerik bunun üzerinde çizilir.
    if (weather != null) {
        WeatherBackdrop(
            weather = weather.weather,
            isDay = weather.isDay,
            dark = MaterialTheme.colorScheme.onBackground.luminance() > 0.5f,
            animate = animate
        )
    }

    Scaffold(
        topBar = { HomeHeader(weather = weather, onSettings = onSettings) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(Icons.Default.Add, contentDescription = "Yeni bitki")
            }
        }
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!searching) {
                item(key = "shortcuts", span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val summary = taskSummary(tasks)
                        ShortcutCard(
                            icon = Icons.Default.DateRange,
                            title = "Takip",
                            subtitle = summary.text,
                            subtitleColor = if (summary.urgent) MaterialTheme.colorScheme.error else null,
                            onClick = onTracker,
                            modifier = Modifier.weight(1f)
                        )
                        ShortcutCard(
                            icon = Icons.Default.Star,
                            title = "Bahçe Oyunu",
                            subtitle = if (gardenCount == 0) "Bahçeni yerleştir" else "$gardenCount bitki yerleşik",
                            onClick = onGarden,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (showSearch) {
                item(key = "search", span = { GridItemSpan(maxLineSpan) }) {
                    SearchField(query = query, onQueryChange = { query = it })
                }
            }

            if (searching && filtered.isEmpty()) {
                item(key = "noresult", span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        "\"${query.trim()}\" ile eşleşen bitki yok.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }

            if (trees.isEmpty()) {
                item(key = "welcome", span = { GridItemSpan(maxLineSpan) }) {
                    WelcomeCard(onAdd = onAdd)
                }
            }

            for (category in Category.all) {
                if (trees.isEmpty()) break
                val list = filtered.filter { it.category == category }
                if (searching && list.isEmpty()) continue
                item(key = "h_$category", span = { GridItemSpan(maxLineSpan) }) {
                    CategoryHeader(Category.label(category), list.size)
                }
                if (list.isEmpty() && !searching) {
                    item(key = "e_$category", span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            "Bu grupta henüz bitki yok.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                }
                items(list, key = { it.id }) { tree ->
                    TreeCard(
                        tree = tree,
                        onClick = { onOpen(tree.id) },
                        onLongClick = { onLongPress(tree) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryHeader(title: String, count: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(8.dp))
        Text("($count)", style = MaterialTheme.typography.bodyMedium)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TreeCard(
    tree: Tree,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        colors = backdropCardColors()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(
                        if (tree.coverPhotoPath != null) MaterialTheme.colorScheme.surfaceVariant
                        else MaterialTheme.colorScheme.secondaryContainer
                    ),
                contentAlignment = Alignment.Center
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
                    Text(
                        text = tree.name.trim().take(1).uppercase(Locale.forLanguageTag("tr-TR")),
                        style = TextStyle(fontFamily = FontFamily.Serif, fontSize = 56.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.55f)
                    )
                }
            }
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = tree.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // Tür ve konum boş olsa da satırları yer kaplar: yan yana kartlar aynı yükseklikte kalır.
                Text(
                    text = tree.type,
                    style = MaterialTheme.typography.bodySmall,
                    minLines = 1,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tree.location?.trim().orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    minLines = 1,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Üst başlık: uygulama ikonunun küçük hali, "Bahçe Takip" yazı logosu ve ayarlar düğmesi. */
@Composable
private fun HomeHeader(weather: CurrentWeather?, onSettings: () -> Unit) {
    Surface(
        modifier = Modifier
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 6.dp,
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF1565C0), Color(0xFF1E8E9E), Color(0xFF2E7D32))
                    )
                )
                .padding(start = 10.dp, top = 8.dp, end = 4.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LogoMark(Modifier.size(44.dp))
            Spacer(Modifier.width(12.dp))
            BrandWordmark(modifier = Modifier.weight(1f))
            if (weather != null) {
                WeatherBadge(weather, Modifier.padding(start = 8.dp))
            }
            IconButton(onClick = onSettings) {
                Icon(Icons.Default.Settings, contentDescription = "Ayarlar", tint = Color.White)
            }
        }
    }
}

@Composable
private fun LogoMark(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(BrandGradient)
            )
            .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
    ) {
        Image(
            painter = painterResource(R.drawable.ic_splash_art),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/** İlk kurulumda, hiç bitki yokken: kısa açıklama ve "Bitki ekle" düğmesi. */
@Composable
private fun WelcomeCard(onAdd: () -> Unit) {
    Card(shape = RoundedCornerShape(20.dp), colors = backdropCardColors()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Bahçeniz henüz boş",
                style = TextStyle(fontFamily = FontFamily.Serif, fontSize = 22.sp),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "Ağaçlarınızı, çiçeklerinizi ve bostanınızı ekleyin. Fotoğraflarını, bakım kayıtlarını " +
                    "ve notlarını tek yerde tutun; zamanı gelen işler için hatırlatma alın.",
                style = MaterialTheme.typography.bodyMedium
            )
            Button(onClick = onAdd, modifier = Modifier.padding(top = 4.dp)) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("İlk bitkiyi ekle")
            }
        }
    }
}

/** Ana sayfadaki kısayol: simge, başlık ve tek satırlık durum özeti. */
@Composable
private fun ShortcutCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitleColor: Color? = null
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = backdropCardColors()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subtitleColor ?: MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Dolgulu, yuvarlak arama kutusu: temizle düğmesi var, klavyedeki "Ara" klavyeyi kapatır. */
@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    val focusManager = LocalFocusManager.current
    val container = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.92f)
    TextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text("Bitki ara") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Default.Clear, contentDescription = "Aramayı temizle")
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(28.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = container,
            unfocusedContainerColor = container,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
    )
}

private class TaskSummary(val text: String, val urgent: Boolean)

/** Takip kartının alt satırı: önce gecikenler, sonra bugün ve bu hafta, yoksa sıradaki iş. */
private fun taskSummary(tasks: List<TaskItem>): TaskSummary {
    val days = tasks.mapNotNull { it.record.nextDueDate?.let { d -> daysUntil(d) } }
    val overdue = days.count { it < 0 }
    val today = days.count { it == 0L }
    val week = days.count { it in 1..7 }
    return when {
        overdue > 0 -> TaskSummary("$overdue iş gecikti", urgent = true)
        today > 0 -> TaskSummary("Bugün $today iş", urgent = false)
        week > 0 -> TaskSummary("Bu hafta $week iş", urgent = false)
        days.isEmpty() -> TaskSummary("Bekleyen iş yok", urgent = false)
        else -> TaskSummary("Sıradaki: ${days.min()} gün sonra", urgent = false)
    }
}

private const val SEARCH_MIN_TREES = 6

/** Bitki adına göre arama. Türkçe büyük/küçük harf farkı gözetilmez. */
private fun matchesQuery(name: String, query: String): Boolean {
    val q = query.trim().lowercase(Locale.forLanguageTag("tr-TR"))
    return q.isEmpty() || name.lowercase(Locale.forLanguageTag("tr-TR")).contains(q)
}
