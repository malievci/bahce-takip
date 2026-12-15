package com.bahce.takip.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import com.bahce.takip.data.Category
import com.bahce.takip.data.PlantHealth
import com.bahce.takip.data.Season
import com.bahce.takip.data.TimeOfDay
import com.bahce.takip.data.Weather
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/*
 * Bahçe oyununun çizimleri. Hepsi kodla (Canvas) çizilir, resim dosyası yoktur.
 * Koordinatlar çizim alanının genişlik/yüksekliğine oranla verilir, böylece her boyutta aynı görünür.
 */

internal enum class PlantShape { TREE, FLOWER, VEGETABLE }

/**
 * Bir bitkinin çizim özellikleri: biçim, yaprak rengi, varsa meyve/çiçek rengi ve
 * kışın yaprağını dökmeyen (her dem yeşil) olup olmadığı.
 */
internal data class PlantLook(
    val shape: PlantShape,
    val leaf: Color,
    val accent: Color?,
    val evergreen: Boolean = false
)

private val TR = Locale.forLanguageTag("tr-TR")

private val TREE_WORDS = listOf(
    "zeytin", "elma", "armut", "erik", "kiraz", "vişne", "incir", "nar", "ceviz", "badem", "limon",
    "portakal", "mandalina", "şeftali", "kayısı", "dut", "çam", "meşe", "ıhlamur", "ağaç", "olea"
)
private val VEG_WORDS = listOf(
    "domates", "biber", "patlıcan", "salatalık", "kabak", "fasulye", "marul", "soğan", "sarımsak",
    "çilek", "nane", "maydanoz", "fesleğen", "roka", "ıspanak", "bamya", "karpuz", "kavun", "bostan"
)

/** Kışın yaprağını dökmeyen ağaçlar. */
private val EVERGREEN_WORDS = listOf("zeytin", "olea", "çam", "limon", "portakal", "mandalina", "defne", "servi")

/** Rengi belli bitkiler: anahtar kelime -> (yaprak, vurgu). İlk eşleşen kullanılır. */
private val COLORS: List<Pair<String, Pair<Color?, Color?>>> = listOf(
    "zeytin" to (Color(0xFF8DA47E) to Color(0xFF3E4A3D)),
    "olea" to (Color(0xFF8DA47E) to Color(0xFF3E4A3D)),
    "çam" to (Color(0xFF2E6B45) to null),
    "elma" to (null to Color(0xFFE53935)),
    "kiraz" to (null to Color(0xFFB71C1C)),
    "vişne" to (null to Color(0xFFB71C1C)),
    "nar" to (null to Color(0xFFC62828)),
    "limon" to (null to Color(0xFFFDD835)),
    "portakal" to (null to Color(0xFFFB8C00)),
    "mandalina" to (null to Color(0xFFFB8C00)),
    "şeftali" to (null to Color(0xFFFFA726)),
    "kayısı" to (null to Color(0xFFFFB74D)),
    "incir" to (null to Color(0xFF6A1B9A)),
    "erik" to (null to Color(0xFF7B1FA2)),
    "gül" to (null to Color(0xFFE53935)),
    "lavanta" to (Color(0xFF7B9E6B) to Color(0xFF9575CD)),
    "lale" to (null to Color(0xFFEC407A)),
    "papatya" to (null to Color(0xFFFFFFFF)),
    "ortanca" to (null to Color(0xFF7986CB)),
    "menekşe" to (null to Color(0xFF8E24AA)),
    "sardunya" to (null to Color(0xFFE53935)),
    "domates" to (null to Color(0xFFE53935)),
    "biber" to (null to Color(0xFFD32F2F)),
    "patlıcan" to (null to Color(0xFF4A148C)),
    "çilek" to (null to Color(0xFFE53935)),
    "salatalık" to (null to Color(0xFF7CB342)),
    "kabak" to (null to Color(0xFF9CCC65))
)

/** Adı ya da türü bilinmeyen çiçekler için, ada göre hep aynı seçilen renkler. */
private val FLOWER_PALETTE = listOf(
    Color(0xFFEC407A), Color(0xFFFFCA28), Color(0xFFAB47BC), Color(0xFFFF7043), Color(0xFF42A5F5)
)

/**
 * Bitkinin çizim özellikleri. [category] gerçek bitkide bilinir; harici bitkide null'dır ve
 * biçim ad/türdeki kelimelerden tahmin edilir. Renk ad ve türdeki kelimelere göre seçilir.
 */
internal fun plantLook(category: String?, vararg names: String?): PlantLook {
    val text = names.filterNotNull().joinToString(" ").lowercase(TR)
    val shape = when (category) {
        Category.AGAC -> PlantShape.TREE
        Category.CICEK -> PlantShape.FLOWER
        Category.BOSTAN -> PlantShape.VEGETABLE
        else -> when {
            TREE_WORDS.any { it in text } -> PlantShape.TREE
            VEG_WORDS.any { it in text } -> PlantShape.VEGETABLE
            else -> PlantShape.FLOWER
        }
    }
    val known = COLORS.firstOrNull { it.first in text }?.second
    val defaultLeaf = when (shape) {
        PlantShape.TREE -> Color(0xFF4CAF50)
        PlantShape.FLOWER -> Color(0xFF66BB6A)
        PlantShape.VEGETABLE -> Color(0xFF43A047)
    }
    val defaultAccent = when (shape) {
        PlantShape.FLOWER -> FLOWER_PALETTE[Math.floorMod(text.hashCode(), FLOWER_PALETTE.size)]
        else -> null
    }
    return PlantLook(
        shape = shape,
        leaf = known?.first ?: defaultLeaf,
        accent = known?.second ?: defaultAccent,
        evergreen = shape == PlantShape.TREE && EVERGREEN_WORDS.any { it in text }
    )
}

private val TRUNK = Color(0xFF6D4C41)
private val BRANCH = Color(0xFF7B5E57)
private val DRY = Color(0xFF8D6E63)
private val WILT = Color(0xFFC9B458)
private val AUTUMN = Color(0xFFE67E22)
private val BLOSSOM = Color(0xFFF8BBD0)
private val SNOW = Color(0xFFF7FBFF)

/** Mevsime göre yaprak rengi: ilkbaharda taze, sonbaharda turuncu, kışın soluk. */
private fun seasonLeaf(look: PlantLook, season: Season): Color = when (season) {
    Season.ILKBAHAR -> lerp(look.leaf, Color(0xFFB2FF59), 0.15f)
    Season.YAZ -> look.leaf
    Season.SONBAHAR ->
        if (look.shape == PlantShape.TREE && !look.evergreen) lerp(look.leaf, AUTUMN, 0.6f)
        else lerp(look.leaf, Color(0xFFC0A040), 0.25f)
    Season.KIS -> lerp(look.leaf, Color(0xFF6E7F80), 0.35f)
}

/** Mevsime göre meyve/çiçek: ağaçlar ilkbaharda çiçek açar, bostan ilkbaharda henüz meyvesizdir. */
private fun seasonAccent(look: PlantLook, season: Season): Color? = when (look.shape) {
    PlantShape.TREE -> when (season) {
        // Zeytin ve narenciye beyaz, diğer meyve ağaçları pembe çiçek açar
        Season.ILKBAHAR -> if (look.evergreen) Color.White else BLOSSOM
        Season.YAZ, Season.SONBAHAR -> look.accent
        Season.KIS -> if (look.evergreen) look.accent else null
    }
    PlantShape.FLOWER -> when (season) {
        Season.SONBAHAR -> look.accent?.let { lerp(it, DRY, 0.3f) }
        else -> look.accent
    }
    PlantShape.VEGETABLE -> when (season) {
        Season.YAZ, Season.SONBAHAR -> look.accent
        else -> null
    }
}

/**
 * Bitkiyi çizer. Zemin çizgisi alanın altına yakındır; [sway] derece cinsinden hafif sallanmadır
 * (yalnızca sağlıklı bitkiye uygulanır). Solgun bitki eğilir ve sararır, kuruyan bitki kahverengidir.
 * [season] yaprak rengini, meyve/çiçeği ve kışın karı belirler.
 */
internal fun DrawScope.drawPlant(
    look: PlantLook,
    health: PlantHealth,
    sway: Float = 0f,
    season: Season = Season.YAZ
) {
    val w = size.width
    val h = size.height
    val ground = Offset(w * 0.5f, h * 0.9f)
    val winter = season == Season.KIS

    val base = seasonLeaf(look, season)
    val leaf = when (health) {
        PlantHealth.SAGLIKLI -> base
        PlantHealth.SOLGUN -> lerp(base, WILT, 0.55f)
        PlantHealth.KURUYOR -> lerp(base, DRY, 0.85f)
    }
    val seasonal = seasonAccent(look, season)
    val accent = when (health) {
        PlantHealth.SAGLIKLI -> seasonal
        PlantHealth.SOLGUN -> seasonal?.let { lerp(it, WILT, 0.35f) }
        PlantHealth.KURUYOR -> null
    }
    val tilt = when (health) {
        PlantHealth.SAGLIKLI -> sway
        PlantHealth.SOLGUN -> 10f
        PlantHealth.KURUYOR -> 4f
    }

    // Toprakta gölge
    drawOval(
        color = Color.Black.copy(alpha = 0.18f),
        topLeft = Offset(w * 0.22f, h * 0.86f),
        size = Size(w * 0.56f, h * 0.08f)
    )

    rotate(degrees = tilt, pivot = ground) {
        when (look.shape) {
            PlantShape.TREE -> drawTree(
                leaf, accent, health,
                bare = winter && !look.evergreen,
                snow = winter,
                blossom = season == Season.ILKBAHAR
            )
            PlantShape.FLOWER -> drawFlower(leaf, accent, health, bud = winter)
            PlantShape.VEGETABLE -> drawVegetable(leaf, accent, health, dormant = winter)
        }
    }

    // Solgun bitkinin dibine düşmüş yapraklar
    if (health == PlantHealth.SOLGUN) {
        drawOval(leaf, Offset(w * 0.18f, h * 0.84f), Size(w * 0.12f, h * 0.05f))
        drawOval(leaf, Offset(w * 0.70f, h * 0.86f), Size(w * 0.10f, h * 0.045f))
    }
}

private fun DrawScope.drawTree(
    leaf: Color,
    accent: Color?,
    health: PlantHealth,
    bare: Boolean,
    snow: Boolean,
    blossom: Boolean
) {
    val w = size.width
    val h = size.height
    // Gövde
    drawRoundRect(
        color = TRUNK,
        topLeft = Offset(w * 0.45f, h * 0.48f),
        size = Size(w * 0.10f, h * 0.42f),
        cornerRadius = CornerRadius(w * 0.03f)
    )
    if (health == PlantHealth.KURUYOR || bare) {
        // Yapraksız dallar: kuruyan bitkide ya da kışın yaprak döken ağaçta
        val color = if (bare && health != PlantHealth.KURUYOR) BRANCH else TRUNK
        val stroke = w * 0.045f
        val tips = listOf(Offset(w * 0.28f, h * 0.32f), Offset(w * 0.72f, h * 0.28f), Offset(w * 0.5f, h * 0.2f))
        drawLine(color, Offset(w * 0.5f, h * 0.55f), tips[0], stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.5f, h * 0.5f), tips[1], stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.5f, h * 0.5f), tips[2], stroke, StrokeCap.Round)
        if (health == PlantHealth.KURUYOR) {
            drawCircle(leaf, w * 0.05f, Offset(w * 0.3f, h * 0.3f))
            drawCircle(leaf, w * 0.04f, Offset(w * 0.7f, h * 0.27f))
        }
        if (snow) {
            tips.forEach { t ->
                drawOval(SNOW, Offset(t.x - w * 0.06f, t.y - h * 0.035f), Size(w * 0.12f, h * 0.05f))
            }
        }
        return
    }
    val scale = if (health == PlantHealth.SOLGUN) 0.85f else 1f
    val dark = lerp(leaf, Color.Black, 0.18f)
    val light = lerp(leaf, Color.White, 0.25f)
    drawCircle(dark, w * 0.2f * scale, Offset(w * 0.32f, h * 0.44f))
    drawCircle(dark, w * 0.2f * scale, Offset(w * 0.68f, h * 0.44f))
    drawCircle(leaf, w * 0.27f * scale, Offset(w * 0.5f, h * 0.34f))
    drawCircle(light, w * 0.1f * scale, Offset(w * 0.42f, h * 0.26f))
    accent?.let { c ->
        val spots = if (blossom) {
            listOf(0.36f to 0.3f, 0.56f to 0.22f, 0.66f to 0.38f, 0.46f to 0.44f, 0.3f to 0.46f, 0.62f to 0.5f, 0.5f to 0.32f)
        } else {
            listOf(0.36f to 0.40f, 0.6f to 0.28f, 0.66f to 0.48f, 0.46f to 0.5f, 0.28f to 0.5f)
        }
        val count = if (health == PlantHealth.SOLGUN) 2 else spots.size
        val r = w * (if (blossom) 0.035f else 0.045f)
        spots.take(count).forEach { (x, y) -> drawCircle(c, r, Offset(w * x, h * y)) }
    }
    if (snow) {
        // Her dem yeşil ağacın tepesinde kar
        drawOval(SNOW, Offset(w * 0.3f, h * 0.07f), Size(w * 0.4f, h * 0.1f))
        drawOval(SNOW, Offset(w * 0.15f, h * 0.27f), Size(w * 0.22f, h * 0.07f))
        drawOval(SNOW, Offset(w * 0.63f, h * 0.27f), Size(w * 0.22f, h * 0.07f))
    }
}

private fun DrawScope.drawFlower(leaf: Color, accent: Color?, health: PlantHealth, bud: Boolean) {
    val w = size.width
    val h = size.height
    val stemColor = lerp(leaf, Color.Black, 0.15f)
    val droop = health != PlantHealth.SAGLIKLI
    // Sap: sağlıklıda düz, solgun ve kuruyanda başı eğik
    val head = if (droop) Offset(w * 0.68f, h * 0.42f) else Offset(w * 0.5f, h * 0.3f)
    val stem = Path().apply {
        moveTo(w * 0.5f, h * 0.9f)
        quadraticBezierTo(w * 0.5f, h * 0.35f, head.x, head.y)
    }
    drawPath(stem, stemColor, style = Stroke(width = w * 0.045f, cap = StrokeCap.Round))
    // Yapraklar
    rotate(-35f, Offset(w * 0.5f, h * 0.68f)) {
        drawOval(leaf, Offset(w * 0.5f, h * 0.62f), Size(w * 0.24f, h * 0.1f))
    }
    rotate(35f, Offset(w * 0.5f, h * 0.74f)) {
        drawOval(leaf, Offset(w * 0.26f, h * 0.68f), Size(w * 0.24f, h * 0.1f))
    }
    if (health == PlantHealth.KURUYOR) {
        drawCircle(DRY, w * 0.07f, head)
        return
    }
    val petal = accent ?: Color(0xFFEC407A)
    if (bud) {
        // Kışın kapalı tomurcuk ve üstünde kar
        drawOval(lerp(petal, Color.Black, 0.2f), Offset(head.x - w * 0.06f, head.y - h * 0.06f), Size(w * 0.12f, h * 0.12f))
        drawOval(SNOW, Offset(head.x - w * 0.07f, head.y - h * 0.09f), Size(w * 0.14f, h * 0.05f))
        return
    }
    val r = w * (if (droop) 0.075f else 0.09f)
    val d = r * 1.15f
    for (i in 0 until 6) {
        val a = i * PI / 3.0
        drawCircle(petal, r, Offset(head.x + d * cos(a).toFloat(), head.y + d * sin(a).toFloat()))
    }
    drawCircle(Color(0xFFFFD54F), r * 0.85f, head)
}

private fun DrawScope.drawVegetable(leaf: Color, accent: Color?, health: PlantHealth, dormant: Boolean) {
    val w = size.width
    val h = size.height
    // Destek çubuğu
    drawLine(
        Color(0xFFA1887F), Offset(w * 0.5f, h * 0.9f), Offset(w * 0.5f, h * 0.22f),
        w * 0.03f, StrokeCap.Round
    )
    val dark = lerp(leaf, Color.Black, 0.2f)
    if (health == PlantHealth.KURUYOR || dormant) {
        // Kuruyan ya da kışın dinlenen bostan: yere yatık yapraklar
        drawOval(leaf, Offset(w * 0.18f, h * 0.72f), Size(w * 0.64f, h * 0.18f))
        if (dormant) drawOval(SNOW, Offset(w * 0.26f, h * 0.69f), Size(w * 0.48f, h * 0.07f))
        return
    }
    drawOval(dark, Offset(w * 0.16f, h * 0.56f), Size(w * 0.4f, h * 0.3f))
    drawOval(dark, Offset(w * 0.46f, h * 0.52f), Size(w * 0.4f, h * 0.32f))
    drawOval(leaf, Offset(w * 0.26f, h * 0.3f), Size(w * 0.48f, h * 0.42f))
    drawOval(leaf, Offset(w * 0.12f, h * 0.48f), Size(w * 0.34f, h * 0.26f))
    drawOval(leaf, Offset(w * 0.54f, h * 0.44f), Size(w * 0.34f, h * 0.28f))
    accent?.let { c ->
        val fruits = listOf(0.34f to 0.62f, 0.62f to 0.5f, 0.5f to 0.72f)
        val count = if (health == PlantHealth.SOLGUN) 1 else fruits.size
        fruits.take(count).forEach { (x, y) -> drawCircle(c, w * 0.07f, Offset(w * x, h * y)) }
    }
}

/** Çimen rengi: mevsime göre; gece koyulaşır. */
internal fun grassColor(season: Season, night: Boolean): Color {
    val day = when (season) {
        Season.ILKBAHAR -> Color(0xFF8BC34A)
        Season.YAZ -> Color(0xFF7CB342)
        Season.SONBAHAR -> Color(0xFFA59A3A)
        Season.KIS -> Color(0xFFCFD8DC)
    }
    return if (night) lerp(day, Color(0xFF0B1A12), 0.6f) else day
}

/**
 * Bir toprak parseli: koyu kenarlı, üzerinde birkaç taş. [seed] taşların yerini değiştirir.
 * Kışın üzerinde kar öbekleri olur.
 */
internal fun DrawScope.drawSoil(night: Boolean, seed: Int, winter: Boolean = false) {
    val soil = if (night) Color(0xFF3E2F23) else Color(0xFF8D6E4A)
    val dark = if (night) Color(0xFF2C2119) else Color(0xFF6F553A)
    drawRoundRect(soil, cornerRadius = CornerRadius(size.minDimension * 0.18f))
    drawRoundRect(
        dark,
        cornerRadius = CornerRadius(size.minDimension * 0.18f),
        style = Stroke(width = size.minDimension * 0.04f)
    )
    val spots = listOf(0.22f to 0.3f, 0.7f to 0.22f, 0.32f to 0.75f, 0.78f to 0.68f, 0.55f to 0.48f)
    spots.forEachIndexed { i, (x, y) ->
        if ((seed + i) % 2 == 0) {
            drawCircle(dark, size.minDimension * 0.035f, Offset(size.width * x, size.height * y))
        }
    }
    if (winter) {
        val snow = SNOW.copy(alpha = if (night) 0.55f else 0.85f)
        drawOval(snow, Offset(size.width * 0.08f, size.height * 0.1f), Size(size.width * 0.36f, size.height * 0.08f))
        drawOval(snow, Offset(size.width * 0.5f, size.height * 0.82f), Size(size.width * 0.4f, size.height * 0.08f))
    }
}

/** Gökyüzü renkleri: üst ve ufuk. Yağışlı havada griye çalar. */
private fun skyColors(time: TimeOfDay, weather: Weather): List<Color> {
    val clear = when (time) {
        TimeOfDay.SABAH -> listOf(Color(0xFF8EC5FC), Color(0xFFFFD8A8))
        TimeOfDay.OGLE -> listOf(Color(0xFF7CC8F0), Color(0xFFCDEFFD))
        TimeOfDay.AKSAM -> listOf(Color(0xFF5B5F97), Color(0xFFFFA36C))
        TimeOfDay.GECE -> listOf(Color(0xFF0B1A33), Color(0xFF1D3557))
    }
    if (weather == Weather.ACIK) return clear
    val grey = if (time == TimeOfDay.GECE) Color(0xFF263238) else Color(0xFF90A4AE)
    return clear.map { lerp(it, grey, 0.5f) }
}

/**
 * Bahçenin üstündeki gökyüzü: sabah alçak güneş, öğle yüksek güneş, akşam batan güneş,
 * gece ay ve yıldızlar. Yağışlı havada güneş görünmez, bulutlar griye döner.
 */
internal fun DrawScope.drawSky(time: TimeOfDay, weather: Weather) {
    val w = size.width
    val h = size.height
    val colors = skyColors(time, weather)
    drawRect(Brush.verticalGradient(colors))
    val clear = weather == Weather.ACIK
    if (time == TimeOfDay.GECE) {
        if (clear) {
            val stars = listOf(0.08f to 0.25f, 0.2f to 0.6f, 0.33f to 0.2f, 0.47f to 0.5f, 0.6f to 0.15f, 0.72f to 0.62f, 0.93f to 0.4f)
            stars.forEach { (x, y) -> drawCircle(Color.White.copy(alpha = 0.85f), h * 0.025f, Offset(w * x, h * y)) }
        }
        // Hilal: dolu ay üzerine gökyüzü renginde kaydırılmış bir daire
        val moon = Offset(w * 0.84f, h * 0.38f)
        drawCircle(Color(0xFFFFF3C4).copy(alpha = if (clear) 1f else 0.6f), h * 0.2f, moon)
        drawCircle(colors[0], h * 0.18f, Offset(moon.x + h * 0.09f, moon.y - h * 0.05f))
    } else if (clear) {
        val (sun, color) = when (time) {
            TimeOfDay.SABAH -> Offset(w * 0.62f, h * 0.66f) to Color(0xFFFFCC80)
            TimeOfDay.AKSAM -> Offset(w * 0.84f, h * 0.68f) to Color(0xFFFF8A65)
            else -> Offset(w * 0.86f, h * 0.34f) to Color(0xFFFFD54F)
        }
        drawCircle(Color.White.copy(alpha = 0.35f), h * 0.28f, sun)
        drawCircle(color, h * 0.2f, sun)
    }
    val cloud = if (clear) Color.White.copy(alpha = 0.9f) else Color(0xFFCFD8DC).copy(alpha = 0.95f)
    if (!clear) {
        drawCloud(Offset(w * 0.2f, h * 0.36f), h * 0.17f, cloud)
        drawCloud(Offset(w * 0.55f, h * 0.3f), h * 0.2f, cloud)
        drawCloud(Offset(w * 0.86f, h * 0.4f), h * 0.15f, cloud)
    } else if (time != TimeOfDay.GECE) {
        drawCloud(Offset(w * 0.4f, h * 0.42f), h * 0.13f, cloud)
        drawCloud(Offset(w * 0.64f, h * 0.24f), h * 0.1f, cloud)
    }
}

private fun DrawScope.drawCloud(center: Offset, r: Float, color: Color) {
    drawCircle(color, r, center)
    drawCircle(color, r * 0.8f, Offset(center.x - r * 1.1f, center.y + r * 0.25f))
    drawCircle(color, r * 0.9f, Offset(center.x + r * 1.1f, center.y + r * 0.2f))
}

/** Gece bahçenin üzerinde uçuşan ateş böcekleri. [glow] 0..1 arası parlaklık. */
internal fun DrawScope.drawFireflies(glow: Float) {
    val spots = listOf(0.12f to 0.18f, 0.38f to 0.52f, 0.63f to 0.3f, 0.85f to 0.7f, 0.25f to 0.85f, 0.74f to 0.08f)
    spots.forEachIndexed { i, (x, y) ->
        val a = if (i % 2 == 0) glow else 1f - glow
        val p = Offset(size.width * x, size.height * y)
        val r = size.minDimension * 0.012f
        drawCircle(Color(0xFFFFF59D).copy(alpha = 0.12f * a + 0.03f), r * 2.4f, p)
        drawCircle(Color(0xFFFFF59D).copy(alpha = 0.6f * a + 0.4f), r * 0.9f, p)
    }
}

/** Sabit, sahte-rastgele 0..1 değeri: damlanın/tanenin konumu her karede aynı kalsın. */
private fun frac(i: Int, k: Int): Float = Math.floorMod(i * k + 17, 100) / 100f

/** Yağmur damlaları. [progress] 0..1 döngüsel ilerleme (düşme). */
internal fun DrawScope.drawRain(progress: Float) {
    val color = Color(0xCCE3F2FD)
    val len = size.height * 0.035f
    for (i in 0 until 40) {
        val x = frac(i, 37) * size.width
        val y = ((frac(i, 53) + progress) % 1f) * size.height
        drawLine(color, Offset(x, y), Offset(x - len * 0.3f, y + len), size.minDimension * 0.005f, StrokeCap.Round)
    }
}

/** Kar taneleri: yavaş düşer, hafifçe yana salınır. */
internal fun DrawScope.drawSnowfall(progress: Float) {
    for (i in 0 until 36) {
        val drift = sin((progress * 2f + frac(i, 29)) * 2f * PI.toFloat()) * size.width * 0.015f
        val x = frac(i, 41) * size.width + drift
        val y = ((frac(i, 61) + progress * 0.5f) % 1f) * size.height
        drawCircle(SNOW.copy(alpha = 0.9f), size.minDimension * (0.006f + 0.004f * frac(i, 13)), Offset(x, y))
    }
}

/** Sonbaharda süzülerek düşen yapraklar. */
internal fun DrawScope.drawFallingLeaves(progress: Float) {
    val colors = listOf(Color(0xFFE67E22), Color(0xFFC0392B), Color(0xFFD4A017))
    for (i in 0 until 9) {
        val drift = sin((progress * 3f + frac(i, 23)) * 2f * PI.toFloat()) * size.width * 0.03f
        val x = frac(i, 47) * size.width + drift
        val y = ((frac(i, 71) + progress * 0.6f) % 1f) * size.height
        val s = size.minDimension * 0.018f
        rotate(degrees = (progress * 360f + i * 40f) % 360f, pivot = Offset(x, y)) {
            drawOval(colors[i % colors.size], Offset(x - s, y - s * 0.5f), Size(s * 2f, s))
        }
    }
}

/** İlkbahar ve yaz gündüzlerinde bahçede uçan iki kelebek. */
internal fun DrawScope.drawButterflies(progress: Float) {
    val colors = listOf(Color(0xFFFFB74D), Color(0xFF4FC3F7))
    for (k in 0..1) {
        val t = (progress + k * 0.5f) % 1f
        val x = size.width * (0.12f + 0.76f * t)
        val y = size.height * (0.35f + 0.1f * k + 0.08f * sin((t * 4f + k) * 2f * PI.toFloat()))
        val flap = 0.45f + 0.55f * abs(sin(progress * 60f + k))
        val s = size.minDimension * 0.022f
        val c = colors[k]
        drawOval(c, Offset(x - s * 2f * flap, y - s), Size(s * 2f * flap, s * 1.6f))
        drawOval(c, Offset(x, y - s), Size(s * 2f * flap, s * 1.6f))
        drawLine(Color(0xFF3E2723), Offset(x, y - s), Offset(x, y + s * 0.6f), s * 0.35f, StrokeCap.Round)
    }
}

/**
 * Bakımı yapılıp canlanan bitkinin parıltısı. [progress] 0'dan 1'e: halka genişler,
 * yıldızcıklar dışa açılıp söner.
 */
internal fun DrawScope.drawSparkle(progress: Float) {
    val c = Offset(size.width * 0.5f, size.height * 0.45f)
    val fade = 1f - progress
    val gold = Color(0xFFFFF176)
    drawCircle(
        gold.copy(alpha = 0.5f * fade),
        radius = size.minDimension * (0.15f + 0.3f * progress),
        center = c,
        style = Stroke(width = size.minDimension * 0.03f)
    )
    for (i in 0 until 6) {
        val a = (i * 60f + progress * 50f) * PI.toFloat() / 180f
        val d = size.minDimension * (0.15f + 0.28f * progress)
        val p = Offset(c.x + d * cos(a), c.y + d * sin(a))
        val r = size.minDimension * 0.05f * (0.4f + fade * 0.6f)
        drawLine(gold.copy(alpha = fade), Offset(p.x - r, p.y), Offset(p.x + r, p.y), r * 0.35f, StrokeCap.Round)
        drawLine(gold.copy(alpha = fade), Offset(p.x, p.y - r), Offset(p.x, p.y + r), r * 0.35f, StrokeCap.Round)
    }
}

/** Durum açıklamasındaki renkler: sağlıklı, solgun, kuruyor. */
internal fun healthColor(health: PlantHealth): Color = when (health) {
    PlantHealth.SAGLIKLI -> Color(0xFF43A047)
    PlantHealth.SOLGUN -> Color(0xFFE0A800)
    PlantHealth.KURUYOR -> Color(0xFFA1887F)
}
