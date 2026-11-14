package com.bitecoach.app.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitecoach.domain.model.StoreUrl

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onLogout: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState    by viewModel.uiState.collectAsState()
    val storeUrls  by viewModel.storeUrls.collectAsState()

    LaunchedEffect(uiState.loggedOut) {
        if (uiState.loggedOut) onLogout()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title          = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier            = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // ── Account section ───────────────────────────────────────────
            item {
                Text("Account", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick  = { viewModel.logout() },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Log out") }
            }

            item { HorizontalDivider() }

            // ── Background jobs ───────────────────────────────────────────
            item {
                Text("Background jobs", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick  = { viewModel.scheduleWeeklyScrape() },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Schedule weekly price check") }
            }

            item { HorizontalDivider() }

            // ── Store URLs section ────────────────────────────────────────
            item {
                Text("Store URLs for price scraping", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Add the HTTPS address of each store whose prices you want to track. " +
                    "The Cloud Function will scrape these weekly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            items(storeUrls, key = { it.id }) { store ->
                StoreUrlRow(
                    store    = store,
                    onDelete = { viewModel.removeStore(store.id) },
                )
            }

            item {
                AddStoreUrlRow(onAdd = { name, url -> viewModel.addStore(name, url) })
            }
        }
    }
}

// ── Store URL list row ────────────────────────────────────────────────────────

@Composable
private fun StoreUrlRow(store: StoreUrl, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier              = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f)) {
                Text(store.storeName, style = MaterialTheme.typography.bodyMedium)
                Text(
                    store.storeUrl,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Remove store", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

// ── Add store URL form ────────────────────────────────────────────────────────

@Composable
private fun AddStoreUrlRow(onAdd: (name: String, url: String) -> Unit) {
    var storeName by remember { mutableStateOf("") }
    var storeUrl  by remember { mutableStateOf("") }
    var urlError  by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier            = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Add a store", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value         = storeName,
                onValueChange = { storeName = it },
                label         = { Text("Store name (e.g. Lidl Ireland)") },
                singleLine    = true,
                modifier      = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value         = storeUrl,
                onValueChange = {
                    storeUrl = it
                    urlError = false
                },
                label         = { Text("Store URL (https://…)") },
                singleLine    = true,
                isError       = urlError,
                supportingText = if (urlError) {
                    { Text("Must start with https://") }
                } else null,
                modifier      = Modifier.fillMaxWidth(),
            )
            Button(
                onClick  = {
                    if (!storeUrl.startsWith("https://")) {
                        urlError = true
                        return@Button
                    }
                    onAdd(storeName, storeUrl)
                    storeName = ""
                    storeUrl  = ""
                },
                modifier = Modifier.fillMaxWidth(),
                enabled  = storeName.isNotBlank() && storeUrl.isNotBlank(),
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Add store")
            }
        }
    }
}
