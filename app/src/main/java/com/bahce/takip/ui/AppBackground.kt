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
import com.bahce.takip.ui.theme.BrandGradient
import com.bahce.takip.ui.theme.backdropFadeColor

/**
 * Uygulama ikonunun tam ekran görseli: mavi-yeşil gökyüzü, tepeler ve kürekli adam.
 *
 * [fade] 0 ise görsel tam renkli (açılış ekranı), 1'e yaklaştıkça [fadeColor] rengine doğru
 * soluklaşır (açık temada beyaz, koyu temada koyu ton). Uygulama ekranlarının arkasında soluk
 * hali kullanılır.
 */
@Composable
fun IconArtBackground(
    fade: Float,
    modifier: Modifier = Modifier,
    fadeColor: Color = backdropFadeColor()
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(BrandGradient)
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
                    .background(fadeColor.copy(alpha = fade.coerceIn(0f, 1f)))
            )
        }
    }
}
