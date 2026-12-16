package com.bahce.takip

import android.app.Application
import com.bahce.takip.data.AppDatabase
import com.bahce.takip.data.PhotoStorage
import com.bahce.takip.data.SettingsRepository
import com.bahce.takip.data.WeatherRepository
import com.bahce.takip.data.TreeRepository
import com.bahce.takip.reminders.NotificationHelper
import com.bahce.takip.reminders.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

class BahceApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.create(this) }

    val repository: TreeRepository by lazy {
        TreeRepository(database.treeDao(), PhotoStorage(this))
    }

    val settings: SettingsRepository by lazy { SettingsRepository(this) }
    val weather: WeatherRepository by lazy { WeatherRepository(settings) }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannel(this)

        // Bildirimler açıksa günlük kontrol işi kurulu olsun (varsa dokunulmaz).
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            // Kamerayla çekilip eklenmemiş geçici fotoğrafları temizle (24 saatten eski)
            val limit = System.currentTimeMillis() - 24L * 60 * 60 * 1000
            File(cacheDir, "camera").listFiles()
                ?.filter { it.lastModified() < limit }
                ?.forEach { it.delete() }

            val s = settings.get()
            if (s.enabled) {
                ReminderScheduler.schedule(this@BahceApp, s.hour, s.minute, replace = false)
            }
        }
    }
}
