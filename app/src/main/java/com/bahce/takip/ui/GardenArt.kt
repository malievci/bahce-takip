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
import java.util.Locale

/*
 * Bahçe oyununun çizimleri. Hepsi kodla (Canvas) çizilir, resim dosyası yoktur.
 * Koordinatlar çizim alanının genişlik/yüksekliğine oranla verilir, böylece her boyutta aynı görünür.
 */

internal enum class PlantShape { TREE, FLOWER, VEGETABLE }

/** Bir bitkinin çizim özellikleri: biçim, yaprak rengi ve varsa meyve/çiçek rengi. */
internal data class PlantLook(val shape: PlantShape, val leaf: Color, val accent: Color?)

private val TR = Locale.forLanguageTag("tr-TR")

private val TREE_WORDS = listOf(
    "zeytin", "elma", "armut", "erik", "kiraz", "vişne", "incir", "nar", "ceviz", "badem", "limon",
    "portakal", "mandalina", "şeftali", "kayısı", "dut", "çam", "meşe", "ıhlamur", "ağaç", "olea"
)
private val VEG_WORDS = listOf(
    "domates", "biber", "patlıcan", "salatalık", "kabak", "fasulye", "marul", "soğan", "sarımsak",
    "çilek", "nane", "maydanoz", "fesleğen", "roka", "ıspanak", "bamya", "karpuz", "kavun", "bostan"
)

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
        accent = known?.second ?: defaultAccent
    )
}

private val TRUNK = Color(0xFF6D4C41)
private val DRY = Color(0xFF8D6E63)
private val WILT = Color(0xFFC9B458)

/**
 * Bitkiyi çizer. Zemin çizgisi alanın altına yakındır; [sway] derece cinsinden hafif sallanmadır
 * (yalnızca sağlıklı bitkiye uygulanır). Solgun bitki eğilir ve sararır, kuruyan bitki kahverengidir.
 */
internal fun DrawScope.drawPlant(look: PlantLook, health: PlantHealth, sway: Float = 0f) {
    val w = size.width
    val h = size.height
    val ground = Offset(w * 0.5f, h * 0.9f)

    val leaf = when (health) {
        PlantHealth.SAGLIKLI -> look.leaf
        PlantHealth.SOLGUN -> lerp(look.leaf, WILT, 0.55f)
        PlantHealth.KURUYOR -> lerp(look.leaf, DRY, 0.85f)
    }
    val accent = when (health) {
        PlantHealth.SAGLIKLI -> look.accent
        PlantHealth.SOLGUN -> look.accent?.let { lerp(it, WILT, 0.35f) }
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
            PlantShape.TREE -> drawTree(leaf, accent, health)
            PlantShape.FLOWER -> drawFlower(leaf, accent, health)
            PlantShape.VEGETABLE -> drawVegetable(leaf, accent, health)
        }
    }

    // Solgun bitkinin dibine düşmüş yapraklar
    if (health == PlantHealth.SOLGUN) {
        drawOval(leaf, Offset(w * 0.18f, h * 0.84f), Size(w * 0.12f, h * 0.05f))
        drawOval(leaf, Offset(w * 0.70f, h * 0.86f), Size(w * 0.10f, h * 0.045f))
    }
}

private fun DrawScope.drawTree(leaf: Color, accent: Color?, health: PlantHealth) {
    val w = size.width
    val h = size.height
    // Gövde
    drawRoundRect(
        color = TRUNK,
        topLeft = Offset(w * 0.45f, h * 0.48f),
        size = Size(w * 0.10f, h * 0.42f),
        cornerRadius = CornerRadius(w * 0.03f)
    )
    if (health == PlantHealth.KURUYOR) {
        // Yapraksız dallar
        val stroke = w * 0.045f
        drawLine(TRUNK, Offset(w * 0.5f, h * 0.55f), Offset(w * 0.28f, h * 0.32f), stroke, StrokeCap.Round)
        drawLine(TRUNK, Offset(w * 0.5f, h * 0.5f), Offset(w * 0.72f, h * 0.28f), stroke, StrokeCap.Round)
        drawLine(TRUNK, Offset(w * 0.5f, h * 0.5f), Offset(w * 0.5f, h * 0.2f), stroke, StrokeCap.Round)
        drawCircle(leaf, w * 0.05f, Offset(w * 0.3f, h * 0.3f))
        drawCircle(leaf, w * 0.04f, Offset(w * 0.7f, h * 0.27f))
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
        val fruits = listOf(0.36f to 0.40f, 0.6f to 0.28f, 0.66f to 0.48f, 0.46f to 0.5f, 0.28f to 0.5f)
        val count = if (health == PlantHealth.SOLGUN) 2 else fruits.size
        fruits.take(count).forEach { (x, y) -> drawCircle(c, w * 0.045f, Offset(w * x, h * y)) }
    }
}

private fun DrawScope.drawFlower(leaf: Color, accent: Color?, health: PlantHealth) {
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
    val r = w * (if (droop) 0.075f else 0.09f)
    val d = r * 1.15f
    for (i in 0 until 6) {
        val a = Math.toRadians(i * 60.0)
        drawCircle(petal, r, Offset(head.x + d * Math.cos(a).toFloat(), head.y + d * Math.sin(a).toFloat()))
    }
    drawCircle(Color(0xFFFFD54F), r * 0.85f, head)
}

private fun DrawScope.drawVegetable(leaf: Color, accent: Color?, health: PlantHealth) {
    val w = size.width
    val h = size.height
    // Destek çubuğu
    drawLine(
        Color(0xFFA1887F), Offset(w * 0.5f, h * 0.9f), Offset(w * 0.5f, h * 0.22f),
        w * 0.03f, StrokeCap.Round
    )
    val flat = health == PlantHealth.KURUYOR
    val dark = lerp(leaf, Color.Black, 0.2f)
    if (flat) {
        drawOval(leaf, Offset(w * 0.18f, h * 0.72f), Size(w * 0.64f, h * 0.18f))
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

/** Bir toprak parseli: koyu kenarlı, üzerinde birkaç taş. [seed] taşların yerini değiştirir. */
internal fun DrawScope.drawSoil(night: Boolean, seed: Int) {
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
}

/** Bahçenin üstündeki gökyüzü: gündüz güneş ve bulutlar, gece ay ve yıldızlar. */
internal fun DrawScope.drawSky(night: Boolean) {
    val w = size.width
    val h = size.height
    val colors = if (night) {
        listOf(Color(0xFF0B1A33), Color(0xFF1D3557))
    } else {
        listOf(Color(0xFF7CC8F0), Color(0xFFCDEFFD))
    }
    drawRect(Brush.verticalGradient(colors))
    if (night) {
        val stars = listOf(0.08f to 0.25f, 0.2f to 0.6f, 0.33f to 0.2f, 0.47f to 0.5f, 0.6f to 0.15f, 0.72f to 0.62f, 0.93f to 0.4f)
        stars.forEach { (x, y) -> drawCircle(Color.White.copy(alpha = 0.85f), h * 0.025f, Offset(w * x, h * y)) }
        // Hilal: dolu ay üzerine gökyüzü renginde kaydırılmış bir daire
        val moon = Offset(w * 0.84f, h * 0.38f)
        drawCircle(Color(0xFFFFF3C4), h * 0.2f, moon)
        drawCircle(colors[0], h * 0.18f, Offset(moon.x + h * 0.09f, moon.y - h * 0.05f))
    } else {
        val sun = Offset(w * 0.86f, h * 0.36f)
        drawCircle(Color.White.copy(alpha = 0.35f), h * 0.28f, sun)
        drawCircle(Color(0xFFFFD54F), h * 0.2f, sun)
        drawCloud(Offset(w * 0.18f, h * 0.42f), h * 0.13f)
        drawCloud(Offset(w * 0.5f, h * 0.26f), h * 0.1f)
    }
}

private fun DrawScope.drawCloud(center: Offset, r: Float) {
    val c = Color.White.copy(alpha = 0.9f)
    drawCircle(c, r, center)
    drawCircle(c, r * 0.8f, Offset(center.x - r * 1.1f, center.y + r * 0.25f))
    drawCircle(c, r * 0.9f, Offset(center.x + r * 1.1f, center.y + r * 0.2f))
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

/** Durum açıklamasındaki renkler: sağlıklı, solgun, kuruyor. */
internal fun healthColor(health: PlantHealth): Color = when (health) {
    PlantHealth.SAGLIKLI -> Color(0xFF43A047)
    PlantHealth.SOLGUN -> Color(0xFFE0A800)
    PlantHealth.KURUYOR -> Color(0xFFA1887F)
}
