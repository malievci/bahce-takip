package com.bahce.takip

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import com.bahce.takip.reminders.NotificationHelper
import com.bahce.takip.ui.AppNav

class MainActivity : ComponentActivity() {

    /** Bildirime dokunulunca açılacak ağaç. */
    private val openTreeId = mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            openTreeId.value = treeIdFrom(intent)
        }
        setContent {
            MaterialTheme {
                AppNav(
                    openTreeId = openTreeId.value,
                    onOpenHandled = { openTreeId.value = null }
                )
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
}
