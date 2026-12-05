package com.bahce.takip.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.bahce.takip.data.Tree
import kotlinx.coroutines.flow.first
import java.io.File
import java.time.LocalDate

/** treeId null ise yeni ağaç, doluysa o ağacın düzenlenmesi. */
@Composable
fun TreeFormScreen(vm: TreeViewModel, treeId: Long?, onBack: () -> Unit) {
    if (treeId == null) {
        TreeForm(vm = vm, existing = null, onBack = onBack)
    } else {
        val existing by produceState<Tree?>(initialValue = null, treeId) {
            value = vm.tree(treeId).first()
        }
        val loaded = existing
        if (loaded == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            TreeForm(vm = vm, existing = loaded, onBack = onBack)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TreeForm(vm: TreeViewModel, existing: Tree?, onBack: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(existing?.name ?: "") }
    var type by rememberSaveable { mutableStateOf(existing?.type ?: "") }
    var dateIso by rememberSaveable {
        mutableStateOf(existing?.plantingDate ?: LocalDate.now().toString())
    }
    var coverUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    val coverPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) coverUri = uri }

    val preview: Any? = coverUri ?: existing?.coverPhotoPath?.let { File(it) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) "Yeni ağaç" else "Ağacı düzenle") },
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("İsim *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = type,
                onValueChange = { type = it },
                label = { Text("Tür (elma, zeytin...)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Dikim tarihi: ${formatDate(dateIso)}")
            }

            OutlinedButton(
                onClick = {
                    coverPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (preview == null) "Kapak fotoğrafı seç" else "Kapak fotoğrafını değiştir")
            }

            if (preview != null) {
                AsyncImage(
                    model = preview,
                    contentDescription = "Kapak önizleme",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                )
            }

            Spacer(Modifier.weight(1f))

            Button(
                onClick = {
                    if (existing == null) {
                        vm.addTree(
                            name = name.trim(),
                            type = type.trim(),
                            plantingDate = dateIso,
                            coverUri = coverUri,
                            onDone = onBack
                        )
                    } else {
                        vm.updateTree(
                            tree = existing,
                            name = name.trim(),
                            type = type.trim(),
                            plantingDate = dateIso,
                            coverUri = coverUri,
                            onDone = onBack
                        )
                    }
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Kaydet")
            }
        }
    }

    if (showDatePicker) {
        AppDatePickerDialog(
            initialIso = dateIso,
            onConfirm = {
                dateIso = it
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }
}
