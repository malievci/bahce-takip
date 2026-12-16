package com.bahce.takip.ui

import android.Manifest
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bahce.takip.BuildConfig
import com.bahce.takip.data.PlaceResult
import com.bahce.takip.data.ReminderSettings
import com.bahce.takip.reminders.needsNotificationPermission

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenSpecies: () -> Unit,
    vm: SettingsViewModel = viewModel()
) {
    val settings by vm.settings.collectAsState()
    val gardenAnimations by vm.gardenAnimations.collectAsState()
    val location by vm.location.collectAsState()
    var showLocation by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var systemEnabled by remember {
        mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled())
    }
    var showTimePicker by remember { mutableStateOf(false) }

    // Telefon ayarlarından dönüldüğünde durum yeniden okunur.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        systemEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        systemEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    val backup = rememberBackupActions(vm)

    SettingsContent(
        settings = settings,
        systemEnabled = systemEnabled,
        gardenAnimations = gardenAnimations,
        locationName = location?.name,
        onBack = onBack,
        onOpenSpecies = onOpenSpecies,
        onLocation = { showLocation = true },
        onAnimationsChange = { vm.setGardenAnimations(it) },
        onNotificationsChange = { on ->
            vm.setEnabled(on)
            if (on && needsNotificationPermission(context)) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onTime = { showTimePicker = true },
        onOpenSystemSettings = {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            )
        },
        onCheckNow = {
            vm.checkNow()
            Toast.makeText(context, "Kontrol başlatıldı", Toast.LENGTH_SHORT).show()
        },
        onExport = backup.export,
        onRestore = backup.restore
    )

    if (showLocation) {
        LocationDialog(
            current = location?.name,
            search = vm.placeSearch.collectAsState().value,
            onSearch = vm::searchPlaces,
            onPick = {
                vm.setLocation(it)
                showLocation = false
            },
            onRemove = {
                vm.setLocation(null)
                showLocation = false
            },
            onDismiss = {
                vm.clearPlaceSearch()
                showLocation = false
            }
        )
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = settings.hour,
            initialMinute = settings.minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Bildirim saati") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    vm.setTime(timeState.hour, timeState.minute)
                    showTimePicker = false
                }) { Text("Tamam") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Vazgeç") }
            }
        )
    }
}

/**
 * Ayarlar'ın görünümü: dört kısa grup (Bahçe, Hava durumu, Bildirimler, Yedekleme) ve sürüm.
 * ViewModel'e bağlı değildir; ekran görüntüsü testlerinde örnek veriyle çizilir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsContent(
    settings: ReminderSettings,
    systemEnabled: Boolean,
    gardenAnimations: Boolean,
    locationName: String?,
    onBack: () -> Unit,
    onOpenSpecies: () -> Unit,
    onLocation: () -> Unit,
    onAnimationsChange: (Boolean) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onTime: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onCheckNow: () -> Unit,
    onExport: () -> Unit,
    onRestore: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ayarlar") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            SettingsGroup("Bahçe") {
                SettingsRow(
                    icon = AppIcons.Leaf,
                    title = "Türler",
                    subtitle = "Türler ve toplu bakım şablonları",
                    onClick = onOpenSpecies
                )
            }

            SettingsGroup("Hava durumu") {
                SettingsRow(
                    icon = Icons.Default.LocationOn,
                    title = "Konum",
                    subtitle = locationName ?: "Ana sayfada havayı görmek için bir yer seçin",
                    onClick = onLocation
                )
                SettingsDivider()
                SettingsRow(
                    icon = AppIcons.Sparkle,
                    title = "Animasyonlar",
                    subtitle = "Kapatılırsa pil daha az harcanır",
                    onClick = { onAnimationsChange(!gardenAnimations) },
                    trailing = { Switch(checked = gardenAnimations, onCheckedChange = onAnimationsChange) }
                )
            }

            SettingsGroup("Bildirimler") {
                SettingsRow(
                    icon = Icons.Default.Notifications,
                    title = "Bakım hatırlatmaları",
                    subtitle = "İşten 1 gün önce ve günü geldiğinde",
                    onClick = { onNotificationsChange(!settings.enabled) },
                    trailing = { Switch(checked = settings.enabled, onCheckedChange = onNotificationsChange) }
                )
                if (settings.enabled && !systemEnabled) {
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Default.Warning,
                        title = "Telefonda bildirimler kapalı",
                        subtitle = "Hatırlatma gelmez. Açmak için dokunun",
                        onClick = onOpenSystemSettings,
                        iconContainer = MaterialTheme.colorScheme.errorContainer,
                        iconTint = MaterialTheme.colorScheme.onErrorContainer,
                        titleColor = MaterialTheme.colorScheme.error
                    )
                }
                SettingsDivider()
                SettingsRow(
                    icon = AppIcons.Clock,
                    title = "Bildirim saati",
                    enabled = settings.enabled,
                    onClick = onTime,
                    trailing = { SettingsValue("%02d:%02d".format(settings.hour, settings.minute)) }
                )
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Default.Refresh,
                    title = "Şimdi kontrol et",
                    subtitle = "Bekleyen hatırlatmaları hemen gönderir",
                    enabled = settings.enabled,
                    onClick = onCheckNow
                )
            }

            SettingsGroup("Yedekleme") {
                SettingsRow(
                    icon = AppIcons.CloudUp,
                    title = "Yedek oluştur",
                    subtitle = "Tüm veriler ve fotoğraflar tek dosyada",
                    onClick = onExport
                )
                SettingsDivider()
                SettingsRow(
                    icon = AppIcons.CloudDown,
                    title = "Yedekten geri yükle",
                    subtitle = "Bu telefondaki veriler yedektekilerle değişir",
                    onClick = onRestore
                )
            }

            Text(
                "Bahçe Takip ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 24.dp)
            )
        }
    }
}

/** Hava durumu için yer arama ve seçme. */
@Composable
private fun LocationDialog(
    current: String?,
    search: SettingsViewModel.PlaceSearch,
    onSearch: (String) -> Unit,
    onPick: (PlaceResult) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hava durumu konumu") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("İl ya da ilçe") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
                    trailingIcon = {
                        IconButton(onClick = { onSearch(query) }, enabled = query.isNotBlank()) {
                            Icon(Icons.Default.Search, contentDescription = "Ara")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                when {
                    search.loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
                    search.error != null -> Text(search.error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    search.results?.isEmpty() == true -> Text("Sonuç bulunamadı.", style = MaterialTheme.typography.bodySmall)
                }
                search.results?.let { results ->
                    Column(Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) {
                        results.forEach { place ->
                            Text(
                                place.label,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onPick(place) }
                                    .padding(vertical = 10.dp)
                            )
                        }
                    }
                }
                Text(
                    "Hava bilgisi Open-Meteo'dan alınır. Yalnızca seçtiğiniz yerin yaklaşık koordinatı gönderilir; telefonun konumu (GPS) kullanılmaz.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Kapat") }
        },
        dismissButton = {
            if (current != null) {
                TextButton(onClick = onRemove) { Text("Konumu kaldır") }
            }
        }
    )
}
