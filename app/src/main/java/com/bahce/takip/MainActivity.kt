package com.bahce.takip

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.bahce.takip.reminders.NotificationHelper
import com.bahce.takip.ui.AppNav
import com.bahce.takip.ui.IconArtBackground
import com.bahce.takip.ui.SplashScreen
import com.bahce.takip.ui.theme.BahceTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    /** Bildirime dokunulunca açılacak bitki. */
    private val openTreeId = mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        // Sistem açılış penceresi (ikon, düz renk). super.onCreate'ten önce çağrılmalı.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // Uygulama durum ve gezinme çubuklarının arkasına da çizilir (Android 15'te zaten zorunlu).
        // Çubuk simgelerinin rengi açık/koyu temaya göre otomatik ayarlanır.
        enableEdgeToEdge()

        if (savedInstanceState == null) {
            openTreeId.value = treeIdFrom(intent)
        }
        // Karşılama görseli yalnızca uygulama sıfırdan açıldığında gösterilir
        // (ekran döndürmede tekrar gösterilmez).
        val showSplashInitially = savedInstanceState == null

        setContent {
            BahceTheme {
                var showSplash by rememberSaveable { mutableStateOf(showSplashInitially) }

                LaunchedEffect(Unit) {
                    if (showSplash) {
                        delay(SPLASH_DURATION_MS)
                        showSplash = false
                    }
                }

                Box(Modifier.fillMaxSize()) {
                    // Tüm ekranların arkasında ikonun soluklaştırılmış hali
                    IconArtBackground(fade = APP_BACKGROUND_FADE)
                    AppNav(
                        openTreeId = openTreeId.value,
                        onOpenHandled = { openTreeId.value = null }
                    )
                    AnimatedVisibility(
                        visible = showSplash,
                        exit = fadeOut()
                    ) {
                        SplashScreen()
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openTreeId.value = treeIdFrom(intent)
    }

    private fun treeIdFrom(intent: Intent?): Long? =
        intent?.getLongExtra(NotificationHelper.EXTRA_TREE_ID, -1L)?.takeIf { it > 0L }

    companion object {
        private const val SPLASH_DURATION_MS = 2000L

        /** Arka plandaki ikonun soluklığı: 0 = tam renkli, 1 = tamamen beyaz. */
        const val APP_BACKGROUND_FADE = 0.75f
    }
}
