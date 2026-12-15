package com.bahce.takip.ui

import android.Manifest
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bahce.takip.BuildConfig
import com.bahce.takip.data.PlaceResult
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ayarlar") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            SectionTitle("Bahçe")

            ListItem(
                modifier = Modifier.clickable(onClick = onOpenSpecies),
                headlineContent = { Text("Türler") },
                supportingContent = {
                    Text("Bitki türlerini, Latince adlarını ve toplu bakım şablonlarını yönetin")
                }
            )

            HorizontalDivider()
            SectionTitle("Hava durumu")

            ListItem(
                modifier = Modifier.clickable { showLocation = true },
                headlineContent = { Text("Konum") },
                supportingContent = {
                    Text(
                        location?.name?.let { "$it · ana sayfada ve Bahçe Oyunu'nda bu yerin havası gösterilir" }
                            ?: "Girilmedi. Bir yer seçerseniz ana sayfanın üstünde hava durumu görünür, arka plan ve Bahçe Oyunu havaya göre değişir."
                    )
                }
            )

            ListItem(
                headlineContent = { Text("Animasyonlar") },
                supportingContent = {
                    Text("Ana sayfadaki hava animasyonu ve Bahçe Oyunu'nda sallanma, yağmur, kar, kelebekler, ateş böcekleri. Kapatılırsa görüntü sabit kalır, pil daha az harcanır.")
                },
                trailingContent = {
                    Switch(checked = gardenAnimations, onCheckedChange = { vm.setGardenAnimations(it) })
                }
            )

            HorizontalDivider()
            SectionTitle("Bildirimler")

            ListItem(
                headlineContent = { Text("Bildirimler") },
                supportingContent = {
                    Text("Bakım işinden 1 gün önce ve tarih gününde hatırlatma gelir. Kaçırılan işler için bir kez gecikme hatırlatması gelir.")
                },
                trailingContent = {
                    Switch(
                        checked = settings.enabled,
                        onCheckedChange = { on ->
                            vm.setEnabled(on)
                            if (on && needsNotificationPermission(context)) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    )
                }
            )

            ListItem(
                modifier = Modifier
                    .alpha(if (settings.enabled) 1f else 0.38f)
                    .clickable(enabled = settings.enabled) { showTimePicker = true },
                headlineContent = { Text("Bildirim saati") },
                supportingContent = {
                    Text("Her gün bu saatte kontrol edilir, birkaç dakika kayabilir")
                },
                trailingContent = {
                    Text("%02d:%02d".format(settings.hour, settings.minute))
                }
            )

            if (settings.enabled && !systemEnabled) {
                ListItem(
                    modifier = Modifier.clickable {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        )
                    },
                    headlineContent = {
                        Text(
                            "Telefon bildirimleri kapalı, açmak için dokunun",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                )
            }

            ListItem(
                modifier = Modifier.clickable {
                    vm.checkNow()
                    Toast.makeText(context, "Kontrol başlatıldı", Toast.LENGTH_SHORT).show()
                },
                headlineContent = { Text("Hatırlatıcıları şimdi kontrol et") },
                supportingContent = {
                    Text("Bugün, yarın ve son 7 günde gecikmiş işlerin bildirimini hemen gönderir. Gönderilmiş bildirim tekrar gelmez.")
                }
            )

            HorizontalDivider()
            BackupSection(vm)
            HorizontalDivider()
            SectionTitle("Uygulama")

            ListItem(
                headlineContent = { Text("Sürüm") },
                supportingContent = {
                    Text("${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                }
            )
        }
    }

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

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 4.dp)
    )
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
