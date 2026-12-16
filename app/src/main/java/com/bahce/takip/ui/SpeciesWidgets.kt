package com.bahce.takip.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bahce.takip.data.CatalogEntry
import com.bahce.takip.data.SpeciesCatalog

/** Yazılan ada göre yerleşik katalogdan öneriler. Seçilince Latince ad da gelir. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CatalogSuggestions(query: String, onPick: (CatalogEntry) -> Unit) {
    // Yazılan ad zaten katalogdaki adla aynıysa öneri gösterilmez.
    val matches = remember(query) {
        SpeciesCatalog.search(query).filterNot { it.name.equals(query.trim(), ignoreCase = true) }
    }
    if (matches.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Katalogdan öneriler", style = MaterialTheme.typography.labelSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                matches.forEach { entry ->
                    SuggestionChip(
                        onClick = { onPick(entry) },
                        label = { Text("${entry.name} (${entry.latin})") }
                    )
                }
            }
        }
    }
}

/** Ağaç formundan hızlıca yeni tür eklemek için. */
@Composable
fun QuickSpeciesDialog(
    onSave: (name: String, latin: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var latin by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni tür") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Tür adı *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                CatalogSuggestions(query = name) { entry ->
                    name = entry.name
                    latin = entry.latin
                }
                OutlinedTextField(
                    value = latin,
                    onValueChange = { latin = it },
                    label = { Text("Latince ad (isteğe bağlı)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = { onSave(name.trim(), latin.trim().ifBlank { null }) }
            ) { Text("Ekle") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        }
    )
}
