package com.bahce.takip.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bahce.takip.data.CurrentWeather
import com.bahce.takip.data.Weather
import kotlin.math.PI
import kotlin.math.sin

/*
 * Ana sayfadaki hava durumu: başlıktaki küçük rozet ve arka planda hafif hava animasyonu.
 */

/** Başlıkta, ayarlar düğmesinden önce: hava simgesi, sıcaklık ve yer adı. */
@Composable
internal fun WeatherBadge(weather: CurrentWeather, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "${weather.locationName}: ${weather.temperatureText}, ${weather.weather.description}"
        },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(Modifier.size(26.dp)) { drawWeatherIcon(weather.weather, weather.isDay) }
        Spacer(Modifier.width(6.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                weather.temperatureText,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                lineHeight = 18.sp
            )
            Text(
                shortPlace(weather.locationName),
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 84.dp)
            )
        }
    }
}

/** "Urla, İzmir" -> "Urla": başlıkta yer dar. */
internal fun shortPlace(name: String): String = name.substringBefore(',').trim()

/** Küçük hava simgesi: güneş/ay, bulut, damla, kar tanesi, şimşek. Beyaz tonlarda (koyu başlık üstünde). */
internal fun DrawScope.drawWeatherIcon(weather: Weather, isDay: Boolean) {
    val w = size.width
    val h = size.height
    val sunColor = Color(0xFFFFD54F)
    val cloud = Color.White
    fun sunOrMoon(center: Offset, r: Float) {
        if (isDay) {
            for (i in 0 until 8) {
                val a = i * PI.toFloat() / 4f
                val from = Offset(center.x + r * 1.35f * kotlin.math.cos(a), center.y + r * 1.35f * sin(a))
                val to = Offset(center.x + r * 1.8f * kotlin.math.cos(a), center.y + r * 1.8f * sin(a))
                drawLine(sunColor, from, to, r * 0.28f, StrokeCap.Round)
            }
            drawCircle(sunColor, r, center)
        } else {
            drawCircle(Color(0xFFFFF3C4), r, center)
            drawCircle(Color(0xFF1E5E86), r * 0.85f, Offset(center.x + r * 0.5f, center.y - r * 0.3f))
        }
    }
    fun cloudAt(cx: Float, cy: Float, s: Float, color: Color = cloud) {
        drawCircle(color, s * 0.32f, Offset(cx, cy - s * 0.08f))
        drawCircle(color, s * 0.24f, Offset(cx - s * 0.3f, cy + s * 0.06f))
        drawCircle(color, s * 0.26f, Offset(cx + s * 0.3f, cy + s * 0.04f))
        drawRect(color, Offset(cx - s * 0.3f, cy + s * 0.02f), Size(s * 0.6f, s * 0.28f))
    }
    when (weather) {
        Weather.ACIK -> sunOrMoon(Offset(w * 0.5f, h * 0.5f), w * 0.22f)
        Weather.BULUTLU -> {
            sunOrMoon(Offset(w * 0.34f, h * 0.36f), w * 0.15f)
            cloudAt(w * 0.56f, h * 0.56f, w * 0.7f)
        }
        Weather.SISLI -> {
            cloudAt(w * 0.5f, h * 0.38f, w * 0.7f)
            for (i in 0..1) {
                val y = h * (0.78f + i * 0.14f)
                drawLine(cloud.copy(alpha = 0.8f), Offset(w * (0.14f + i * 0.1f), y), Offset(w * (0.86f - i * 0.1f), y), h * 0.07f, StrokeCap.Round)
            }
        }
        Weather.YAGMUR, Weather.FIRTINA -> {
            cloudAt(w * 0.5f, h * 0.34f, w * 0.75f)
            if (weather == Weather.FIRTINA) {
                val bolt = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w * 0.52f, h * 0.58f); lineTo(w * 0.4f, h * 0.8f); lineTo(w * 0.52f, h * 0.78f)
                    lineTo(w * 0.44f, h * 0.98f); lineTo(w * 0.64f, h * 0.72f); lineTo(w * 0.52f, h * 0.74f); close()
                }
                drawPath(bolt, sunColor)
            } else {
                for (i in 0..2) {
                    val x = w * (0.3f + i * 0.2f)
                    drawLine(Color(0xFFB3E5FC), Offset(x, h * 0.66f), Offset(x - w * 0.06f, h * 0.88f), w * 0.07f, StrokeCap.Round)
                }
            }
        }
        Weather.KAR -> {
            cloudAt(w * 0.5f, h * 0.34f, w * 0.75f)
            for (i in 0..2) drawCircle(cloud, w * 0.06f, Offset(w * (0.3f + i * 0.2f), h * (0.78f + (i % 2) * 0.1f)))
        }
    }
}

/**
 * Ana sayfanın arkasında, soluk ikon görselinin üzerinde hafif hava katmanı. İçeriğin
 * okunurluğunu bozmayacak kadar saydamdır. [animate] false ise sabit bir kare çizilir.
 * [dark] koyu temada (açık zemin üstünde koyu, koyu zemin üstünde açık renkler).
 */
@Composable
internal fun WeatherBackdrop(weather: Weather, isDay: Boolean, dark: Boolean, animate: Boolean, modifier: Modifier = Modifier) {
    val progress: State<Float>
    val drift: State<Float>
    if (animate) {
        val t = rememberInfiniteTransition(label = "hava")
        progress = t.animateFloat(
            0f, 1f,
            infiniteRepeatable(tween(if (weather.rainy) 1600 else 12_000, easing = LinearEasing)),
            label = "dusus"
        )
        drift = t.animateFloat(0f, 1f, infiniteRepeatable(tween(40_000, easing = LinearEasing)), label = "suruklenme")
    } else {
        progress = remember { mutableFloatStateOf(0.3f) }
        drift = remember { mutableFloatStateOf(0.3f) }
    }
    Canvas(modifier.fillMaxSize()) {
        drawWeatherBackdrop(weather, isDay, dark, progress.value, drift.value)
    }
}

/** Arka plan hava katmanını çizer; [progress] düşen parçacıklar, [drift] bulut/sis kayması için 0..1. */
internal fun DrawScope.drawWeatherBackdrop(weather: Weather, isDay: Boolean, dark: Boolean, progress: Float, drift: Float) {
    val w = size.width
    val h = size.height
    val ink = if (dark) Color.White else Color(0xFF37474F)
    when (weather) {
        Weather.ACIK -> if (isDay) {
            // Sağ üstte yumuşak güneş ışıltısı, ağır ağır dönen ışınlar
            val c = Offset(w * 0.88f, h * 0.1f)
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFFFFD54F).copy(alpha = if (dark) 0.18f else 0.32f), Color.Transparent),
                    center = c, radius = w * 0.6f
                ),
                radius = w * 0.6f, center = c
            )
            rotate(drift * 360f, c) {
                for (i in 0 until 10) {
                    val a = i * 2f * PI.toFloat() / 10f
                    drawLine(
                        Color(0xFFFFCA28).copy(alpha = if (dark) 0.08f else 0.14f),
                        Offset(c.x + w * 0.12f * kotlin.math.cos(a), c.y + w * 0.12f * sin(a)),
                        Offset(c.x + w * 0.45f * kotlin.math.cos(a), c.y + w * 0.45f * sin(a)),
                        w * 0.03f, StrokeCap.Round
                    )
                }
            }
        } else {
            // Gece: göz kırpan yıldızlar
            for (i in 0 until 40) {
                val x = frac01(i, 37) * w
                val y = frac01(i, 59) * h * 0.85f
                val tw = 0.5f + 0.5f * sin((progress + frac01(i, 13)) * 2f * PI.toFloat())
                drawCircle(ink.copy(alpha = (if (dark) 0.25f else 0.18f) * tw + 0.05f), w * (0.003f + 0.003f * frac01(i, 7)), Offset(x, y))
            }
        }
        Weather.BULUTLU -> drawDriftingClouds(ink, dark, drift)
        Weather.SISLI -> {
            for (i in 0 until 5) {
                val y = h * (0.15f + i * 0.18f)
                val shift = ((drift + i * 0.2f) % 1f) * w * 2f - w
                drawRect(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, ink.copy(alpha = if (dark) 0.07f else 0.09f), Color.Transparent),
                        startX = shift, endX = shift + w * 1.2f
                    ),
                    Offset(0f, y), Size(w, h * 0.08f)
                )
            }
        }
        Weather.YAGMUR, Weather.FIRTINA -> {
            drawDriftingClouds(ink, dark, drift)
            val rain = (if (dark) Color(0xFFB3E5FC) else Color(0xFF4F7FA8)).copy(alpha = if (dark) 0.28f else 0.32f)
            val len = h * 0.025f
            val count = if (weather == Weather.FIRTINA) 70 else 50
            for (i in 0 until count) {
                val x = frac01(i, 37) * w
                val y = ((frac01(i, 53) + progress) % 1f) * (h + len) - len
                drawLine(rain, Offset(x, y), Offset(x - len * 0.25f, y + len), w * 0.004f, StrokeCap.Round)
            }
            // Fırtınada daha yoğun yağmur. Şimşek çakması bilinçli olarak yok (yanıp sönen ışık rahatsız edebilir).
        }
        Weather.KAR -> {
            val snow = if (dark) Color.White.copy(alpha = 0.45f) else Color(0xFF90A4AE).copy(alpha = 0.55f)
            for (i in 0 until 45) {
                val sway = sin((progress * 3f + frac01(i, 29)) * 2f * PI.toFloat()) * w * 0.02f
                val x = frac01(i, 41) * w + sway
                val y = ((frac01(i, 61) + progress) % 1f) * h
                drawCircle(snow, w * (0.006f + 0.006f * frac01(i, 13)), Offset(x, y))
            }
        }
    }
}

private fun DrawScope.drawDriftingClouds(ink: Color, dark: Boolean, drift: Float) {
    val w = size.width
    val h = size.height
    val color = ink.copy(alpha = if (dark) 0.06f else 0.07f)
    for (i in 0 until 3) {
        val r = w * (0.12f + 0.04f * i)
        val x = ((drift + i * 0.37f) % 1f) * (w + r * 4f) - r * 2f
        val y = h * (0.08f + 0.12f * i)
        drawCircle(color, r, Offset(x, y))
        drawCircle(color, r * 0.75f, Offset(x - r * 1.05f, y + r * 0.25f))
        drawCircle(color, r * 0.8f, Offset(x + r * 1.05f, y + r * 0.2f))
    }
}

/** Sabit, sahte-rastgele 0..1 değeri: parçacık konumları her karede aynı kalsın. */
private fun frac01(i: Int, k: Int): Float = Math.floorMod(i * k + 17, 100) / 100f
