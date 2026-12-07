package com.bahce.takip.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.bahce.takip.R

/**
 * Uygulama ikonunun tam ekran görseli: mavi-yeşil gökyüzü, tepeler ve kürekli adam.
 *
 * [fade] 0 ise görsel tam renkli (açılış ekranı), 1'e yaklaştıkça beyaza doğru soluklaşır.
 * Uygulama ekranlarının arkasında soluk hali kullanılır.
 */
@Composable
fun IconArtBackground(fade: Float, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1976D2), Color(0xFF26A69A), Color(0xFF43A047))
                )
            )
    ) {
        Image(
            painter = painterResource(R.drawable.ic_splash_art),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (fade > 0f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = fade.coerceIn(0f, 1f)))
            )
        }
    }
}
