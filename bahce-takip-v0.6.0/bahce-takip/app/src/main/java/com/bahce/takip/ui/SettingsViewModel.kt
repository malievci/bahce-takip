package com.bahce.takip.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bahce.takip.BahceApp
import com.bahce.takip.data.ReminderSettings
import com.bahce.takip.reminders.ReminderScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as BahceApp
    private val repo = app.settings

    val settings: StateFlow<ReminderSettings> = repo.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReminderSettings())

    fun setEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setEnabled(enabled)
            if (enabled) {
                val s = repo.get()
                ReminderScheduler.schedule(app, s.hour, s.minute, replace = true)
            } else {
                ReminderScheduler.cancel(app)
            }
        }
    }

    fun setTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            repo.setTime(hour, minute)
            if (repo.get().enabled) {
                ReminderScheduler.schedule(app, hour, minute, replace = true)
            }
        }
    }

    fun checkNow() {
        ReminderScheduler.runNow(app)
    }
}
