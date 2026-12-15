package com.bahce.takip.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.unit.dp
import com.bahce.takip.BuildConfig

/**
 * Uygulama açılırken tüm ekranı kaplayan karşılama görseli (elinde kürek olan gölge adam).
 * Üstte gökyüzü üzerinde yazı logosu ve kısa bir alt başlık, en altta sürüm.
 */
@Composable
fun SplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            // Karşılama ekranı görünürken arkadaki ekrana dokunuş geçmesin.
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {}
    ) {
        IconArtBackground(fade = 0f, fadeColor = Color.White)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 72.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BrandWordmark(large = true)
            Text(
                text = "Bitkilerinizin bakım defteri",
                style = MaterialTheme.typography.bodyLarge.copy(
                    shadow = Shadow(Color.Black.copy(alpha = 0.3f), Offset(0f, 2f), 6f)
                ),
                color = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.padding(top = 14.dp)
            )
        }
        Text(
            text = "v${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelMedium,
            color = Color(0xFF1C2B33),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        )
    }
}
