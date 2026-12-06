package com.bahce.takip.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.bahce.takip.BahceApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Bildirimdeki "Yapıldı" düğmesi: yeni bakım kaydı oluşturur, bildirimi kapatır. */
class DoneReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val recordId = intent.getLongExtra(NotificationHelper.EXTRA_RECORD_ID, -1L)
        if (recordId <= 0L) return

        val app = context.applicationContext as BahceApp
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.repository.markMaintenanceDone(recordId)
                NotificationHelper.cancel(context, recordId)
            } finally {
                pending.finish()
            }
        }
    }
}
