package com.bahce.takip.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/**
 * Uygulama teması. Renkler ikonun turkuaz tonundan (#26A69A) türetilmiştir; ikincil renk
 * dolgulu düğmelerin (ActionButton) tonudur, üçüncül renk ikonun mavisidir.
 *
 * Zemin (background) şeffaftır: Scaffold'lar boyanmaz, arkadaki soluk ikon görseli
 * (IconArtBackground) her ekranda görünür. Yüzey (surface) hafif şeffaftır: üst çubuk ve
 * ayar satırları görselin üzerinde okunur kalır ama görseli tamamen örtmez.
 */
private val LightColors = lightColorScheme(
    primary = Color(0xFF006A60),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF9EF2E4),
    onPrimaryContainer = Color(0xFF00201C),
    secondary = Color(0xFF3E6660),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFBBDCD5),
    onSecondaryContainer = Color(0xFF10303A),
    tertiary = Color(0xFF1E5FA8),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD5E3FF),
    onTertiaryContainer = Color(0xFF001C3B),
    background = Color.Transparent,
    onBackground = Color(0xFF161D1C),
    surface = Color(0xE6F4FBF9),
    onSurface = Color(0xFF161D1C),
    surfaceVariant = Color(0xFFDAE5E1),
    onSurfaceVariant = Color(0xFF3F4947),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7FAF8),
    surfaceContainer = Color(0xFFEDF3F1),
    surfaceContainerHigh = Color(0xFFE7EEEC),
    surfaceContainerHighest = Color(0xFFE1E8E6),
    outline = Color(0xFF6F7977),
    outlineVariant = Color(0xFFBEC9C6)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF6FD9C8),
    onPrimary = Color(0xFF003731),
    primaryContainer = Color(0xFF005048),
    onPrimaryContainer = Color(0xFF9EF2E4),
    secondary = Color(0xFFB1CCC6),
    onSecondary = Color(0xFF1C3531),
    secondaryContainer = Color(0xFF2F4B46),
    onSecondaryContainer = Color(0xFFCCE8E2),
    tertiary = Color(0xFFA7C8FF),
    onTertiary = Color(0xFF003060),
    tertiaryContainer = Color(0xFF004787),
    onTertiaryContainer = Color(0xFFD5E3FF),
    background = Color.Transparent,
    onBackground = Color(0xFFDDE4E1),
    surface = Color(0xE60E1513),
    onSurface = Color(0xFFDDE4E1),
    surfaceVariant = Color(0xFF3F4947),
    onSurfaceVariant = Color(0xFFBEC9C6),
    surfaceContainerLowest = Color(0xFF090F0E),
    surfaceContainerLow = Color(0xFF161D1C),
    surfaceContainer = Color(0xFF1A2120),
    surfaceContainerHigh = Color(0xFF252B2A),
    surfaceContainerHighest = Color(0xFF303635),
    outline = Color(0xFF899390),
    outlineVariant = Color(0xFF3F4947)
)

/** İkon gradyanı: mavi, turkuaz, yeşil. Başlık kartı, logo ve açılış görselinde kullanılır. */
val BrandGradient = listOf(Color(0xFF1976D2), Color(0xFF26A69A), Color(0xFF43A047))

@Composable
fun BahceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}

/** Arka plan görselinin soluklaştırıldığı renk: açık temada beyaz, koyu temada koyu yeşil-gri. */
@Composable
@ReadOnlyComposable
fun backdropFadeColor(): Color =
    if (isSystemInDarkTheme()) Color(0xFF0E1513) else Color.White

/** Soluk arka plan görselinin üzerindeki kartlar: hafif şeffaf, temaya uygun. */
@Composable
fun backdropCardColors(): CardColors =
    CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.9f)
    )
