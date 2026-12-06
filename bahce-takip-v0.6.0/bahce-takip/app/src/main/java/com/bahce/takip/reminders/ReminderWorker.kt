package com.bahce.takip.reminders

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.bahce.takip.BahceApp
import com.bahce.takip.data.activeDueRecords
import com.bahce.takip.data.daysUntil
import java.time.LocalDate

/**
 * Günde bir kez çalışır. Tarihi yarın olan işler için "1 gün önce", tarihi bugün olan işler
 * için "tarih günü" bildirimi gönderir. Aynı bildirim ikinci kez gönderilmez.
 */
class ReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as BahceApp

        // Ayar kapalıysa hiçbir şey gönderilmez (iş iptal edilememiş olsa bile).
        if (!app.settings.get().enabled) return Result.success()
        if (!NotificationManagerCompat.from(applicationContext).areNotificationsEnabled()) {
            return Result.success()
        }

        return try {
            val repo = app.repository
            val trees = repo.allTrees().associateBy { it.id }
            val today = LocalDate.now()

            repo.allMaintenance().groupBy { it.treeId }.forEach { (treeId, records) ->
                val tree = trees[treeId] ?: return@forEach
                activeDueRecords(records).forEach inner@{ record ->
                    val due = record.nextDueDate ?: return@inner
                    val kind = when (daysUntil(due, today)) {
                        0L -> NotificationHelper.KIND_DUE_DAY
                        1L -> NotificationHelper.KIND_DAY_BEFORE
                        else -> return@inner
                    }
                    if (repo.markNotified(record.id, kind)) {
                        NotificationHelper.show(applicationContext, tree, record, kind)
                    }
                }
            }
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
