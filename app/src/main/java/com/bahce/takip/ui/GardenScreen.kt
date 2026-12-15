package com.bahce.takip.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bahce.takip.data.Category
import com.bahce.takip.data.Garden
import com.bahce.takip.data.GardenCell
import com.bahce.takip.data.PlantHealth
import com.bahce.takip.data.Season
import com.bahce.takip.data.TimeOfDay
import com.bahce.takip.data.Tree
import com.bahce.takip.data.Weather
import com.bahce.takip.data.gardenSummary
import com.bahce.takip.data.plantHealth
import com.bahce.takip.data.seasonOf
import com.bahce.takip.data.CurrentWeather
import com.bahce.takip.data.timeOfDayWith
import com.bahce.takip.data.weatherOf
import java.time.LocalDateTime
import kotlinx.coroutines.delay
import com.bahce.takip.ui.theme.backdropCardColors

/** Bahçe sahnesinin anı: mevsim, günün saati ve (süs amaçlı) hava. */
internal data class GardenMoment(val season: Season, val time: TimeOfDay, val weather: Weather) {
    companion object {
        /**
         * [real] Ayarlardaki konumun gerçek hava durumu: varsa hava ve gündüz/gece ondan alınır,
         * yoksa tarihe dayalı süs amaçlı hava ve saat kullanılır.
         */
        fun of(now: LocalDateTime, real: CurrentWeather? = null) = GardenMoment(
            season = seasonOf(now.toLocalDate()),
            time = timeOfDayWith(now.toLocalTime(), real?.isDay),
            weather = real?.weather ?: weatherOf(now.toLocalDate())
        )
    }
}

/**
 * Bahçe oyunu: 6 x 4 toprak parselinden oluşan, gökyüzü altında çizilmiş bir bahçe.
 * Gerçek bitkiler bakım durumuna göre solar ya da kurur (gecikmiş bakım), harici bitkiler oyuna
 * özeldir ve hiçbir zaman solmaz. Oyundan gerçek bitkilere veri yazılmaz.
 * Sahne telefonun saatine ve tarihine göre değişir: mevsim, sabah/öğle/akşam/gece, yağmur ya da kar.
 */
@Composable
fun GardenScreen(vm: TreeViewModel, onBack: () -> Unit, onOpenTree: (Long) -> Unit) {
    val cells by vm.garden.collectAsState()
    val trees by vm.trees.collectAsState()
    val status by vm.gardenStatus.collectAsState()
    val revived by vm.revived.collectAsState()
    val animate by vm.gardenAnimations.collectAsState()

    // Ekran açıkken saat ilerledikçe sahne güncellenir (dakikada bir kontrol).
    val realWeather by vm.weather.collectAsState()
    LaunchedEffect(Unit) { vm.refreshWeather() }
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            now = LocalDateTime.now()
        }
    }
    val moment = GardenMoment.of(now, realWeather)

    var emptyAt by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var selectedId by remember { mutableStateOf<Long?>(null) }
    var movingId by remember { mutableStateOf<Long?>(null) }

    val placedTreeIds = cells.mapNotNull { it.treeId }.toSet()

    GardenContent(
        cells = cells,
        trees = trees,
        status = status,
        selectedId = selectedId,
        movingId = movingId,
        moment = moment,
        revived = revived,
        onBack = onBack,
        onCancelMove = { movingId = null },
        onCellClick = { x, y, cell ->
            val moving = movingId?.let { id -> cells.firstOrNull { it.id == id } }
            when {
                cell == null && moving != null -> {
                    vm.moveCell(moving, x, y)
                    movingId = null
                }
                cell == null -> {
                    selectedId = null
                    emptyAt = x to y
                }
                cell != null && moving == null ->
                    selectedId = if (selectedId == cell.id) null else cell.id
            }
        },
        onCloseInfo = { selectedId = null },
        onOpenTree = onOpenTree,
        onMove = { cell ->
            movingId = cell.id
            selectedId = null
        },
        onRemove = { cell ->
            vm.removeCell(cell)
            selectedId = null
        },
        animate = animate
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
}

/**
 * Bahçe Oyunu ekranının görünümü. Veriyi parametre olarak alır, ViewModel'e bağlı değildir;
 * böylece ekran görüntüsü testlerinde örnek veriyle çizilebilir.
 *
 * [status]: bitki id -> en yakın bekleyen işe kalan gün (negatif = gecikmiş).
 * [moment]: sahnenin mevsimi, günün saati ve havası. [revived]: bakımı yapılıp yeni canlanan bitkiler.
 * [animate] false ise hiçbir şey hareket etmez (Ayarlar'dan kapatılınca ve testlerde sabit görüntü için).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GardenContent(
    cells: List<GardenCell>,
    trees: List<Tree>,
    status: Map<Long, Long>,
    selectedId: Long?,
    movingId: Long?,
    moment: GardenMoment,
    revived: Set<Long>,
    onBack: () -> Unit,
    onCancelMove: () -> Unit,
    onCellClick: (x: Int, y: Int, cell: GardenCell?) -> Unit,
    onCloseInfo: () -> Unit,
    onOpenTree: (Long) -> Unit,
    onMove: (GardenCell) -> Unit,
    onRemove: (GardenCell) -> Unit,
    animate: Boolean = true
) {
    val treeById = trees.associateBy { it.id }
    val selected = selectedId?.let { id -> cells.firstOrNull { it.id == id } }
    val summary = gardenSummary(cells, status)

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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SummaryRow(
                text = if (summary.plants == 0) {
                    "Bahçeniz boş"
                } else {
                    buildList {
                        add("${summary.plants} bitki")
                        if (summary.wilting > 0) add("${summary.wilting} solgun")
                        if (summary.drying > 0) add("${summary.drying} kuruyor")
                    }.joinToString(" · ")
                }
            )

            GardenScene(
                cells = cells,
                treeById = treeById,
                status = status,
                selectedId = selectedId,
                movingId = movingId,
                moment = moment,
                revived = revived,
                animate = animate,
                onCellClick = onCellClick
            )

            if (movingId != null) {
                Text(
                    "Taşımak için boş bir toprağa dokunun.",
                    style = MaterialTheme.typography.bodyMedium
                )
                ActionButton(
                    text = "Taşımayı iptal et",
                    onClick = onCancelMove,
                    modifier = Modifier.fillMaxWidth()
                )
            } else if (selected != null) {
                PlantInfoCard(
                    cell = selected,
                    tree = selected.treeId?.let { treeById[it] },
                    daysUntilDue = selected.treeId?.let { status[it] },
                    moment = moment,
                    onClose = onCloseInfo,
                    onOpenTree = onOpenTree,
                    onMove = { onMove(selected) },
                    onRemove = { onRemove(selected) }
                )
            } else {
                Text(
                    "Boş toprağa dokunup bitki dikin. Bitkiye dokununca bilgisi açılır. " +
                        "Bakımı geciken gerçek bitkiler solar, bakım yapılınca yeniden canlanır. " +
                        "Bahçe mevsime ve günün saatine göre değişir.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

/** Üstte özet ("6 bitki · 1 solgun") ve sağda durum renklerinin açıklaması. */
@Composable
private fun SummaryRow(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        Legend(PlantHealth.SAGLIKLI, "Sağlıklı")
        Spacer(Modifier.width(10.dp))
        Legend(PlantHealth.SOLGUN, "Solgun")
        Spacer(Modifier.width(10.dp))
        Legend(PlantHealth.KURUYOR, "Kuruyor")
    }
}

@Composable
private fun Legend(health: PlantHealth, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(healthColor(health))
        )
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

/** Gökyüzü şeridi ve altında çimen zemin üzerinde 6 x 4 toprak parseli. */
@Composable
private fun GardenScene(
    cells: List<GardenCell>,
    treeById: Map<Long, Tree>,
    status: Map<Long, Long>,
    selectedId: Long?,
    movingId: Long?,
    moment: GardenMoment,
    revived: Set<Long>,
    animate: Boolean,
    onCellClick: (x: Int, y: Int, cell: GardenCell?) -> Unit
) {
    val night = moment.time == TimeOfDay.GECE
    val winter = moment.season == Season.KIS
    val byPos = cells.associateBy { it.gridX to it.gridY }

    // Sağlıklı bitkiler hafifçe sallanır; ateş böcekleri yanıp söner; yağmur, kar, yaprak ve
    // kelebekler [fall] ile döngüsel olarak ilerler.
    val sway: State<Float>
    val glow: State<Float>
    val fall: State<Float>
    if (animate) {
        val transition = rememberInfiniteTransition(label = "bahce")
        sway = transition.animateFloat(
            initialValue = -3f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "sallanma"
        )
        glow = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse),
            label = "ates-bocegi"
        )
        fall = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                tween(if (moment.weather.rainy) 1400 else 9000, easing = LinearEasing)
            ),
            label = "dusus"
        )
    } else {
        sway = remember { mutableFloatStateOf(0f) }
        glow = remember { mutableFloatStateOf(0.6f) }
        fall = remember { mutableFloatStateOf(0.3f) }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(grassColor(moment.season, night))
    ) {
        Column {
            Box {
                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                ) { drawSky(moment.time, moment.weather) }
                Text(
                    text = listOfNotNull(moment.season.label, moment.time.label, moment.weather.label)
                        .joinToString(" · "),
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .padding(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.25f))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }

            Box {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (y in 0 until Garden.ROWS) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (x in 0 until Garden.COLS) {
                                val cell = byPos[x to y]
                                val index = y * Garden.COLS + x
                                GardenPlot(
                                    cell = cell,
                                    tree = cell?.treeId?.let { treeById[it] },
                                    health = plantHealth(cell?.treeId?.let { status[it] }),
                                    night = night,
                                    season = moment.season,
                                    revived = cell?.treeId?.let { it in revived } == true,
                                    animate = animate,
                                    seed = index,
                                    selected = cell != null && cell.id == selectedId,
                                    moving = cell != null && cell.id == movingId,
                                    target = cell == null && movingId != null,
                                    sway = { if (index % 2 == 0) sway.value else -sway.value },
                                    onClick = { onCellClick(x, y, cell) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
                if (night && moment.weather == Weather.ACIK && !winter) {
                    Canvas(Modifier.matchParentSize()) { drawFireflies(glow.value) }
                }
            }
        }
        // Hava ve mevsim süsleri gökyüzü dahil bütün sahnenin üzerinde çizilir.
        Canvas(Modifier.matchParentSize()) {
            when {
                moment.weather.rainy -> drawRain(fall.value)
                moment.weather == Weather.KAR -> drawSnowfall(fall.value)
                moment.season == Season.SONBAHAR -> drawFallingLeaves(fall.value)
                !night && moment.weather != Weather.SISLI &&
                    (moment.season == Season.ILKBAHAR || moment.season == Season.YAZ) ->
                    drawButterflies(fall.value)
            }
        }
    }
}

/** Tek toprak parseli: boşsa hafif bir "+", doluysa bitki çizimi ve altında kısa adı. */
@Composable
private fun GardenPlot(
    cell: GardenCell?,
    tree: Tree?,
    health: PlantHealth,
    night: Boolean,
    season: Season,
    revived: Boolean,
    animate: Boolean,
    seed: Int,
    selected: Boolean,
    moving: Boolean,
    target: Boolean,
    sway: () -> Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    val highlight = when {
        selected || moving -> Color.White
        target -> Color.White.copy(alpha = 0.7f)
        else -> Color.Transparent
    }
    Box(
        modifier = modifier
            .aspectRatio(0.82f)
            .clip(shape)
            .border(if (selected || moving) 2.5.dp else 1.5.dp, highlight, shape)
            .clickable(onClick = onClick)
    ) {
        Canvas(Modifier.fillMaxSize()) { drawSoil(night, seed, winter = season == Season.KIS) }
        if (cell == null) {
            Text(
                "+",
                color = Color.White.copy(alpha = if (target) 0.9f else 0.45f),
                fontSize = 20.sp,
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            val look = remember(tree?.category, tree?.type, tree?.name, cell.extraName, cell.extraSpecies) {
                if (tree != null) plantLook(tree.category, tree.type, tree.name)
                else plantLook(null, cell.extraSpecies, cell.extraName)
            }
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.8f)
            ) {
                drawPlant(look, health, sway = if (health == PlantHealth.SAGLIKLI) sway() else 0f, season = season)
            }
            if (revived) RevivedSparkle(animate)
            Text(
                text = tree?.name ?: cell.extraName.orEmpty(),
                color = Color.White,
                fontSize = 9.sp,
                lineHeight = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.28f))
                    .padding(horizontal = 2.dp, vertical = 1.dp)
            )
        }
    }
}

/**
 * Bakımı yapılıp canlanan bitkinin üzerinde parıltı: iki kez açılıp söner.
 * Animasyon kapalıysa tek bir sabit parıltı karesi gösterilir.
 */
@Composable
private fun BoxScope.RevivedSparkle(animate: Boolean) {
    val progress = remember { Animatable(if (animate) 0f else 0.35f) }
    var done by remember { mutableStateOf(false) }
    if (animate) {
        LaunchedEffect(Unit) {
            repeat(2) {
                progress.snapTo(0f)
                progress.animateTo(1f, tween(1300, easing = FastOutSlowInEasing))
            }
            done = true
        }
    }
    if (!done) {
        Canvas(Modifier.matchParentSize()) { drawSparkle(progress.value) }
    }
}

/** Seçili bitkinin bilgisi: çizim, ad, durum ve işlemler. */
@Composable
private fun PlantInfoCard(
    cell: GardenCell,
    tree: Tree?,
    daysUntilDue: Long?,
    moment: GardenMoment,
    onClose: () -> Unit,
    onOpenTree: (Long) -> Unit,
    onMove: () -> Unit,
    onRemove: () -> Unit
) {
    val health = plantHealth(daysUntilDue)
    val look = if (tree != null) plantLook(tree.category, tree.type, tree.name)
    else plantLook(null, cell.extraSpecies, cell.extraName)
    val night = moment.time == TimeOfDay.GECE

    Card(shape = RoundedCornerShape(20.dp), colors = backdropCardColors()) {
        Column(Modifier.padding(start = 14.dp, top = 8.dp, end = 4.dp, bottom = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(width = 56.dp, height = 64.dp)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    Canvas(Modifier.fillMaxSize()) { drawSoil(night, 1, winter = moment.season == Season.KIS) }
                    Canvas(Modifier.fillMaxSize()) { drawPlant(look, health, season = moment.season) }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        tree?.name ?: cell.extraName.orEmpty(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val kind = if (tree != null) {
                        listOf(Category.label(tree.category), tree.type).filter { it.isNotBlank() }.joinToString(" · ")
                    } else {
                        listOfNotNull("Harici bitki", cell.extraSpecies).joinToString(" · ")
                    }
                    Text(kind, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = statusText(tree != null, health, daysUntilDue),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (health == PlantHealth.SAGLIKLI) MaterialTheme.colorScheme.primary
                        else healthColor(health)
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Kapat")
                }
            }
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                if (tree != null) {
                    TextButton(onClick = { onOpenTree(tree.id) }) { Text("Bitki sayfası") }
                }
                TextButton(onClick = onMove) { Text("Taşı") }
                TextButton(onClick = onRemove) { Text("Kaldır") }
            }
        }
    }
}

private fun statusText(real: Boolean, health: PlantHealth, daysUntilDue: Long?): String = when {
    !real -> "Bakım gerekmez, hiç solmaz"
    health == PlantHealth.KURUYOR -> "Kuruyor: bakım ${-(daysUntilDue ?: 0L)} gün gecikti"
    health == PlantHealth.SOLGUN -> "Solgun: bakım ${-(daysUntilDue ?: 0L)} gün gecikti"
    daysUntilDue == null -> "Sağlıklı · bekleyen iş yok"
    daysUntilDue == 0L -> "Sağlıklı · bugün bakım günü"
    else -> "Sağlıklı · sıradaki iş $daysUntilDue gün sonra"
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
