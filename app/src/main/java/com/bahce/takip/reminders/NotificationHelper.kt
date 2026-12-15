package com.bahce.takip.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.bahce.takip.MainActivity
import com.bahce.takip.R
import com.bahce.takip.data.MaintenanceRecord
import com.bahce.takip.data.Tree
import com.bahce.takip.data.displayName

object NotificationHelper {
    const val CHANNEL_ID = "reminders"
    const val EXTRA_TREE_ID = "treeId"
    const val EXTRA_RECORD_ID = "recordId"
    const val KIND_DAY_BEFORE = "DAY_BEFORE"
    const val KIND_DUE_DAY = "DUE_DAY"
    const val KIND_OVERDUE = "OVERDUE"

    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Bakım hatırlatıcıları",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Yaklaşan bakım işleri için bildirimler"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun show(
        context: Context,
        tree: Tree,
        record: MaintenanceRecord,
        kind: String,
        overdueDays: Long = 0L
    ) {
        val name = displayName(record)
        val text = when (kind) {
            KIND_DUE_DAY -> "$name bugün yapılmalı"
            KIND_OVERDUE -> "Gecikti: $name ($overdueDays gün)"
            else -> "Yarın: $name"
        }
        val requestCode = record.id.toInt()

        val openIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_TREE_ID, tree.id)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context, requestCode, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val doneIntent = Intent(context, DoneReceiver::class.java).apply {
            putExtra(EXTRA_RECORD_ID, record.id)
        }
        val donePending = PendingIntent.getBroadcast(
            context, requestCode, doneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(tree.name)
            .setContentText(text)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .addAction(0, "Yapıldı", donePending)
            .build()

        // Android 13 ve üzerinde izin yoksa bildirim gösterilmez.
        if (needsNotificationPermission(context)) return

        try {
            // Aynı kayıt için önceki bildirim (1 gün önce, tarih günü) yenisiyle yer değiştirir.
            NotificationManagerCompat.from(context).notify(requestCode, notification)
        } catch (e: SecurityException) {
            // İzin yoksa bildirim gösterilmez.
        }
    }

    fun cancel(context: Context, recordId: Long) {
        NotificationManagerCompat.from(context).cancel(recordId.toInt())
    }
}
