package com.bahce.takip.ui

import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.bahce.takip.BuildConfig
import com.bahce.takip.R
import com.bahce.takip.data.Category
import com.bahce.takip.data.Tree
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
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
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(trees, query) { trees.filter { matchesQuery(it.name, query) } }
    var menuFor by remember { mutableStateOf<Tree?>(null) }
    var toDelete by remember { mutableStateOf<Tree?>(null) }

    Scaffold(
        topBar = { HomeHeader(onSettings = onSettings) },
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
            item(key = "search", span = { GridItemSpan(maxLineSpan) }) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Bitki adına göre ara") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Ara") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                )
            }

            if (query.isNotBlank() && filtered.isEmpty()) {
                item(key = "noresult", span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        "\"${query.trim()}\" ile eşleşen bitki yok.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
            }

            item(key = "tracker", span = { GridItemSpan(maxLineSpan) }) {
                ActionButton(
                    text = "Takip listesi",
                    onClick = onTracker,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                )
            }

            item(key = "garden", span = { GridItemSpan(maxLineSpan) }) {
                ActionButton(
                    text = "Bahçe Oyunu",
                    onClick = onGarden,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                )
            }

            for (category in Category.all) {
                val list = filtered.filter { it.category == category }
                if (query.isNotBlank() && list.isEmpty()) continue
                item(key = "h_$category", span = { GridItemSpan(maxLineSpan) }) {
                    CategoryHeader(Category.label(category), list.size)
                }
                if (list.isEmpty() && query.isBlank()) {
                    item(key = "e_$category", span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            "Henüz eklenmedi. + ile ekleyebilirsiniz.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                }
                items(list, key = { it.id }) { tree ->
                    TreeCard(
                        tree = tree,
                        onClick = { onOpen(tree.id) },
                        onLongClick = { menuFor = tree }
                    )
                }
            }
        }
    }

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
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.9f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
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
                    Text("Fotoğraf yok", style = MaterialTheme.typography.bodySmall)
                }
            }
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = tree.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (tree.type.isNotBlank()) {
                    Text(
                        text = tree.type,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                tree.location?.takeIf { it.isNotBlank() }?.let { loc ->
                    Text(
                        text = loc,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/** Üst başlık: uygulama ikonunun küçük hali, "Bahçe Takip" ve ayarlar düğmesi. */
@Composable
private fun HomeHeader(onSettings: () -> Unit) {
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
                        listOf(Color(0xFF1976D2), Color(0xFF229AA8), Color(0xFF43A047))
                    )
                )
                .padding(start = 12.dp, top = 8.dp, end = 4.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LogoMark(Modifier.size(40.dp))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Bahçe Takip",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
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
                Brush.verticalGradient(
                    listOf(Color(0xFF1976D2), Color(0xFF26A69A), Color(0xFF43A047))
                )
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

/** Bitki adına göre arama. Türkçe büyük/küçük harf farkı gözetilmez. */
private fun matchesQuery(name: String, query: String): Boolean {
    val q = query.trim().lowercase(Locale.forLanguageTag("tr-TR"))
    return q.isEmpty() || name.lowercase(Locale.forLanguageTag("tr-TR")).contains(q)
}
