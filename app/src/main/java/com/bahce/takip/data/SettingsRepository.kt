package com.bahce.takip.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

data class ReminderSettings(
    val enabled: Boolean = true,
    val hour: Int = 9,
    val minute: Int = 0
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val ENABLED = booleanPreferencesKey("notifications_enabled")
        val HOUR = intPreferencesKey("notification_hour")
        val MINUTE = intPreferencesKey("notification_minute")
        val PERMISSION_ASKED = booleanPreferencesKey("notification_permission_asked")
        val GARDEN_ANIMATIONS = booleanPreferencesKey("garden_animations")
    }

    val settings: Flow<ReminderSettings> = context.dataStore.data.map { p ->
        ReminderSettings(
            enabled = p[Keys.ENABLED] ?: true,
            hour = p[Keys.HOUR] ?: 9,
            minute = p[Keys.MINUTE] ?: 0
        )
    }

    suspend fun get(): ReminderSettings = settings.first()

    suspend fun setEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ENABLED] = enabled }
    }

    suspend fun setTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.HOUR] = hour
            it[Keys.MINUTE] = minute
        }
    }

    /** Bahçe Oyunu animasyonları (sallanma, hava, ateş böcekleri). Varsayılan açık. Yedeğe yazılmaz. */
    val gardenAnimations: Flow<Boolean> = context.dataStore.data.map { it[Keys.GARDEN_ANIMATIONS] ?: true }

    suspend fun setGardenAnimations(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GARDEN_ANIMATIONS] = enabled }
    }

    /** Bildirim izni açıklaması daha önce gösterildi mi? */
    suspend fun permissionAsked(): Boolean =
        context.dataStore.data.first()[Keys.PERMISSION_ASKED] ?: false

    suspend fun markPermissionAsked() {
        context.dataStore.edit { it[Keys.PERMISSION_ASKED] = true }
    }
}
